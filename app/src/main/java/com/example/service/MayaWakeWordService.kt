package com.example.service

import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional, user-controlled foreground service enabling background voice
 * readiness while the app is minimized or the user is in other apps.
 * Disabled by default. Always displays a visible notification with
 * "Ask MAYA" and "Stop" controls. Never secretly records or uploads ambient audio.
 */
class MayaWakeWordService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            _isRunning.value = false
            _statusText.value = "Stopped"
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val statusOverride = intent?.getStringExtra(EXTRA_STATUS_TEXT)
        if (!statusOverride.isNullOrBlank()) {
            _statusText.value = statusOverride
        } else {
            _statusText.value = "Ready in background"
        }

        MayaNotificationHelper.ensureChannels(this)
        val notification = buildNotification(_statusText.value)

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            _isRunning.value = true
        }.onFailure {
            _isRunning.value = false
            stopSelf()
        }

        return START_NOT_STICKY
    }

    private fun buildNotification(status: String): android.app.Notification {
        val openSiriIntent = Intent(this, MainActivity::class.java).apply {
            action = MayaQuickTileService.ACTION_OPEN_SIRI_OVERLAY
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        val openPi = PendingIntent.getActivity(
            this,
            901,
            openSiriIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, MayaWakeWordService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            902,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, MayaNotificationHelper.CHANNEL_WAKE_WORD)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.wake_word_notification_title))
            .setContentText(status)
            .setStyle(
                NotificationCompat.BigTextStyle().bigText(
                    "$status. Tap 'Ask MAYA' anytime while using other apps, or tap Stop Listening to turn off."
                )
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openPi)
            .addAction(0, "Ask MAYA", openPi)
            .addAction(0, getString(R.string.action_stop_listening), stopPi)
            .build()
    }

    override fun onDestroy() {
        _isRunning.value = false
        super.onDestroy()
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_WAKE_WORD"
        const val EXTRA_STATUS_TEXT = "extra_status_text"
        private const val NOTIFICATION_ID = 7701

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        private val _statusText = MutableStateFlow("Stopped")
        val statusText: StateFlow<String> = _statusText.asStateFlow()

        fun start(context: Context, status: String = "Ready in background") {
            val intent = Intent(context, MayaWakeWordService::class.java).apply {
                putExtra(EXTRA_STATUS_TEXT, status)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun updateStatus(context: Context, status: String) {
            if (!_isRunning.value) return
            _statusText.value = status
            val nm = context.getSystemService(NotificationManager::class.java) ?: return
            val openSiriIntent = Intent(context, MainActivity::class.java).apply {
                action = MayaQuickTileService.ACTION_OPEN_SIRI_OVERLAY
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            }
            val openPi = PendingIntent.getActivity(
                context,
                901,
                openSiriIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val stopIntent = Intent(context, MayaWakeWordService::class.java).apply {
                action = ACTION_STOP
            }
            val stopPi = PendingIntent.getService(
                context,
                902,
                stopIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            val notif = NotificationCompat.Builder(context, MayaNotificationHelper.CHANNEL_WAKE_WORD)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle(context.getString(R.string.wake_word_notification_title))
                .setContentText(status)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setContentIntent(openPi)
                .addAction(0, "Ask MAYA", openPi)
                .addAction(0, context.getString(R.string.action_stop_listening), stopPi)
                .build()
            nm.notify(NOTIFICATION_ID, notif)
        }

        fun stop(context: Context) {
            runCatching {
                context.startService(
                    Intent(context, MayaWakeWordService::class.java).apply { action = ACTION_STOP }
                )
            }
            _isRunning.value = false
            _statusText.value = "Stopped"
        }
    }
}
