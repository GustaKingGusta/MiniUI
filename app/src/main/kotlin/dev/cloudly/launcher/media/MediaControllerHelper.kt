package dev.cloudly.launcher.media

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Immutable
import dev.cloudly.launcher.notifications.MiniNotificationListener
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@Immutable
data class NowPlaying(
    val title: String,
    val artist: String?,
    val isPlaying: Boolean,
    val packageName: String,
    val artwork: Bitmap? = null,
    val progress: Float = 0f,
)

class MediaControllerHelper(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())
    private val component = ComponentName(context, MiniNotificationListener::class.java)
    private val _nowPlaying = MutableStateFlow<NowPlaying?>(null)
    val nowPlaying: StateFlow<NowPlaying?> = _nowPlaying.asStateFlow()
    private var controller: MediaController? = null

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attach(controllers?.firstOrNull())
        }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
    }

    private val manager: MediaSessionManager?
        get() = context.getSystemService(MediaSessionManager::class.java)

    fun start() {
        val sessionManager = manager ?: return
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, component, handler)
            attach(sessionManager.getActiveSessions(component).firstOrNull())
        } catch (_: SecurityException) {
        }
    }

    fun stop() {
        try {
            manager?.removeOnActiveSessionsChangedListener(sessionsListener)
        } catch (_: Exception) {
        }
        controller?.unregisterCallback(callback)
        controller = null
    }

    private fun attach(next: MediaController?) {
        if (controller?.sessionToken == next?.sessionToken) {
            publish()
            return
        }
        controller?.unregisterCallback(callback)
        controller = next
        next?.registerCallback(callback, handler)
        publish()
    }

    private fun publish() {
        val current = controller
        if (current == null) {
            _nowPlaying.value = null
            return
        }
        val state = current.playbackState?.state
        if (state != PlaybackState.STATE_PLAYING && state != PlaybackState.STATE_PAUSED) {
            _nowPlaying.value = null
            return
        }
        val metadata = current.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
        if (title.isNullOrBlank()) {
            _nowPlaying.value = null
            return
        }
        val duration = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 0L
        val position = current.playbackState?.position ?: 0L
        _nowPlaying.value = NowPlaying(
            title = title,
            artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST),
            isPlaying = state == PlaybackState.STATE_PLAYING,
            packageName = current.packageName,
            artwork = extractArtwork(metadata),
            progress = if (duration > 0L && position >= 0L) {
                (position.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            },
        )
    }

    private fun extractArtwork(metadata: MediaMetadata?): Bitmap? {
        val source = metadata?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: metadata?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: return null
        return runCatching {
            val scaled = Bitmap.createScaledBitmap(source, 64, 64, true)
            if (scaled !== source && source.isMutable && !source.isRecycled) source.recycle()
            scaled
        }.getOrNull()
    }

    fun toggle() {
        val current = controller ?: return
        if (current.playbackState?.state == PlaybackState.STATE_PLAYING) {
            current.transportControls.pause()
        } else {
            current.transportControls.play()
        }
    }

    fun next() {
        controller?.transportControls?.skipToNext()
    }

    fun previous() {
        controller?.transportControls?.skipToPrevious()
    }
}
