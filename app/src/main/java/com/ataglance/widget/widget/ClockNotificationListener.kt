package com.ataglance.widget.widget

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.ataglance.widget.data.SettingsStore
import com.ataglance.widget.data.TimerText
import java.util.Locale

/**
 * Watches Clock app notifications so the widget can show a running timer or
 * stopwatch. The user turns notification access on in system settings.
 */
class ClockNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        update()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        update()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        update()
    }

    private fun update() {
        val active = runCatching { activeNotifications?.toList().orEmpty() }
            .getOrDefault(emptyList())
        val text = active.firstNotNullOfOrNull { sbn ->
            parseClockNotification(sbn.packageName, sbn.notification)
        }
        val store = SettingsStore(applicationContext)
        if (store.loadTimerText() != text) {
            store.saveTimerText(text, System.currentTimeMillis())
            WidgetRenderer.updateAllWidgets(applicationContext)
        }
    }

    companion object {
        fun isClockPackage(packageName: String): Boolean {
            val lower = packageName.lowercase(Locale.US)
            return lower.contains("clock") || lower.contains("deskclock") || lower.contains("alarm")
        }

        fun parseClockNotification(packageName: String, notification: Notification): String? {
            if (!isClockPackage(packageName)) return null
            val extras = notification.extras ?: return null
            val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
            val text = (
                extras.getCharSequence(Notification.EXTRA_TEXT)
                    ?: extras.getCharSequence(Notification.EXTRA_BIG_TEXT)
                )?.toString().orEmpty()
            return TimerText.parse(title, text)
        }
    }
}

object NotificationAccess {

    fun isGranted(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        val expected = ComponentName(context, ClockNotificationListener::class.java)
        return enabled.split(':').any { entry ->
            val parsed = ComponentName.unflattenFromString(entry)
            parsed != null &&
                parsed.packageName == expected.packageName &&
                parsed.className == expected.className
        }
    }
}
