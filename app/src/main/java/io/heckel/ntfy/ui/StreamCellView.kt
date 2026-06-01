package io.heckel.ntfy.ui

import android.content.Context
import android.os.CountDownTimer
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.ui.PlayerView
import io.heckel.ntfy.R
import io.heckel.ntfy.stream.StreamManager

class StreamCellView(
    private val context: Context,
    private val cellRoot: FrameLayout,
    private val onStreamRemoved: (cameraId: String) -> Unit
) {
    private val playerView: PlayerView   = cellRoot.findViewById(R.id.playerView)
    private val labelView: TextView      = cellRoot.findViewById(R.id.cameraLabel)
    private val errorView: LinearLayout  = cellRoot.findViewById(R.id.errorOverlay)
    private val errorMessage: TextView   = cellRoot.findViewById(R.id.errorMessage)
    private val retryButton: TextView    = cellRoot.findViewById(R.id.retryButton)
    private val removeButton: TextView   = cellRoot.findViewById(R.id.removeButton)

    private var currentCameraId: String? = null
    private var timeoutTimer: CountDownTimer? = null

    // 15 second timeout — if still buffering after this, show error
    private val BUFFER_TIMEOUT_MS = 15_000L

    fun bind(cameraId: String?) {
        cancelTimeout()
        clearPlayerListener()

        if (cameraId == null) {
            cellRoot.visibility = View.INVISIBLE
            playerView.player   = null
            currentCameraId     = null
            return
        }

        currentCameraId     = cameraId
        cellRoot.visibility = View.VISIBLE
        hideError()

        val entry = StreamManager.getEntry(cameraId)
        if (entry == null) {
            showError("Stream unavailable")
            return
        }

        // Set camera name label
        labelView.text       = entry.cameraName
        labelView.visibility = View.VISIBLE

        // Attach player
        playerView.player = entry.player

        // Start buffering timeout
        startBufferingTimeout(cameraId)

        // Listen for player state changes on this cell
        entry.player.addListener(object : Player.Listener {
            override fun onPlaybackStateChanged(state: Int) {
                when (state) {
                    Player.STATE_READY -> {
                        cancelTimeout()
                        hideError()
                    }
                    Player.STATE_BUFFERING -> {
                        startBufferingTimeout(cameraId)
                    }
                    Player.STATE_ENDED -> {
                        showError("Stream ended")
                    }
                    Player.STATE_IDLE -> { /* no-op */ }
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                cancelTimeout()
                showError(friendlyError(error))
            }
        })

        // Retry button
        retryButton.setOnClickListener {
            retryStream(cameraId)
        }

        // Remove button — long press on cell or tap X
        removeButton.setOnClickListener {
            removeStream(cameraId)
        }
    }

    private fun retryStream(cameraId: String) {
        val entry = StreamManager.getEntry(cameraId) ?: return
        hideError()
        playerView.player = null

        // Release old player and create fresh one via StreamManager
        StreamManager.removeStream(cameraId)
        StreamManager.addStream(
            cameraId   = cameraId,
            rtspUrl    = entry.rtspUrl,
            cameraName = entry.cameraName,
            context    = context
        )

        // Rebind with new player
        bind(cameraId)
    }

    private fun removeStream(cameraId: String) {
        playerView.player = null
        StreamManager.removeStream(cameraId)
        onStreamRemoved(cameraId)
    }

    private fun startBufferingTimeout(cameraId: String) {
        cancelTimeout()
        timeoutTimer = object : CountDownTimer(BUFFER_TIMEOUT_MS, BUFFER_TIMEOUT_MS) {
            override fun onTick(millisUntilFinished: Long) { /* no-op */ }
            override fun onFinish() {
                val player = StreamManager.getPlayer(cameraId)
                if (player?.playbackState == Player.STATE_BUFFERING) {
                    showError("Connection timed out")
                }
            }
        }.start()
    }

    private fun cancelTimeout() {
        timeoutTimer?.cancel()
        timeoutTimer = null
    }

    private fun clearPlayerListener() {
        // Detach view from current player before rebinding
        playerView.player = null
    }

    private fun showError(message: String) {
        errorMessage.text    = message
        errorView.visibility = View.VISIBLE
    }

    private fun hideError() {
        errorView.visibility = View.GONE
    }

    private fun friendlyError(error: PlaybackException): String {
        return when {
            error.message?.contains("connect", ignoreCase = true) == true ->
                "Cannot reach camera"
            error.message?.contains("timeout", ignoreCase = true) == true ->
                "Connection timed out"
            error.message?.contains("404") == true ->
                "Stream not found"
            error.message?.contains("401") == true ||
                    error.message?.contains("403") == true ->
                "Authentication failed"
            else -> "Stream error"
        }
    }

    fun release() {
        cancelTimeout()
        playerView.player = null
    }
}