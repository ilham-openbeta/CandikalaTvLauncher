package id.web.ilham.tvlauncher

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

data class Track(
    val packageName: String,
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val playing: Boolean,
    val open: PendingIntent?,
)

/**
 * What another app is playing, read from its media session. Notification access is what permits this.
 * Apps that publish no session cannot be shown.
 */
object NowPlaying {
    var track by mutableStateOf<Track?>(null)
        private set

    private var manager: MediaSessionManager? = null
    private var controllers = emptyList<MediaController>()
    private var current: MediaController? = null

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = choose()
        override fun onMetadataChanged(metadata: MediaMetadata?) = choose()
    }
    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { watch(it.orEmpty()) }

    fun start(context: Context) {
        val listener = ComponentName(context, NotificationService::class.java)
        val found = context.getSystemService(MediaSessionManager::class.java) ?: return
        runCatching {
            found.addOnActiveSessionsChangedListener(sessions, listener)
            manager = found
            watch(found.getActiveSessions(listener))
        }
    }

    fun stop() {
        manager?.removeOnActiveSessionsChangedListener(sessions)
        manager = null
        watch(emptyList())
    }

    private fun watch(found: List<MediaController>) {
        controllers.forEach { it.unregisterCallback(callback) }
        controllers = found
        controllers.forEach { it.registerCallback(callback) }
        choose()
    }

    private fun choose() {
        // A session that is playing wins over a paused one.
        val playing = controllers.filter { it.playbackState?.state in setOf(PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING) }
        val chosen = playing.firstOrNull { title(it.metadata) != null } ?: playing.firstOrNull()
            ?: controllers.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED && title(it.metadata) != null }
        current = chosen
        val metadata = chosen?.metadata
        track = if (chosen == null) {
            null
        } else {
            Track(
                chosen.packageName,
                title(metadata).orEmpty(),
                metadata?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString()
                    ?: metadata?.getText(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.toString().orEmpty(),
                metadata?.let(::art)?.asImageBitmap(),
                chosen.playbackState?.state == PlaybackState.STATE_PLAYING,
                chosen.sessionActivity,
            )
        }
    }

    private fun title(metadata: MediaMetadata?): String? =
        (metadata?.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE) ?: metadata?.getText(MediaMetadata.METADATA_KEY_TITLE))
            ?.toString()?.takeIf { it.isNotBlank() }

    private fun art(metadata: MediaMetadata): Bitmap? = metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

    fun toggle() {
        val controls = current?.transportControls ?: return
        if (track?.playing == true) controls.pause() else controls.play()
    }

    fun end() {
        current?.transportControls?.stop()
    }

    fun next() {
        current?.transportControls?.skipToNext()
    }

    fun previous() {
        current?.transportControls?.skipToPrevious()
    }
}
