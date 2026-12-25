package id.web.ilham.tvlauncher

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings

/**
 * Opens the system's picture-in-picture menu so that it can also move the window.
 *
 * Android TV ignores the arrow keys in its "move" mode while any accessibility service is on, and this
 * launcher needs one for the Home button. So the services are switched off while the menu is open and put
 * back when it closes. This needs WRITE_SECURE_SETTINGS, granted once with `adb shell pm grant`;
 * without it the menu still opens, only moving does not work.
 */
object PipControls {
    private const val SAVED = "pausedAccessibility"
    private val main = Handler(Looper.getMainLooper())
    private var openedAt = 0L
    private var lostFocus = false
    private var timeout: Runnable? = null

    var restoredAt = 0L
        private set

    private var homeAt = 0L
    private var listening = false

    // With the services paused, a Home press goes to the box's own launcher. The system still announces it.
    private val home = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.getStringExtra("reason") != "homekey") return
            homeAt = SystemClock.elapsedRealtime()
            restore(context.applicationContext)
        }
    }

    /** Whether Home was pressed while the menu was open, so this launcher should come forward. */
    fun homeWasPressed() = homeAt != 0L && SystemClock.elapsedRealtime() - homeAt < 5_000

    private fun listen(context: Context) {
        if (listening) return
        @Suppress("DEPRECATION")
        val filter = IntentFilter(Intent.ACTION_CLOSE_SYSTEM_DIALOGS)
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(home, filter, Context.RECEIVER_EXPORTED)
        } else {
            context.registerReceiver(home, filter)
        }
        listening = true
    }

    /** False when there is no picture-in-picture window. */
    fun open(context: Context): Boolean {
        if (NotificationService.pictureInPicture == null) return false
        val app = context.applicationContext
        if (app.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) != PackageManager.PERMISSION_GRANTED) {
            return NotificationService.sendPictureInPictureMenu()
        }
        main.post {
            pause(app)
            // Give the system a moment to notice before it builds the menu.
            main.postDelayed({
                openedAt = SystemClock.elapsedRealtime()
                lostFocus = false
                if (!NotificationService.sendPictureInPictureMenu()) restore(app)
            }, 400)
        }
        return true
    }

    private fun pause(context: Context) {
        val resolver = context.contentResolver
        val services = Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
        if (services.isNullOrEmpty()) return
        // Written to disk first, so the services come back even if this process dies with the menu open.
        store(context).edit().putString(SAVED, services).commit()
        listen(context)
        Settings.Secure.putString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, "")
        Settings.Secure.putInt(resolver, Settings.Secure.ACCESSIBILITY_ENABLED, 0)
        timeout?.let(main::removeCallbacks)
        timeout = Runnable { restore(context) }.also { main.postDelayed(it, 120_000) }
    }

    fun restore(context: Context) {
        val services = store(context).getString(SAVED, null) ?: return
        runCatching {
            restoredAt = SystemClock.elapsedRealtime()
            Settings.Secure.putString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, services)
            Settings.Secure.putInt(context.contentResolver, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            store(context).edit().remove(SAVED).commit()
            timeout?.let(main::removeCallbacks)
            openedAt = 0
        }
    }

    /** The menu takes the focus from the launcher and hands it back when it closes. */
    fun onFocus(context: Context, focused: Boolean) {
        if (openedAt == 0L) return
        if (!focused) lostFocus = true else if (lostFocus) restore(context)
    }

    /** A key reaching the launcher means the menu no longer has the remote. */
    fun onLauncherKey(context: Context) {
        if (openedAt != 0L && SystemClock.elapsedRealtime() - openedAt > 1500) restore(context)
    }

    private fun store(context: Context) = context.getSharedPreferences("pip", Context.MODE_PRIVATE)
}
