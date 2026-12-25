package com.example.service

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.MayaDatabase
import com.example.data.model.RepeatFrequency
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        if (reminderId <= 0L) return
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "MAYA Reminder"
        val description = intent.getStringExtra(EXTRA_DESC).orEmpty()
        val nm = context.getSystemService(NotificationManager::class.java)

        when (intent.action) {
            ACTION_SNOOZE -> {
                nm?.cancel(reminderId.toInt())
                ReminderAlarmScheduler(context).schedule(
                    reminderId = reminderId,
                    title = title,
                    description = description,
                    triggerAtMillis = System.currentTimeMillis() + 10 * 60 * 1000L,
                )
            }

            ACTION_DONE -> {
                nm?.cancel(reminderId.toInt())
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        val dao = MayaDatabase.getInstance(context).reminderDao()
                        val item = dao.getById(reminderId)
                        if (item != null) {
                            dao.update(item.copy(isCompleted = true))
                        }
                    }
                    pending.finish()
                }
            }

            else -> {
                MayaNotificationHelper.showReminderNotification(
                    context = context,
                    reminderId = reminderId,
                    title = title,
                    description = description,
                )
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    runCatching {
                        val dao = MayaDatabase.getInstance(context).reminderDao()
                        val item = dao.getById(reminderId)
                        if (item != null && !item.isCompleted) {
                            val freq = RepeatFrequency.fromCode(item.repeatFrequency)
                            val nextTime = when (freq) {
                                RepeatFrequency.DAILY -> item.triggerAtMillis + 24L * 60 * 60 * 1000L
                                RepeatFrequency.WEEKLY -> item.triggerAtMillis + 7L * 24 * 60 * 60 * 1000L
                                RepeatFrequency.WEEKDAYS -> item.triggerAtMillis + 24L * 60 * 60 * 1000L
                                RepeatFrequency.NONE -> 0L
                            }
                            if (nextTime > System.currentTimeMillis()) {
                                dao.update(item.copy(triggerAtMillis = nextTime))
                                ReminderAlarmScheduler(context).schedule(
                                    reminderId = item.id,
                                    title = item.title,
                                    description = item.description,
                                    triggerAtMillis = nextTime,
                                )
                            }
                        }
                    }
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER = "com.example.action.REMINDER_TRIGGER"
        const val ACTION_SNOOZE = "com.example.action.REMINDER_SNOOZE"
        const val ACTION_DONE = "com.example.action.REMINDER_DONE"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_title"
        const val EXTRA_DESC = "extra_desc"
    }
}
