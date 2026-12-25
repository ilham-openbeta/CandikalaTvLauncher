package id.web.ilham.tvlauncher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * Opens this launcher from the remote's Home button. Used on boxes whose firmware will not
 * accept a third-party default home app.
 */
class HomeButtonService : AccessibilityService() {
    private var lastHomeUp = 0L

    override fun onServiceConnected() {
        // Right after a restart the stock home is showing.
        val justBooted = SystemClock.elapsedRealtime() < 3 * 60_000L && PipControls.restoredAt == 0L
        if (Prefs(this).takeHome && (justBooted || PipControls.homeWasPressed())) openLauncher()
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME || !Prefs(this).takeHome) return false
        if (event.action == KeyEvent.ACTION_UP) {
            // Holding Home, or pressing it twice, opens the picture-in-picture controls.
            val held = event.eventTime - event.downTime >= 500
            // The pause between the presses, so a slow release does not count against it.
            val twice = event.downTime - lastHomeUp < 600
            lastHomeUp = event.eventTime
            if (!(held || twice) || !PipControls.open(this)) openLauncher()
        }
        return true
    }

    private fun openLauncher() = startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit
}
