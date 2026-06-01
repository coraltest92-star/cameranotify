package io.heckel.ntfy.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.heckel.ntfy.prefs.AppPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class LoginViewModel : ViewModel() {

    sealed class LoginState {
        object Idle    : LoginState()
        object Loading : LoginState()
        object Success : LoginState()
        data class Error(val message: String)          : LoginState()
        data class ServerInsecure(val message: String) : LoginState()
    }

    private val _loginState = MutableStateFlow<LoginState>(LoginState.Idle)
    val loginState: StateFlow<LoginState> = _loginState

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun login(
        serverUrl: String,
        username: String,
        password: String,
        prefs: AppPreferences
    ) {
        if (_loginState.value is LoginState.Loading) return

        val trimmedServer = serverUrl.trimEnd('/')
        val trimmedUser   = username.trim()

        when {
            trimmedServer.isEmpty() -> {
                _loginState.value = LoginState.Error("Server URL is required")
                return
            }
            !trimmedServer.startsWith("http://") &&
                    !trimmedServer.startsWith("https://") -> {
                _loginState.value = LoginState.Error(
                    "Server URL must start with http:// or https://"
                )
                return
            }
            trimmedUser.isEmpty() -> {
                _loginState.value = LoginState.Error("Username is required")
                return
            }
            password.isEmpty() -> {
                _loginState.value = LoginState.Error("Password is required")
                return
            }
        }

        _loginState.value = LoginState.Loading

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                performFullLogin(trimmedServer, trimmedUser, password)
            }
            when (result) {
                is InternalResult.Success -> {
                    prefs.saveLoginSession(
                        serverUrl        = trimmedServer,
                        username         = trimmedUser,
                        token            = result.token,
                        verifiedUsername = result.verifiedUsername
                    )
                    _loginState.value = LoginState.Success
                }
                is InternalResult.ServerInsecure -> {
                    prefs.saveLoginSession(
                        serverUrl        = trimmedServer,
                        username         = trimmedUser,
                        token            = result.token,
                        verifiedUsername = trimmedUser
                    )
                    _loginState.value = LoginState.ServerInsecure(result.warning)
                }
                is InternalResult.Failure -> {
                    _loginState.value = LoginState.Error(result.message)
                }
            }
        }
    }

    fun skipLogin(serverUrl: String, prefs: AppPreferences) {
        val trimmedServer = serverUrl.trimEnd('/').ifEmpty { "https://ntfy.sh" }
        prefs.saveLoginSession(
            serverUrl = trimmedServer,
            username  = "",
            token     = ""
        )
        _loginState.value = LoginState.Success
    }

    fun acknowledgeInsecureAndProceed() {
        _loginState.value = LoginState.Success
    }

    // ----------------------------------------------------------------
    // Internal result types
    // ----------------------------------------------------------------

    private sealed class InternalResult {
        data class Success(
            val token: String,
            val verifiedUsername: String
        ) : InternalResult()
        data class ServerInsecure(
            val token: String,
            val warning: String
        ) : InternalResult()
        data class Failure(val message: String) : InternalResult()
    }

    // ----------------------------------------------------------------
    // Full login flow:
    // 1. Probe anonymously — check if server enforces auth at all
    // 2. Authenticated call to /v1/account
    // 3. Parse response JSON — verify username matches what was entered
    // ----------------------------------------------------------------

    private fun performFullLogin(
        serverUrl: String,
        username: String,
        password: String
    ): InternalResult {
        when (val probe = probeAnonymousAccess(serverUrl)) {
            is AnonProbe.NetworkError -> return InternalResult.Failure(probe.message)
            is AnonProbe.ServerAllowsAnonymous -> {
                return when (val r = authenticatedLogin(serverUrl, username, password)) {
                    is InternalResult.Success -> InternalResult.ServerInsecure(
                        token   = r.token,
                        warning = "Warning: your ntfy server at $serverUrl accepts " +
                                "anonymous connections.\n\n" +
                                "Anyone can connect without a password.\n\n" +
                                "To fix this, set:\n" +
                                "auth-default-access: deny-all\n" +
                                "in server.yml and restart ntfy."
                    )
                    else -> r
                }
            }
            is AnonProbe.ServerRequiresAuth -> { /* proceed normally */ }
        }
        return authenticatedLogin(serverUrl, username, password)
    }

    private fun authenticatedLogin(
        serverUrl: String,
        username: String,
        password: String
    ): InternalResult {
        return try {
            val credential = Credentials.basic(username, password)
            val request = Request.Builder()
                .url("$serverUrl/v1/account")
                .header("Authorization", credential)
                .get()
                .build()

            val response = httpClient.newCall(request).execute()
            val body     = response.body?.string() ?: ""

            when (response.code) {
                200  -> verifyResponseBody(body, username, credential)
                401  -> InternalResult.Failure(
                    "Incorrect username or password.\n" +
                            "Check your credentials and try again."
                )
                403  -> InternalResult.Failure(
                    "Access denied.\n" +
                            "Run on server:\n" +
                            "ntfy access $username \"*\" rw"
                )
                404  -> InternalResult.Failure(
                    "Server not found or auth not configured.\n" +
                            "Check that auth-db is set in server.yml."
                )
                else -> InternalResult.Failure(
                    "Server returned ${response.code}.\n$body"
                )
            }
        } catch (e: IOException) {
            InternalResult.Failure(friendlyNetworkError(e))
        } catch (e: IllegalArgumentException) {
            InternalResult.Failure(
                "Invalid server URL.\n" +
                        "Example: http://192.168.80.193:9090"
            )
        }
    }

    // ----------------------------------------------------------------
    // The actual credential check:
    // HTTP 200 alone is not sufficient — some ntfy configs return 200
    // for anonymous/guest users. We parse the JSON body and confirm
    // that the server reports back the same username we sent.
    // ----------------------------------------------------------------
    private fun verifyResponseBody(
        body: String,
        expectedUsername: String,
        credential: String
    ): InternalResult {
        if (body.isEmpty()) {
            return InternalResult.Failure(
                "Server returned an empty response.\n" +
                        "Check your server configuration."
            )
        }
        return try {
            val json             = JSONObject(body)
            val returnedUsername = json.optString("username", "")

            when {
                returnedUsername.isEmpty() -> {
                    InternalResult.Failure(
                        "Server did not confirm your identity.\n" +
                                "Authentication may not be enabled.\n" +
                                "Check auth-db in server.yml."
                    )
                }
                returnedUsername == "*" -> {
                    InternalResult.Failure(
                        "Server returned an anonymous session.\n" +
                                "Set auth-default-access: deny-all in server.yml."
                    )
                }
                !returnedUsername.equals(expectedUsername, ignoreCase = true) -> {
                    InternalResult.Failure(
                        "Authentication mismatch.\n" +
                                "Expected '$expectedUsername' but server " +
                                "returned '$returnedUsername'."
                    )
                }
                else -> InternalResult.Success(
                    token            = credential,
                    verifiedUsername = returnedUsername
                )
            }
        } catch (e: Exception) {
            InternalResult.Failure(
                "Could not read server response.\n" +
                        "Response: $body"
            )
        }
    }

    // ----------------------------------------------------------------
    // Anonymous probe — sends request with NO credentials
    // ----------------------------------------------------------------
    private sealed class AnonProbe {
        object ServerRequiresAuth    : AnonProbe()
        object ServerAllowsAnonymous : AnonProbe()
        data class NetworkError(val message: String) : AnonProbe()
    }

    private fun probeAnonymousAccess(serverUrl: String): AnonProbe {
        return try {
            val request = Request.Builder()
                .url("$serverUrl/v1/account")
                .get()
                .build()
            val response = httpClient.newCall(request).execute()
            val body     = response.body?.string() ?: ""
            when (response.code) {
                200 -> {
                    try {
                        val uname = JSONObject(body).optString("username", "")
                        if (uname.isEmpty() || uname == "*") AnonProbe.ServerAllowsAnonymous
                        else AnonProbe.ServerAllowsAnonymous
                    } catch (e: Exception) {
                        AnonProbe.ServerAllowsAnonymous
                    }
                }
                401, 403 -> AnonProbe.ServerRequiresAuth
                else     -> AnonProbe.ServerRequiresAuth
            }
        } catch (e: IOException) {
            AnonProbe.NetworkError(friendlyNetworkError(e))
        }
    }

    private fun friendlyNetworkError(e: IOException): String = when {
        e.message?.contains("CLEARTEXT", ignoreCase = true) == true ->
            "HTTP connections blocked.\n" +
                    "Add server IP to network_security_config.xml\n" +
                    "or use https://"
        e.message?.contains("timeout", ignoreCase = true) == true ->
            "Connection timed out.\n" +
                    "Is the server reachable on this network?"
        e.message?.contains("refused", ignoreCase = true) == true ->
            "Connection refused.\n" +
                    "Check the server IP and port number."
        e.message?.contains("Unable to resolve", ignoreCase = true) == true ->
            "Cannot resolve hostname.\n" +
                    "Check the server URL."
        e.message?.contains("failed to connect", ignoreCase = true) == true ->
            "Failed to connect.\n" +
                    "Make sure you are on the same network as the server."
        else -> "Cannot reach server:\n${e.message}"
    }
}