package id.web.ilham.tvlauncher

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.AudioPlaybackConfiguration
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext

/**
 * Whether media or game sound is playing on the box. Android does not tell ordinary apps which app it comes
 * from, only that it is there. Interface clicks and notification sounds are not counted.
 */
@Composable
fun soundPlaying(): Boolean {
    val context = LocalContext.current.applicationContext
    var playing by remember { mutableStateOf(false) }
    DisposableEffect(context) {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        fun check(configs: List<AudioPlaybackConfiguration>) {
            playing = configs.any {
                it.audioAttributes.usage in setOf(AudioAttributes.USAGE_MEDIA, AudioAttributes.USAGE_GAME, AudioAttributes.USAGE_UNKNOWN)
            }
        }
        val callback = object : AudioManager.AudioPlaybackCallback() {
            override fun onPlaybackConfigChanged(configs: MutableList<AudioPlaybackConfiguration>) = check(configs)
        }
        audio.registerAudioPlaybackCallback(callback, Handler(Looper.getMainLooper()))
        check(audio.activePlaybackConfigurations)
        onDispose { audio.unregisterAudioPlaybackCallback(callback) }
    }
    return playing
}
