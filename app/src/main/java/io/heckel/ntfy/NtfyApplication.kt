package io.heckel.ntfy

import android.app.Application
import io.heckel.ntfy.data.AppDatabase
import io.heckel.ntfy.repo.CameraRepository
import io.heckel.ntfy.prefs.AppPreferences

class NtfyApplication : Application() {

    val database: AppDatabase by lazy {
        AppDatabase.getInstance(this)
    }

    val cameraRepository: CameraRepository by lazy {
        CameraRepository(database.cameraDao())
    }

    val appPreferences: AppPreferences by lazy {
        AppPreferences(this)
    }
}