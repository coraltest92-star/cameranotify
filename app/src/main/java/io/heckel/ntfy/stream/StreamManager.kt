package io.heckel.ntfy.stream

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer

data class StreamEntry(
    val cameraId: String,
    val rtspUrl: String,
    val cameraName: String,
    val player: ExoPlayer
)

object StreamManager {

    private val _streams = LinkedHashMap<String, StreamEntry>()

    val activeCount: Int
        get() = _streams.size

    val activeCameraIds: List<String>
        get() = _streams.keys.toList()

    fun addStream(
        cameraId: String,
        rtspUrl: String,
        cameraName: String = cameraId,
        context: Context
    ): Boolean {
        if (_streams.containsKey(cameraId)) return false
        val player = ExoPlayer.Builder(context.applicationContext).build().apply {
            setMediaItem(MediaItem.fromUri(rtspUrl))
            prepare()
            playWhenReady = true
        }
        _streams[cameraId] = StreamEntry(cameraId, rtspUrl, cameraName, player)
        return true
    }

    fun getEntry(cameraId: String): StreamEntry?  = _streams[cameraId]
    fun getPlayer(cameraId: String): ExoPlayer?   = _streams[cameraId]?.player
    fun isPlaying(cameraId: String): Boolean      = _streams.containsKey(cameraId)

    fun removeStream(cameraId: String) {
        _streams.remove(cameraId)?.player?.release()
    }

    fun releaseAll() {
        _streams.values.forEach { it.player.release() }
        _streams.clear()
    }

    fun getPages(): List<List<String>>  = activeCameraIds.chunked(4)

    fun pageCount(): Int =
        if (_streams.isEmpty()) 0
        else ((_streams.size - 1) / 4) + 1

    fun pageIndexFor(cameraId: String): Int {
        val index = activeCameraIds.indexOf(cameraId)
        return if (index < 0) 0 else index / 4
    }
}