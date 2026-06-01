package io.heckel.ntfy.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.android.material.progressindicator.LinearProgressIndicator
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import android.widget.TextView
import io.heckel.ntfy.R
import io.heckel.ntfy.util.appPreferences
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private val viewModel: LoginViewModel by viewModels()

    private lateinit var serverUrlLayout: TextInputLayout
    private lateinit var usernameLayout: TextInputLayout
    private lateinit var passwordLayout: TextInputLayout
    private lateinit var serverUrlInput: TextInputEditText
    private lateinit var usernameInput: TextInputEditText
    private lateinit var passwordInput: TextInputEditText
    private lateinit var loginButton: MaterialButton
    private lateinit var progressBar: LinearProgressIndicator
    private lateinit var errorText: TextView
    private lateinit var skipButton: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (appPreferences.isLoggedIn) {
            goToMain()
            return
        }

        setContentView(R.layout.activity_login)
        bindViews()
        prefillSavedServer()
        setupListeners()
        observeLoginState()
    }

    private fun bindViews() {
        serverUrlLayout = findViewById(R.id.serverUrlLayout)
        usernameLayout  = findViewById(R.id.usernameLayout)
        passwordLayout  = findViewById(R.id.passwordLayout)
        serverUrlInput  = findViewById(R.id.serverUrlInput)
        usernameInput   = findViewById(R.id.usernameInput)
        passwordInput   = findViewById(R.id.passwordInput)
        loginButton     = findViewById(R.id.loginButton)
        progressBar     = findViewById(R.id.progressBar)
        errorText       = findViewById(R.id.errorText)
        skipButton      = findViewById(R.id.skipButton)
    }

    private fun prefillSavedServer() {
        // Pre-fill server URL from last session
        val savedUrl = appPreferences.serverUrl
        if (!savedUrl.isNullOrEmpty()) {
            serverUrlInput.setText(savedUrl)
        } else {
            // Default to your known server
            serverUrlInput.setText("http://192.168.80.193:9090")
        }
    }

    private fun setupListeners() {
        loginButton.setOnClickListener {
            clearFieldErrors()
            viewModel.login(
                serverUrl = serverUrlInput.text.toString(),
                username  = usernameInput.text.toString(),
                password  = passwordInput.text.toString(),
                prefs     = appPreferences
            )
        }

        passwordInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                loginButton.performClick()
                true
            } else false
        }

        skipButton.setOnClickListener {
            viewModel.skipLogin(
                serverUrl = serverUrlInput.text.toString(),
                prefs     = appPreferences
            )
        }
    }

    private fun observeLoginState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.loginState.collect { state ->
                    when (state) {
                        is LoginViewModel.LoginState.Idle -> {
                            setLoading(false)
                        }
                        is LoginViewModel.LoginState.Loading -> {
                            setLoading(true)
                            hideError()
                        }
                        is LoginViewModel.LoginState.Success -> {
                            setLoading(false)
                            goToMain()
                        }
                        is LoginViewModel.LoginState.Error -> {
                            setLoading(false)
                            showError(state.message)
                        }
                        is LoginViewModel.LoginState.ServerInsecure -> {
                            setLoading(false)
                            showInsecureServerWarning(state.message)
                        }
                    }
                }
            }
        }
    }

    private fun showInsecureServerWarning(message: String) {
        MaterialAlertDialogBuilder(this)
            .setTitle("Security warning")
            .setMessage(message)
            .setPositiveButton("Proceed anyway") { _, _ ->
                viewModel.acknowledgeInsecureAndProceed()
            }
            .setNegativeButton("Go back") { dialog, _ ->
                dialog.dismiss()
            }
            .setCancelable(false)
            .show()
    }

    private fun setLoading(loading: Boolean) {
        loginButton.isEnabled    = !loading
        skipButton.isEnabled     = !loading
        serverUrlInput.isEnabled = !loading
        usernameInput.isEnabled  = !loading
        passwordInput.isEnabled  = !loading
        progressBar.visibility   = if (loading) View.VISIBLE else View.GONE
    }

    private fun showError(message: String) {
        errorText.text       = message
        errorText.visibility = View.VISIBLE
    }

    private fun hideError() {
        errorText.visibility = View.GONE
    }

    private fun clearFieldErrors() {
        serverUrlLayout.error = null
        usernameLayout.error  = null
        passwordLayout.error  = null
        hideError()
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}