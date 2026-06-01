package io.heckel.ntfy.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.google.android.material.button.MaterialButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.textfield.TextInputEditText
import com.google.android.material.textfield.TextInputLayout
import android.widget.TextView
import io.heckel.ntfy.R
import io.heckel.ntfy.RtspPlayerActivity
import io.heckel.ntfy.stream.StreamManager
import io.heckel.ntfy.util.appPreferences

class CameraSetupActivity : AppCompatActivity() {

    private lateinit var cameraNameLayout: TextInputLayout
    private lateinit var cameraUrlLayout: TextInputLayout
    private lateinit var cameraNameInput: TextInputEditText
    private lateinit var cameraUrlInput: TextInputEditText
    private lateinit var urlErrorText: TextView
    private lateinit var watchButton: MaterialButton
    private lateinit var saveButton: MaterialButton
    private lateinit var savedUrlText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_camera_setup)
        setupToolbar()
        bindViews()
        prefillSavedCamera()
        setupListeners()
    }

    private fun setupToolbar() {
        val toolbar = findViewById<MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Camera"
        toolbar.setNavigationOnClickListener { finish() }
    }

    private fun bindViews() {
        cameraNameLayout = findViewById(R.id.cameraNameLayout)
        cameraUrlLayout  = findViewById(R.id.cameraUrlLayout)
        cameraNameInput  = findViewById(R.id.cameraNameInput)
        cameraUrlInput   = findViewById(R.id.cameraUrlInput)
        urlErrorText     = findViewById(R.id.urlErrorText)
        watchButton      = findViewById(R.id.watchButton)
        saveButton       = findViewById(R.id.saveButton)
        savedUrlText     = findViewById(R.id.savedUrlText)
    }

    private fun prefillSavedCamera() {
        val savedUrl  = appPreferences.dedicatedCameraUrl
        val savedName = appPreferences.dedicatedCameraName
        if (!savedUrl.isNullOrEmpty()) {
            cameraUrlInput.setText(savedUrl)
            savedUrlText.text       = "Saved: $savedUrl"
            savedUrlText.visibility = View.VISIBLE
        }
        if (!savedName.isNullOrEmpty()) {
            cameraNameInput.setText(savedName)
        }
    }

    private fun setupListeners() {
        cameraUrlInput.setOnEditorActionListener { _, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                watchButton.performClick()
                true
            } else false
        }

        watchButton.setOnClickListener {
            val url  = cameraUrlInput.text.toString().trim()
            val name = cameraNameInput.text.toString().trim().ifEmpty { "Camera" }
            if (!validateUrl(url)) return@setOnClickListener
            appPreferences.dedicatedCameraUrl  = url
            appPreferences.dedicatedCameraName = name
            openStream(url, name)
        }

        saveButton.setOnClickListener {
            val url  = cameraUrlInput.text.toString().trim()
            val name = cameraNameInput.text.toString().trim().ifEmpty { "Camera" }
            if (!validateUrl(url)) return@setOnClickListener
            appPreferences.dedicatedCameraUrl  = url
            appPreferences.dedicatedCameraName = name
            savedUrlText.text       = "Saved: $url"
            savedUrlText.visibility = View.VISIBLE
            Snackbar.make(saveButton, "Camera URL saved", Snackbar.LENGTH_SHORT).show()
        }
    }

    private fun validateUrl(url: String): Boolean {
        urlErrorText.visibility = View.GONE
        cameraUrlLayout.error   = null
        return when {
            url.isEmpty() -> {
                cameraUrlLayout.error = "URL is required"
                false
            }
            !url.startsWith("rtsp://") && !url.startsWith("rtsps://") -> {
                cameraUrlLayout.error = "URL must start with rtsp:// or rtsps://"
                false
            }
            else -> true
        }
    }

    private fun openStream(url: String, name: String) {
        // Clear any active notification streams — camera setup is
        // a dedicated single-camera view, completely isolated
        StreamManager.releaseAll()

        // Always go to the single full-screen player
        // Never MultiStreamActivity for this use case
        startActivity(
            Intent(this, RtspPlayerActivity::class.java).apply {
                putExtra("RTSP_URL",    url)
                putExtra("CAMERA_NAME", name)
            }
        )
    }
}