package id.web.ilham.tvlauncher

import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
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

    /** Sessions the owner closed from the card; they stay off it until they play again. */
    private val dismissed = mutableSetOf<MediaSession.Token>()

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
        val playing = controllers.filter(::isPlaying)
        playing.forEach { dismissed.remove(it.sessionToken) }
        val chosen = playing.firstOrNull { title(it.metadata) != null } ?: playing.firstOrNull()
            ?: controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PAUSED && title(it.metadata) != null && it.sessionToken !in dismissed
            }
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

    private fun isPlaying(controller: MediaController) =
        controller.playbackState?.state in setOf(PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING)

    /**
     * Stops whatever is playing without closing any app. Media sessions are told to stop, and the audio is
     * taken over for a moment, which also silences players that have no session.
     */
    fun end(context: Context) {
        (controllers.filter(::isPlaying) + listOfNotNull(current)).distinctBy { it.sessionToken }.forEach {
            dismissed.add(it.sessionToken)
            // Some players only understand one of the two.
            it.transportControls.pause()
            it.transportControls.stop()
        }
        val audio = context.applicationContext.getSystemService(AudioManager::class.java) ?: return
        val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
            .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
            .setOnAudioFocusChangeListener {}
            .build()
        if (audio.requestAudioFocus(request) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED) {
            Handler(Looper.getMainLooper()).postDelayed({ audio.abandonAudioFocusRequest(request) }, 1000)
        }
        choose()
    }

    fun next() {
        current?.transportControls?.skipToNext()
    }

    fun previous() {
        current?.transportControls?.skipToPrevious()
    }
}
