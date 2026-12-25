package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.mayaDataStore: DataStore<Preferences> by preferencesDataStore(name = "maya_prefs")

data class MayaUserPreferences(
    val onboardingCompleted: Boolean = false,
    val isGuestMode: Boolean = false,
    val isSignedIn: Boolean = false,
    val displayName: String = "Friend",
    val userEmail: String = "",
    val languageCode: String = "hinglish",
    val autoDetectLanguage: Boolean = true,
    val voiceSpeed: Float = 0.94f,
    val voicePitch: Float = 1.07f,
    val voicePresetCode: String = "SOFT_WARM",
    val naturalPausesEnabled: Boolean = true,
    val selectedVoiceName: String = "",
    val autoSpeakReplies: Boolean = true,
    val continuousConversation: Boolean = false,
    val wakeWordEnabled: Boolean = false,
    val wakeWordBatterySaver: Boolean = true,
    val themeMode: String = "DARK",
    val reducedMotion: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val memoryEnabled: Boolean = true,
    val notificationReadingEnabled: Boolean = false,
    val notificationSummaryEnabled: Boolean = false,
    val customNotificationSound: Boolean = true,
)

class MayaPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val IS_GUEST_MODE = booleanPreferencesKey("is_guest_mode")
        val IS_SIGNED_IN = booleanPreferencesKey("is_signed_in")
        val DISPLAY_NAME = stringPreferencesKey("display_name")
        val USER_EMAIL = stringPreferencesKey("user_email")
        val LANGUAGE_CODE = stringPreferencesKey("language_code")
        val AUTO_DETECT_LANGUAGE = booleanPreferencesKey("auto_detect_language")
        val VOICE_SPEED = floatPreferencesKey("voice_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val VOICE_PRESET_CODE = stringPreferencesKey("voice_preset_code")
        val NATURAL_PAUSES_ENABLED = booleanPreferencesKey("natural_pauses_enabled")
        val SELECTED_VOICE_NAME = stringPreferencesKey("selected_voice_name")
        val AUTO_SPEAK_REPLIES = booleanPreferencesKey("auto_speak_replies")
        val CONTINUOUS_CONVERSATION = booleanPreferencesKey("continuous_conversation")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_WORD_BATTERY_SAVER = booleanPreferencesKey("wake_word_battery_saver")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val NOTIFICATION_READING_ENABLED = booleanPreferencesKey("notification_reading_enabled")
        val NOTIFICATION_SUMMARY_ENABLED = booleanPreferencesKey("notification_summary_enabled")
        val CUSTOM_NOTIFICATION_SOUND = booleanPreferencesKey("custom_notification_sound")
    }

    val preferencesFlow: Flow<MayaUserPreferences> = context.mayaDataStore.data.map { prefs ->
        MayaUserPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            isGuestMode = prefs[Keys.IS_GUEST_MODE] ?: false,
            isSignedIn = prefs[Keys.IS_SIGNED_IN] ?: false,
            displayName = prefs[Keys.DISPLAY_NAME] ?: "Friend",
            userEmail = prefs[Keys.USER_EMAIL] ?: "",
            languageCode = prefs[Keys.LANGUAGE_CODE] ?: "hinglish",
            autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANGUAGE] ?: true,
            voiceSpeed = prefs[Keys.VOICE_SPEED] ?: 0.94f,
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.07f,
            voicePresetCode = prefs[Keys.VOICE_PRESET_CODE] ?: "SOFT_WARM",
            naturalPausesEnabled = prefs[Keys.NATURAL_PAUSES_ENABLED] ?: true,
            selectedVoiceName = prefs[Keys.SELECTED_VOICE_NAME] ?: "",
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK_REPLIES] ?: true,
            continuousConversation = prefs[Keys.CONTINUOUS_CONVERSATION] ?: false,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: false,
            wakeWordBatterySaver = prefs[Keys.WAKE_WORD_BATTERY_SAVER] ?: true,
            themeMode = prefs[Keys.THEME_MODE] ?: "DARK",
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            notificationReadingEnabled = prefs[Keys.NOTIFICATION_READING_ENABLED] ?: false,
            notificationSummaryEnabled = prefs[Keys.NOTIFICATION_SUMMARY_ENABLED] ?: false,
            customNotificationSound = prefs[Keys.CUSTOM_NOTIFICATION_SOUND] ?: true,
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.mayaDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun continueAsGuest(displayName: String = "Guest") {
        context.mayaDataStore.edit {
            it[Keys.IS_GUEST_MODE] = true
            it[Keys.IS_SIGNED_IN] = false
            it[Keys.DISPLAY_NAME] = displayName.trim().ifEmpty { "Guest" }
        }
    }

    suspend fun updateProfile(displayName: String, email: String) {
        context.mayaDataStore.edit {
            it[Keys.DISPLAY_NAME] = displayName.trim().ifEmpty { "Friend" }
            it[Keys.USER_EMAIL] = email.trim()
        }
    }

    suspend fun signOut() {
        context.mayaDataStore.edit {
            it[Keys.IS_GUEST_MODE] = false
            it[Keys.IS_SIGNED_IN] = false
            it[Keys.USER_EMAIL] = ""
        }
    }

    suspend fun setLanguage(code: String, autoDetect: Boolean) {
        context.mayaDataStore.edit {
            it[Keys.LANGUAGE_CODE] = code
            it[Keys.AUTO_DETECT_LANGUAGE] = autoDetect
        }
    }

    suspend fun updateVoiceSettings(
        speed: Float,
        pitch: Float,
        voiceName: String,
        autoSpeak: Boolean,
        continuous: Boolean,
        presetCode: String = "SOFT_WARM",
        naturalPauses: Boolean = true,
    ) {
        context.mayaDataStore.edit {
            it[Keys.VOICE_SPEED] = speed.coerceIn(0.6f, 1.5f)
            it[Keys.VOICE_PITCH] = pitch.coerceIn(0.7f, 1.4f)
            it[Keys.VOICE_PRESET_CODE] = presetCode
            it[Keys.NATURAL_PAUSES_ENABLED] = naturalPauses
            it[Keys.SELECTED_VOICE_NAME] = voiceName
            it[Keys.AUTO_SPEAK_REPLIES] = autoSpeak
            it[Keys.CONTINUOUS_CONVERSATION] = continuous
        }
    }

    suspend fun setWakeWordEnabled(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.WAKE_WORD_ENABLED] = enabled }
    }

    suspend fun setWakeWordBatterySaver(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.WAKE_WORD_BATTERY_SAVER] = enabled }
    }

    suspend fun setThemeMode(mode: String) {
        context.mayaDataStore.edit { it[Keys.THEME_MODE] = mode }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setMemoryEnabled(enabled: Boolean) {
        context.mayaDataStore.edit { it[Keys.MEMORY_ENABLED] = enabled }
    }

    suspend fun updateNotificationSettings(
        readingEnabled: Boolean,
        summaryEnabled: Boolean,
        customSound: Boolean,
    ) {
        context.mayaDataStore.edit {
            it[Keys.NOTIFICATION_READING_ENABLED] = readingEnabled
            it[Keys.NOTIFICATION_SUMMARY_ENABLED] = summaryEnabled
            it[Keys.CUSTOM_NOTIFICATION_SOUND] = customSound
        }
    }

    suspend fun resetAllPreferences() {
        context.mayaDataStore.edit { it.clear() }
    }
}
