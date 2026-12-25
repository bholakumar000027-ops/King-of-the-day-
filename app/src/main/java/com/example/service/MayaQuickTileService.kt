package com.example.service

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.MainActivity

/**
 * Android Quick Settings Tile so users can summon MAYA's Siri-style
 * voice sheet from anywhere in Android with one swipe & tap.
 */
class MayaQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        qsTile?.let { tile ->
            tile.state = if (MayaWakeWordService.isRunning.value) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            tile.label = "MAYA AI"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                tile.subtitle = if (MayaWakeWordService.isRunning.value) "Bg Voice ON" else "Tap to Ask"
            }
            tile.updateTile()
        }
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, MainActivity::class.java).apply {
            action = ACTION_OPEN_SIRI_OVERLAY
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pi = PendingIntent.getActivity(
                this,
                8801,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            startActivityAndCollapse(pi)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    companion object {
        const val ACTION_OPEN_SIRI_OVERLAY = "com.example.action.OPEN_SIRI_OVERLAY"
        const val ACTION_OPEN_QUICK_NOTE = "com.example.action.OPEN_QUICK_NOTE"
        const val ACTION_OPEN_REMINDERS = "com.example.action.OPEN_REMINDERS"
        const val ACTION_TOGGLE_FLASHLIGHT = "com.example.action.TOGGLE_FLASHLIGHT"
    }
}
