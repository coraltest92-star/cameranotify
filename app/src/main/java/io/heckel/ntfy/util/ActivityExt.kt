package io.heckel.ntfy.util

import android.app.Activity
import io.heckel.ntfy.prefs.AppPreferences
import io.heckel.ntfy.repo.CameraRepository

val Activity.appPreferences: AppPreferences
    get() = (application as io.heckel.ntfy.app.Application).appPreferences

val Activity.cameraRepository: CameraRepository
    get() = (application as io.heckel.ntfy.app.Application).cameraRepository