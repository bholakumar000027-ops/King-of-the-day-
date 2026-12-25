package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.local.MayaDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            runCatching {
                val scheduler = ReminderAlarmScheduler(context)
                val dao = MayaDatabase.getInstance(context).reminderDao()
                val now = System.currentTimeMillis()
                dao.getPendingOnce()
                    .filter { it.triggerAtMillis > now }
                    .forEach { reminder ->
                        scheduler.schedule(
                            reminderId = reminder.id,
                            title = reminder.title,
                            description = reminder.description,
                            triggerAtMillis = reminder.triggerAtMillis,
                        )
                    }
            }
            pending.finish()
        }
    }
}
