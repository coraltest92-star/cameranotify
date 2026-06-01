package io.heckel.ntfy.prefs

import android.content.Context
import android.content.SharedPreferences

class AppPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var isLoggedIn: Boolean
        get() = prefs.getBoolean(KEY_IS_LOGGED_IN, false)
        set(value) = prefs.edit().putBoolean(KEY_IS_LOGGED_IN, value).apply()

    var authToken: String?
        get() = prefs.getString(KEY_AUTH_TOKEN, null)
        set(value) = prefs.edit().putString(KEY_AUTH_TOKEN, value).apply()

    var serverUrl: String?
        get() = prefs.getString(KEY_SERVER_URL, null)
        set(value) = prefs.edit().putString(KEY_SERVER_URL, value).apply()

    var username: String?
        get() = prefs.getString(KEY_USERNAME, null)
        set(value) = prefs.edit().putString(KEY_USERNAME, value).apply()

    // Username as confirmed by the server response body
    var verifiedUsername: String?
        get() = prefs.getString(KEY_VERIFIED_USERNAME, null)
        set(value) = prefs.edit().putString(KEY_VERIFIED_USERNAME, value).apply()

    var dedicatedCameraUrl: String?
        get() = prefs.getString(KEY_DEDICATED_CAMERA_URL, null)
        set(value) = prefs.edit().putString(KEY_DEDICATED_CAMERA_URL, value).apply()

    var dedicatedCameraName: String?
        get() = prefs.getString(KEY_DEDICATED_CAMERA_NAME, "My Camera")
        set(value) = prefs.edit().putString(KEY_DEDICATED_CAMERA_NAME, value).apply()

    fun saveLoginSession(
        serverUrl: String,
        username: String,
        token: String,
        verifiedUsername: String = username
    ) {
        prefs.edit()
            .putString(KEY_SERVER_URL,        serverUrl)
            .putString(KEY_USERNAME,          username)
            .putString(KEY_VERIFIED_USERNAME, verifiedUsername)
            .putString(KEY_AUTH_TOKEN,        token)
            .putBoolean(KEY_IS_LOGGED_IN,     true)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_AUTH_TOKEN)
            .remove(KEY_USERNAME)
            .remove(KEY_VERIFIED_USERNAME)
            .putBoolean(KEY_IS_LOGGED_IN, false)
            .apply()
        // serverUrl kept so login screen pre-fills it next time
    }

    companion object {
        private const val PREFS_NAME             = "ntfy_app_prefs"
        private const val KEY_IS_LOGGED_IN       = "is_logged_in"
        private const val KEY_AUTH_TOKEN         = "auth_token"
        private const val KEY_SERVER_URL         = "server_url"
        private const val KEY_USERNAME           = "username"
        private const val KEY_VERIFIED_USERNAME  = "verified_username"
        private const val KEY_DEDICATED_CAMERA_URL  = "dedicated_camera_url"
        private const val KEY_DEDICATED_CAMERA_NAME = "dedicated_camera_name"
    }
}