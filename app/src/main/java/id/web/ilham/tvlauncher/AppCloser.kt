package id.web.ilham.tvlauncher

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast

/**
 * Stops another app completely. Closing its window leaves it playing in the background, and Android
 * gives ordinary apps no way to stop one another, so this uses root. The root manager asks the owner
 * the first time.
 */
object AppCloser {
    private val protected = setOf("android", "com.android.systemui", "com.google.android.tvlauncher", "com.google.android.gms")
    private val name = Regex("[A-Za-z0-9_.]+")

    fun close(context: Context, packages: Set<String>) {
        val app = context.applicationContext
        val wanted = packages.filter { it != app.packageName && it !in protected && name.matches(it) }
        if (wanted.isEmpty()) return
        Thread {
            val stopped = runCatching {
                val command = wanted.joinToString(";") { "am force-stop $it" }
                ProcessBuilder("su", "-c", command).start().waitFor() == 0
            }.getOrDefault(false)
            if (!stopped) {
                Handler(Looper.getMainLooper()).post { Toast.makeText(app, R.string.close_needs_root, Toast.LENGTH_LONG).show() }
            }
        }.start()
    }
}
