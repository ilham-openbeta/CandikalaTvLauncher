package id.web.ilham.tvlauncher

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

class MainActivity : ComponentActivity() {
    private var resumes by mutableIntStateOf(0)
    private var homePresses by mutableIntStateOf(0)
    private var apps by mutableStateOf(emptyList<App>())

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PipControls.restore(this)
        val prefs = Prefs(this)
        setContent { Launcher(prefs, apps, resumes, homePresses) }
    }

    override fun onResume() {
        super.onResume()
        // Installed apps may have changed while away.
        Thread {
            val loaded = Apps.load(applicationContext)
            runOnUiThread { apps = loaded }
        }.start()
        resumes++
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        PipControls.onFocus(this, hasFocus)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) PipControls.onLauncherKey(this)
        return super.dispatchKeyEvent(event)
    }

    override fun onStop() {
        super.onStop()
        PipControls.restore(this)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homePresses++
    }
}
