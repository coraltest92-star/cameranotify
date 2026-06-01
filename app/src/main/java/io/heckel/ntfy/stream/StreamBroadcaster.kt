package io.heckel.ntfy.stream

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.localbroadcastmanager.content.LocalBroadcastManager

object StreamBroadcaster {

    const val ACTION_NEW_STREAM = "io.heckel.ntfy.NEW_RTSP_STREAM"
    const val EXTRA_RTSP_URL    = "rtsp_url"
    const val EXTRA_CAMERA_ID   = "camera_id"
    const val EXTRA_CAMERA_NAME = "camera_name"

    // Call this right after notificationManager.notify() in NotificationService.kt
    // It does nothing if the click URL is not an RTSP stream
    fun dispatchIfRtsp(context: Context, clickUrl: String?) {
        if (clickUrl.isNullOrEmpty()) return
        if (!clickUrl.startsWith("rtsp://") &&
            !clickUrl.startsWith("rtsps://")) return

        val cameraId   = deriveCameraId(clickUrl)
        val cameraName = deriveCameraName(clickUrl, cameraId)

        val intent = Intent(ACTION_NEW_STREAM).apply {
            putExtra(EXTRA_RTSP_URL,    clickUrl)
            putExtra(EXTRA_CAMERA_ID,   cameraId)
            putExtra(EXTRA_CAMERA_NAME, cameraName)
        }
        LocalBroadcastManager
            .getInstance(context.applicationContext)
            .sendBroadcast(intent)
    }

    // host:port/path — same camera URL always produces the same ID
    private fun deriveCameraId(rtspUrl: String): String {
        return try {
            val uri  = Uri.parse(rtspUrl)
            val host = uri.host ?: return rtspUrl
            val port = if (uri.port != -1) ":${uri.port}" else ""
            val path = uri.path ?: ""
            "$host$port$path"
        } catch (e: Exception) { rtspUrl }
    }

    private fun deriveCameraName(rtspUrl: String, fallback: String): String {
        return try {
            Uri.parse(rtspUrl).host ?: fallback
        } catch (e: Exception) { fallback }
    }
}