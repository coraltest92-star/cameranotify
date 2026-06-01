package io.heckel.ntfy

import android.content.pm.ActivityInfo
import android.os.Bundle
import android.view.View
import android.widget.ProgressBar
import android.widget.RelativeLayout
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView

class RtspPlayerActivity : AppCompatActivity() {

    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var bufferingSpinner: ProgressBar
    private var rtspUrl: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        rtspUrl = intent.getStringExtra("RTSP_URL") ?: run {
            finish()
            return
        }

        // Root layout
        val root = RelativeLayout(this)

        // Player view
        playerView = PlayerView(this).apply {
            useController = true          // FIX: correct API (not setShowControls)
            keepScreenOn = true
        }
        root.addView(playerView, RelativeLayout.LayoutParams(
            RelativeLayout.LayoutParams.MATCH_PARENT,
            RelativeLayout.LayoutParams.MATCH_PARENT
        ))

        // Buffering spinner — centered on top of player
        bufferingSpinner = ProgressBar(this).apply {
            isIndeterminate = true
            visibility = View.VISIBLE  // show immediately while connecting
        }
        val spinnerParams = RelativeLayout.LayoutParams(150, 150).apply {
            addRule(RelativeLayout.CENTER_IN_PARENT)
        }
        root.addView(bufferingSpinner, spinnerParams)

        setContentView(root)
        initPlayer()
    }

    private fun initPlayer() {
        val url = rtspUrl ?: return

        player = ExoPlayer.Builder(this).build().apply {
            playerView.player = this
            setMediaItem(MediaItem.fromUri(url))
            addListener(playerListener)  // FIX: attach error + state listener
            prepare()
            playWhenReady = true
        }
    }

    // FIX: Restore player when user returns to the activity
    override fun onStart() {
        super.onStart()
        if (player == null) {
            initPlayer()
        }
    }

    override fun onStop() {
        super.onStop()
        player?.removeListener(playerListener)
        playerView.player = null          // FIX: null the view's reference first
        player?.release()
        player = null
    }

    // Buffering indicator + error handling
    private val playerListener = object : Player.Listener {

        override fun onPlaybackStateChanged(playbackState: Int) {
            when (playbackState) {
                Player.STATE_BUFFERING -> {
                    bufferingSpinner.visibility = View.VISIBLE
                }
                Player.STATE_READY -> {
                    bufferingSpinner.visibility = View.GONE
                }
                Player.STATE_ENDED -> {
                    // RTSP live streams shouldn't end — treat as error
                    bufferingSpinner.visibility = View.GONE
                    Toast.makeText(
                        this@RtspPlayerActivity,
                        "Stream ended",
                        Toast.LENGTH_LONG
                    ).show()
                }
                Player.STATE_IDLE -> {
                    bufferingSpinner.visibility = View.GONE
                }
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            bufferingSpinner.visibility = View.GONE
            Toast.makeText(
                this@RtspPlayerActivity,
                "Stream error: ${error.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}