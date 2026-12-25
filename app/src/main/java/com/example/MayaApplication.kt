package com.example

import android.app.Application
import android.content.Context
import com.example.data.local.MayaDatabase
import com.example.data.preferences.MayaPreferencesRepository
import com.example.data.repository.MayaDataRepository
import com.example.domain.ai.AiRepository
import com.example.domain.ai.LocalPreviewAiRepository
import com.example.domain.device.PhoneControlEngine
import com.example.domain.voice.MayaVoiceEngine
import com.example.service.MayaNotificationHelper
import com.example.service.ReminderAlarmScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: MayaDatabase by lazy { MayaDatabase.getInstance(appContext) }
    val preferencesRepository: MayaPreferencesRepository by lazy { MayaPreferencesRepository(appContext) }
    val dataRepository: MayaDataRepository by lazy {
        MayaDataRepository(
            conversationDao = database.conversationDao(),
            messageDao = database.messageDao(),
            noteDao = database.noteDao(),
            reminderDao = database.reminderDao(),
            routineDao = database.routineDao(),
            memoryDao = database.memoryDao(),
            appPreferenceDao = database.appPreferenceDao(),
            notificationLogDao = database.notificationLogDao(),
        )
    }
    val aiRepository: AiRepository by lazy { LocalPreviewAiRepository() }
    val phoneControlEngine: PhoneControlEngine by lazy { PhoneControlEngine(appContext) }
    val voiceEngine: MayaVoiceEngine by lazy { MayaVoiceEngine(appContext) }
    val reminderScheduler: ReminderAlarmScheduler by lazy { ReminderAlarmScheduler(appContext) }
}

class MayaApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        MayaNotificationHelper.ensureChannels(this)
        container = AppContainer(this)
    }
}
