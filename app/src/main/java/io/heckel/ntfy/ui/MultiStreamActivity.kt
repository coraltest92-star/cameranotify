package io.heckel.ntfy.ui

import android.app.PictureInPictureParams
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.localbroadcastmanager.content.LocalBroadcastManager
import androidx.viewpager2.widget.ViewPager2
import io.heckel.ntfy.R
import io.heckel.ntfy.stream.StreamBroadcaster
import io.heckel.ntfy.stream.StreamManager

class MultiStreamActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_RTSP_URL    = "RTSP_URL"
        const val EXTRA_CAMERA_ID   = "CAMERA_ID"
        const val EXTRA_CAMERA_NAME = "CAMERA_NAME"
    }

    private lateinit var viewPager: ViewPager2
    private lateinit var pagerAdapter: StreamPagerAdapter
    private lateinit var pageIndicator: LinearLayout
    private lateinit var streamCountBadge: TextView
    private lateinit var closeButton: ImageButton

    // Receives new RTSP streams automatically while this activity
    // is visible — no user tap required
    private val streamReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            val rtspUrl    = intent.getStringExtra(StreamBroadcaster.EXTRA_RTSP_URL)    ?: return
            val cameraId   = intent.getStringExtra(StreamBroadcaster.EXTRA_CAMERA_ID)   ?: return
            val cameraName = intent.getStringExtra(StreamBroadcaster.EXTRA_CAMERA_NAME) ?: cameraId
            addStreamToSession(rtspUrl, cameraId, cameraName)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        setContentView(R.layout.activity_multi_stream)

        // Fresh launch = new session.
        // Clear everything so no leftover streams from any previous
        // session appear on screen.
        StreamManager.releaseAll()

        bindViews()
        setupViewPager()
        setupCloseButton()
        handleIncomingStream(intent)
    }

    // Called when activity is already alive (singleTask) and user
    // manually taps another notification
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        // Same session — do NOT clear StreamManager
        handleIncomingStream(intent)
    }

    override fun onStart() {
        super.onStart()
        LocalBroadcastManager.getInstance(this).registerReceiver(
            streamReceiver,
            IntentFilter(StreamBroadcaster.ACTION_NEW_STREAM)
        )
    }

    override fun onStop() {
        super.onStop()
        LocalBroadcastManager.getInstance(this)
            .unregisterReceiver(streamReceiver)
    }

    private fun bindViews() {
        viewPager        = findViewById(R.id.streamViewPager)
        pageIndicator    = findViewById(R.id.pageIndicator)
        streamCountBadge = findViewById(R.id.streamCountBadge)
        closeButton      = findViewById(R.id.closeButton)
    }

    private fun setupViewPager() {
        pagerAdapter = StreamPagerAdapter(this)
        viewPager.adapter = pagerAdapter
        viewPager.isUserInputEnabled = true
        viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateDotIndicators(position)
            }
        })
    }

    private fun setupCloseButton() {
        closeButton.setOnClickListener {
            StreamManager.releaseAll()
            finish()
        }
    }

    // Single entry point for adding a stream — used by both
    // manual notification tap and automatic broadcast receiver
    fun addStreamToSession(rtspUrl: String, cameraId: String, cameraName: String) {
        val added = StreamManager.addStream(
            cameraId   = cameraId,
            rtspUrl    = rtspUrl,
            cameraName = cameraName,
            context    = applicationContext
        )
        if (!added) return  // same camera already playing — skip

        val previousPageCount = pagerAdapter.itemCount
        val newPageCount      = StreamManager.pageCount()
        val newPageCreated    = newPageCount > previousPageCount

        pagerAdapter.refresh()

        if (newPageCreated) {
            viewPager.post {
                viewPager.setCurrentItem(newPageCount - 1, true)
            }
        } else {
            notifyAllPages()
        }

        updateDotIndicators(viewPager.currentItem)
        updateStreamCount()
    }

    private fun handleIncomingStream(intent: Intent) {
        val rtspUrl    = intent.getStringExtra(EXTRA_RTSP_URL)    ?: return
        val cameraId   = intent.getStringExtra(EXTRA_CAMERA_ID)   ?: return
        val cameraName = intent.getStringExtra(EXTRA_CAMERA_NAME) ?: cameraId
        addStreamToSession(rtspUrl, cameraId, cameraName)
    }

    fun onStreamRemoved(cameraId: String) {
        if (StreamManager.activeCount == 0) {
            finish()
            return
        }
        pagerAdapter.refresh()
        notifyAllPages()
        updateDotIndicators(viewPager.currentItem)
        updateStreamCount()
    }

    private fun notifyAllPages() {
        supportFragmentManager.fragments
            .filterIsInstance<StreamPageFragment>()
            .forEach { it.bindStreams() }
    }

    private fun updateStreamCount() {
        val count = StreamManager.activeCount
        streamCountBadge.text =
            if (count == 1) "1 stream" else "$count streams"
    }

    private fun updateDotIndicators(selectedPage: Int) {
        pageIndicator.removeAllViews()
        val total = pagerAdapter.itemCount
        if (total <= 1) {
            pageIndicator.visibility = View.GONE
            return
        }
        pageIndicator.visibility = View.VISIBLE
        for (i in 0 until total) {
            val dot = View(this).apply {
                val size = if (i == selectedPage) 10.dpToPx() else 7.dpToPx()
                layoutParams = LinearLayout.LayoutParams(size, size).apply {
                    setMargins(4.dpToPx(), 0, 4.dpToPx(), 0)
                }
                setBackgroundResource(
                    if (i == selectedPage) android.R.drawable.presence_online
                    else android.R.drawable.presence_invisible
                )
            }
            pageIndicator.addView(dot)
        }
    }

    private fun Int.dpToPx(): Int =
        (this * resources.displayMetrics.density).toInt()

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            enterPictureInPictureMode(
                PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(16, 9))
                    .build()
            )
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        val v = if (isInPictureInPictureMode) View.GONE else View.VISIBLE
        closeButton.visibility      = v
        streamCountBadge.visibility = v
        pageIndicator.visibility    = v
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isFinishing) StreamManager.releaseAll()
    }
}