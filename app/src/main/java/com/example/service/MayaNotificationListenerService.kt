package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.data.local.MayaDatabase
import com.example.data.local.NotificationLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MayaNotificationListenerService : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val posted = sbn ?: return
        if (posted.packageName == packageName) return
        val extras = posted.notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        val appName = runCatching {
            val ai = packageManager.getApplicationInfo(posted.packageName, 0)
            packageManager.getApplicationLabel(ai).toString()
        }.getOrDefault(posted.packageName)

        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                MayaDatabase.getInstance(applicationContext).notificationLogDao().insert(
                    NotificationLogEntity(
                        appName = appName,
                        title = title,
                        text = text,
                        timestamp = posted.postTime,
                    )
                )
            }
        }
    }

    companion object {
        fun isPermissionGranted(context: Context): Boolean {
            val enabledListeners = Settings.Secure.getString(
                context.contentResolver,
                "enabled_notification_listeners",
            ).orEmpty()
            val expected = ComponentName(context, MayaNotificationListenerService::class.java).flattenToString()
            return enabledListeners.contains(expected)
        }
    }
}
