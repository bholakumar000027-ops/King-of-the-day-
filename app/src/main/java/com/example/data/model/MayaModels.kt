package com.example.data.model

import android.graphics.drawable.Drawable

enum class MayaLanguage(
    val code: String,
    val label: String,
    val nativeLabel: String,
    val speechLocaleTag: String,
) {
    HINDI("hi", "Hindi", "हिन्दी", "hi-IN"),
    ENGLISH("en", "English", "English", "en-IN"),
    HINGLISH("hinglish", "Hinglish", "Hinglish (Mix)", "en-IN");

    companion object {
        fun fromCode(code: String): MayaLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: HINGLISH
    }
}

enum class MayaOrbState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
    OFFLINE,
}

enum class MayaIntent(val displayName: String) {
    GENERAL_CHAT("Conversation"),
    PHONE_CONTROL("Phone Control"),
    APP_LAUNCH("App Launch"),
    REMINDER("Reminder"),
    NOTE("Note"),
    WEB_SEARCH("Web Search"),
    DEVICE_INFO("Device Info"),
    SENSITIVE_ACTION("Sensitive Action"),
}

enum class RepeatFrequency(val code: String, val label: String) {
    NONE("NONE", "Once"),
    DAILY("DAILY", "Daily"),
    WEEKLY("WEEKLY", "Weekly"),
    WEEKDAYS("WEEKDAYS", "Weekdays");

    companion object {
        fun fromCode(code: String): RepeatFrequency =
            entries.firstOrNull { it.code == code } ?: NONE
    }
}

data class DeviceSnapshot(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val mediaVolume: Int = 0,
    val maxMediaVolume: Int = 15,
    val brightnessPercent: Int = 50,
    val isFlashlightOn: Boolean = false,
    val isConnected: Boolean = false,
    val networkType: String = "Offline",
    val deviceModel: String = "",
    val androidVersion: String = "",
    val formattedDate: String = "",
    val formattedTime: String = "",
    val hasFlashUnit: Boolean = false,
    val canWriteSettings: Boolean = false,
)

data class InstalledAppInfo(
    val label: String,
    val packageName: String,
    val icon: Drawable? = null,
    val isFavorite: Boolean = false,
    val lastOpenedAt: Long = 0L,
)

data class ActionResult(
    val success: Boolean,
    val message: String,
    val requiresConfirmation: Boolean = false,
    val confirmationPrompt: String? = null,
    val intent: MayaIntent = MayaIntent.PHONE_CONTROL,
)

data class ExploreCategoryItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val prompt: String,
    val category: String,
    val tag: String,
)

data class VoiceOption(
    val name: String,
    val displayName: String,
    val localeTag: String,
    val isFemaleHint: Boolean,
    val isOffline: Boolean,
)

data class NotificationPreview(
    val id: Long,
    val appName: String,
    val title: String,
    val text: String,
    val timestamp: Long,
)
