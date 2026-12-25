package id.web.ilham.tvlauncher

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class Notice(val key: String, val title: String, val text: String, val open: PendingIntent?, val clearable: Boolean)

/** Keeps the list of current notifications for the bell on the home screen. */
class NotificationService : NotificationListenerService() {
    override fun onListenerConnected() {
        instance = this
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
        pictureInPicture = window?.contentIntent
        pictureInPictureTitle = window?.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()
        // The window has its own card and button, so it is not listed again under the bell.
        notices = active.filterNot(::isPictureInPicture).mapNotNull(::notice)
    }

    private fun isPictureInPicture(source: StatusBarNotification) =
        source.packageName == "com.android.systemui" && source.notification.channelId.orEmpty().contains("PIP", ignoreCase = true)

    private fun notice(source: StatusBarNotification): Notice? {
        val notification = source.notification
        // Running services and group headers are not messages to the viewer.
        if (notification.flags and (Notification.FLAG_GROUP_SUMMARY or Notification.FLAG_FOREGROUND_SERVICE) != 0) return null
        val title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: return null
        val text = (notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
            ?: notification.extras.getCharSequence(Notification.EXTRA_TEXT))?.toString().orEmpty()
        return Notice(source.key, title, text, notification.contentIntent, source.isClearable)
    }

    companion object {
        var notices by mutableStateOf(emptyList<Notice>())
            private set
        var pictureInPicture by mutableStateOf<PendingIntent?>(null)
            private set

        var pictureInPictureTitle by mutableStateOf<String?>(null)
            private set

        /** Opens the controls of the picture-in-picture window; false when there is none. */
        fun showPictureInPicture(): Boolean = runCatching { pictureInPicture?.send() != null }.getOrDefault(false)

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
