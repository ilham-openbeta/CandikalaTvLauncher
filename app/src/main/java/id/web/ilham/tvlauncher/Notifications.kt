package id.web.ilham.tvlauncher

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class Notice(val key: String, val title: String, val text: String, val open: PendingIntent?, val clearable: Boolean, val icon: ImageBitmap?)

/** Keeps the list of current notifications for the bell on the home screen. */
class NotificationService : NotificationListenerService() {
    override fun onListenerConnected() {
        instance = this
        // In case the box restarted while the picture-in-picture menu was open.
        PipControls.restore(this)
        NowPlaying.start(this)
        refresh()
    }

    override fun onListenerDisconnected() {
        instance = null
        NowPlaying.stop()
        notices = emptyList()
        pictureInPicture = null
    }

    override fun onNotificationPosted(notification: StatusBarNotification?) = refresh()

    override fun onNotificationRemoved(notification: StatusBarNotification?) = refresh()

    private fun refresh() {
        val active = runCatching { activeNotifications.orEmpty() }.getOrDefault(emptyArray())
        // Android TV announces a picture-in-picture window with a system notification that opens its controls.
        val window = active.firstOrNull(::isPictureInPicture)?.notification
        // The notification's ordinary tap expands the window to full screen. The controls (full screen,
        // close, move) are behind the second intent that only TV screens use.
        @Suppress("DEPRECATION")
        val controls = window?.extras?.getBundle("android.tv.EXTENSIONS")?.getParcelable<PendingIntent>("content_intent")
        pictureInPicture = controls ?: window?.contentIntent
        fullScreen = window?.contentIntent
        pictureInPictureTitle = window?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        closeWindow = window?.extras?.getBundle("android.tv.EXTENSIONS")?.let {
            @Suppress("DEPRECATION")
            it.getParcelable<PendingIntent>("delete_intent")
        }
        if (window == null) PipControls.restore(this)
        // The window has its own card and button, so it is not listed again under the bell.
        notices = active.filterNot(::isPictureInPicture).mapNotNull(::notice)
    }

    private fun isPictureInPicture(source: StatusBarNotification) =
        source.packageName == "com.android.systemui" && source.notification.channelId.orEmpty().contains("PIP", ignoreCase = true)

    /** The picture the sender attached, else its app icon. System messages keep their own symbol. */
    private fun icon(source: StatusBarNotification): ImageBitmap? = runCatching {
        val notification = source.notification
        val system = source.packageName == "android" || source.packageName == "com.android.systemui"
        val drawable = notification.getLargeIcon()?.loadDrawable(this)
            ?: (if (system) null else runCatching { packageManager.getApplicationIcon(source.packageName) }.getOrNull())
            ?: notification.smallIcon.loadDrawable(this)?.mutate()?.apply { setTint(Color.WHITE) }
            ?: return null
        val bitmap = Bitmap.createBitmap(96, 96, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, 96, 96)
        drawable.draw(Canvas(bitmap))
        bitmap.asImageBitmap()
    }.getOrNull()

    private fun notice(source: StatusBarNotification): Notice? {
        val notification = source.notification
        // Running services and group headers are not messages to the viewer.
        if (notification.flags and (Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_FOREGROUND_SERVICE) != 0) return null
        val title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return null
        val text = (notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: notification.extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        return Notice(source.key, title, text, notification.contentIntent, source.isClearable, icon(source))
    }

    companion object {
        var notices by mutableStateOf(emptyList<Notice>())
            private set
        var pictureInPicture by mutableStateOf<PendingIntent?>(null)
            private set

        var pictureInPictureTitle by mutableStateOf<String?>(null)
            private set

        private var closeWindow: PendingIntent? = null
        private var fullScreen: PendingIntent? = null

        /** Brings the floating window back to the whole screen; false when there is none. */
        fun expandPictureInPicture(): Boolean = runCatching { fullScreen?.send() != null }.getOrDefault(false)

        /** Asks the system for the picture-in-picture menu; use [PipControls.open], which makes moving work. */
        fun sendPictureInPictureMenu(): Boolean = runCatching { pictureInPicture?.send() != null }.getOrDefault(false)

        fun closePictureInPicture() {
            runCatching { closeWindow?.send() }
        }

        private var instance: NotificationService? = null

        fun clearAll() {
            runCatching { instance?.cancelAllNotifications() }
        }

        fun hasAccess(context: Context): Boolean {
            val mine = ComponentName(context, NotificationService::class.java)
            return Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
                ?.split(':')?.any { ComponentName.unflattenFromString(it) == mine } == true
        }
    }
}
