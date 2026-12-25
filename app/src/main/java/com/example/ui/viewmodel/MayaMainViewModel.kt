package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.MayaApplication
import com.example.data.local.ConversationEntity
import com.example.data.local.MemoryEntity
import com.example.data.local.MessageEntity
import com.example.data.local.NoteEntity
import com.example.data.local.NotificationLogEntity
import com.example.data.local.ReminderEntity
import com.example.data.local.RoutineEntity
import com.example.data.model.DeviceSnapshot
import com.example.data.model.ExploreCategoryItem
import com.example.data.model.InstalledAppInfo
import com.example.data.model.MayaIntent
import com.example.data.model.MayaLanguage
import com.example.data.model.MayaOrbState
import com.example.data.model.VoicePreset
import com.example.data.preferences.MayaUserPreferences
import com.example.domain.ai.AiRequestContext
import com.example.domain.ai.MayaIntentClassifier
import com.example.domain.siri.MayaSiriSkillsEngine
import com.example.domain.siri.SiriCardType
import com.example.domain.siri.SiriSkillResult
import com.example.service.MayaWakeWordService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PendingConfirmation(
    val title: String,
    val message: String,
    val onConfirm: () -> Unit,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MayaMainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as MayaApplication).container
    private val prefsRepo = container.preferencesRepository
    private val dataRepo = container.dataRepository
    private val aiRepo = container.aiRepository
    val phoneControl = container.phoneControlEngine
    val voiceEngine = container.voiceEngine
    val reminderScheduler = container.reminderScheduler

    val preferences: StateFlow<MayaUserPreferences> = prefsRepo.preferencesFlow.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000),
        MayaUserPreferences(),
    )

    val voiceState = voiceEngine.state
    val isWakeWordRunning = MayaWakeWordService.isRunning

    val conversations: StateFlow<List<ConversationEntity>> = dataRepo.conversations.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val favoriteMessages: StateFlow<List<MessageEntity>> = dataRepo.favoriteMessages.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val notes: StateFlow<List<NoteEntity>> = dataRepo.notes.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val reminders: StateFlow<List<ReminderEntity>> = dataRepo.reminders.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val routines: StateFlow<List<RoutineEntity>> = dataRepo.routines.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val memories: StateFlow<List<MemoryEntity>> = dataRepo.memories.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )
    val recentNotifications: StateFlow<List<NotificationLogEntity>> = dataRepo.recentNotifications.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _activeConversationId = MutableStateFlow(0L)
    val activeConversationId: StateFlow<Long> = _activeConversationId.asStateFlow()

    val activeMessages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id -> dataRepo.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deviceSnapshot = MutableStateFlow(phoneControl.getDeviceSnapshot())
    val deviceSnapshot: StateFlow<DeviceSnapshot> = _deviceSnapshot.asStateFlow()

    private val _rawInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())
    val installedApps: StateFlow<List<InstalledAppInfo>> = combine(
        _rawInstalledApps,
        dataRepo.appPreferences,
    ) { apps, prefs ->
        val prefMap = prefs.associateBy { it.packageName }
        apps.map { app ->
            val p = prefMap[app.packageName]
            app.copy(isFavorite = p?.isFavorite ?: false, lastOpenedAt = p?.lastOpenedAt ?: 0L)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _pendingConfirmation = MutableStateFlow<PendingConfirmation?>(null)
    val pendingConfirmation: StateFlow<PendingConfirmation?> = _pendingConfirmation.asStateFlow()

    private val _lastAssistantReply = MutableStateFlow("Hey, I'm MAYA. Kaise madad kar sakti hoon?")
    val lastAssistantReply: StateFlow<String> = _lastAssistantReply.asStateFlow()

    private val _pendingReminderDraftTitle = MutableStateFlow<String?>(null)
    val pendingReminderDraftTitle: StateFlow<String?> = _pendingReminderDraftTitle.asStateFlow()

    private val _lastSiriCard = MutableStateFlow<SiriSkillResult?>(null)
    val lastSiriCard: StateFlow<SiriSkillResult?> = _lastSiriCard.asStateFlow()

    private val _exportedJson = MutableStateFlow<String?>(null)
    val exportedJson: StateFlow<String?> = _exportedJson.asStateFlow()

    private var generationJob: Job? = null

    val currentOrbState: StateFlow<MayaOrbState> = combine(
        voiceState,
        _isGenerating,
        _deviceSnapshot,
    ) { vs, generating, snapshot ->
        when {
            vs.isListening -> MayaOrbState.LISTENING
            generating -> MayaOrbState.THINKING
            vs.isSpeaking -> MayaOrbState.SPEAKING
            !snapshot.isConnected -> MayaOrbState.OFFLINE
            else -> MayaOrbState.IDLE
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MayaOrbState.IDLE)

    val exploreItems: List<ExploreCategoryItem> = listOf(
        ExploreCategoryItem("e1", "Morning Briefing", "Time, date, battery & pending reminders", "Good morning MAYA", "Daily", "Routine"),
        ExploreCategoryItem("e2", "Hindi Companion", "Natural conversational chat in Hindi", "आज का दिन अच्छा बनाने के 3 टिप्स बताओ", "Language", "Hindi"),
        ExploreCategoryItem("e3", "Hinglish Study Help", "Simple explanations for students", "Photosynthesis ko simple Hinglish me samjhao", "Education", "Hinglish"),
        ExploreCategoryItem("e4", "Kotlin Coding Helper", "Clean architecture & Compose tips", "Write a Kotlin function example", "Coding", "Code"),
        ExploreCategoryItem("e5", "Quick Translation", "Translate Hindi to English smoothly", "Translate: मैं आज बहुत खुश हूँ", "Translation", "Bilingual"),
        ExploreCategoryItem("e6", "Set Study Reminder", "Schedule an alert with AlarmManager", "MAYA, remind me to study", "Productivity", "Action"),
        ExploreCategoryItem("e7", "Quick Voice Note", "Capture thoughts hands-free offline", "Note bana do: buy notebooks tomorrow", "Productivity", "Offline"),
        ExploreCategoryItem("e8", "Phone Health Check", "Battery, charging & network status", "Tell me my battery and network status", "Device", "Live"),
    )

    init {
        viewModelScope.launch {
            dataRepo.ensureDefaultRoutines()
            preferences.collect { prefs ->
                voiceEngine.updateConfiguration(
                    language = MayaLanguage.fromCode(prefs.languageCode),
                    speed = prefs.voiceSpeed,
                    pitch = prefs.voicePitch,
                    voiceName = prefs.selectedVoiceName,
                    preset = VoicePreset.fromCode(prefs.voicePresetCode),
                    naturalPauses = prefs.naturalPausesEnabled,
                )
            }
        }
        viewModelScope.launch {
            voiceState.collect { vs ->
                val appCtx = getApplication<Application>()
                when {
                    vs.isListening -> MayaWakeWordService.updateStatus(appCtx, "Listening to your command…")
                    vs.isSpeaking -> MayaWakeWordService.updateStatus(appCtx, "Speaking in background…")
                    else -> MayaWakeWordService.updateStatus(appCtx, "Ready in background")
                }
            }
        }
        refreshDeviceSnapshot()
        loadInstalledApps()
    }

    fun refreshDeviceSnapshot() {
        _deviceSnapshot.value = phoneControl.getDeviceSnapshot()
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = phoneControl.getInstalledApps()
            _rawInstalledApps.value = apps
        }
    }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun dismissConfirmation() {
        _pendingConfirmation.value = null
    }

    fun clearReminderDraft() {
        _pendingReminderDraftTitle.value = null
    }

    fun clearExportedJson() {
        _exportedJson.value = null
    }

    // Onboarding & Profile
    fun completeOnboarding() = viewModelScope.launch {
        prefsRepo.setOnboardingCompleted(true)
    }

    fun enterGuestMode(name: String) = viewModelScope.launch {
        prefsRepo.continueAsGuest(name)
    }

    fun updateProfile(name: String, email: String) = viewModelScope.launch {
        prefsRepo.updateProfile(name, email)
        _statusBanner.value = "Profile saved locally."
    }

    fun signOut() = viewModelScope.launch {
        prefsRepo.signOut()
    }

    fun setLanguage(code: String, autoDetect: Boolean) = viewModelScope.launch {
        prefsRepo.setLanguage(code, autoDetect)
        _statusBanner.value = "Language set to ${MayaLanguage.fromCode(code).label}."
    }

    fun updateVoiceSettings(
        speed: Float,
        pitch: Float,
        voiceName: String,
        autoSpeak: Boolean,
        continuous: Boolean,
        presetCode: String = preferences.value.voicePresetCode,
        naturalPauses: Boolean = preferences.value.naturalPausesEnabled,
    ) = viewModelScope.launch {
        prefsRepo.updateVoiceSettings(speed, pitch, voiceName, autoSpeak, continuous, presetCode, naturalPauses)
    }

    fun previewVoice(languageOverride: MayaLanguage? = null) {
        val lang = languageOverride ?: MayaLanguage.fromCode(preferences.value.languageCode)
        val sample = when (lang) {
            MayaLanguage.HINDI -> "नमस्ते! मैं माया हूँ। आपकी सॉफ्ट और नेचुरल पर्सनल असिस्टेंट। आज मैं आपकी क्या मदद कर सकती हूँ?"
            MayaLanguage.ENGLISH -> "Hello! I'm MAYA, your warm and natural personal assistant. How can I make your day easier today?"
            MayaLanguage.HINGLISH -> "Hey! Main MAYA hoon, aapki sweet aur natural personal assistant. Batao aaj kya help chahiye?"
        }
        voiceEngine.speak(sample, lang)
    }

    fun openDownloadVoicePacks() {
        voiceEngine.openInstallTtsVoicePack()
    }

    fun refreshVoiceList() {
        voiceEngine.refreshVoices()
        _statusBanner.value = "Refreshed installed device voices."
    }

    fun setThemeMode(mode: String) = viewModelScope.launch {
        prefsRepo.setThemeMode(mode)
    }

    fun setReducedMotion(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setReducedMotion(enabled)
    }

    fun setHapticsEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setHapticsEnabled(enabled)
    }

    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setMemoryEnabled(enabled)
    }

    fun updateNotificationSettings(reading: Boolean, summary: Boolean, customSound: Boolean) = viewModelScope.launch {
        prefsRepo.updateNotificationSettings(reading, summary, customSound)
    }

    fun setWakeWordEnabled(enabled: Boolean, batterySaver: Boolean = preferences.value.wakeWordBatterySaver) {
        viewModelScope.launch {
            prefsRepo.setWakeWordEnabled(enabled)
            prefsRepo.setWakeWordBatterySaver(batterySaver)
            val appCtx = getApplication<Application>()
            if (enabled) {
                MayaWakeWordService.start(appCtx)
                _statusBanner.value = "Wake-word foreground service started. Notification stays visible."
            } else {
                MayaWakeWordService.stop(appCtx)
                _statusBanner.value = "Wake-word listening stopped."
            }
        }
    }

    fun setWakeWordBatterySaver(enabled: Boolean) = viewModelScope.launch {
        prefsRepo.setWakeWordBatterySaver(enabled)
    }

    // Conversations & AI Prompt Handling
    fun startNewConversation() {
        stopGeneration()
        _activeConversationId.value = 0L
    }

    fun openConversation(id: Long) {
        stopGeneration()
        _activeConversationId.value = id
    }

    fun renameConversation(id: Long, title: String) = viewModelScope.launch {
        dataRepo.renameConversation(id, title)
    }

    fun togglePinConversation(conversation: ConversationEntity) = viewModelScope.launch {
        dataRepo.togglePinConversation(conversation)
    }

    fun deleteConversation(id: Long) = viewModelScope.launch {
        if (_activeConversationId.value == id) _activeConversationId.value = 0L
        dataRepo.deleteConversation(id)
    }

    fun toggleFavoriteMessage(message: MessageEntity) = viewModelScope.launch {
        dataRepo.toggleMessageFavorite(message)
    }

    fun stopGeneration() {
        generationJob?.cancel()
        generationJob = null
        _isGenerating.value = false
    }

    fun sendUserPrompt(
        rawText: String,
        imageUri: String? = null,
        speakReply: Boolean = preferences.value.autoSpeakReplies,
    ) {
        val text = rawText.trim()
        if (text.isEmpty() && imageUri == null) return

        refreshDeviceSnapshot()
        val lang = MayaLanguage.fromCode(preferences.value.languageCode)
        val classified = MayaIntentClassifier.classify(text)

        viewModelScope.launch {
            val convId = if (_activeConversationId.value == 0L) {
                val created = dataRepo.createConversation(
                    title = text.ifEmpty { "Image question" }.take(38),
                    languageCode = lang.code,
                )
                _activeConversationId.value = created
                created
            } else {
                _activeConversationId.value
            }

            dataRepo.addMessage(
                MessageEntity(
                    conversationId = convId,
                    isUser = true,
                    text = text.ifEmpty { "Analyze attached image" },
                    intentName = classified.intent.name,
                    imageUri = imageUri,
                )
            )

            // Execute genuine local side effects where safe & unambiguous
            val localActionFeedback = tryExecuteLocalCommand(text, classified.intent, classified.extractedTarget, classified.missingTimeForReminder)

            if (localActionFeedback != null) {
                dataRepo.addMessage(
                    MessageEntity(
                        conversationId = convId,
                        isUser = false,
                        text = localActionFeedback,
                        intentName = classified.intent.name,
                        isSamplePreview = false,
                    )
                )
                _lastAssistantReply.value = localActionFeedback
                if (speakReply) {
                    voiceEngine.speak(localActionFeedback, lang) {
                        if (preferences.value.continuousConversation) {
                            startVoiceInput()
                        }
                    }
                }
                return@launch
            }

            // Stream through single AiRepository boundary (LocalPreviewAiRepository because Firebase was declined)
            stopGeneration()
            _isGenerating.value = true
            val placeholderId = dataRepo.addMessage(
                MessageEntity(
                    conversationId = convId,
                    isUser = false,
                    text = "Thinking…",
                    intentName = classified.intent.name,
                    isSamplePreview = true,
                )
            )

            val memSummary = if (preferences.value.memoryEnabled) {
                memories.value.take(5).joinToString("; ") { "${it.memoryKey}: ${it.memoryValue}" }
            } else ""

            val reqContext = AiRequestContext(
                prompt = text,
                language = lang,
                displayName = preferences.value.displayName,
                memoriesSummary = memSummary,
                hasImageAttachment = imageUri != null,
                isOnline = _deviceSnapshot.value.isConnected,
                deviceSnapshot = _deviceSnapshot.value,
                pendingRemindersCount = reminders.value.count { !it.isCompleted },
                conversationHistoryCount = activeMessages.value.size,
            )

            generationJob = viewModelScope.launch {
                var finalReply = ""
                try {
                    aiRepo.streamReply(reqContext).collect { chunk ->
                        finalReply = chunk.text
                        dataRepo.updateMessageText(placeholderId, chunk.text, chunk.isSamplePreview)
                    }
                    _lastAssistantReply.value = finalReply
                    if (speakReply && finalReply.isNotBlank()) {
                        voiceEngine.speak(finalReply, lang) {
                            if (preferences.value.continuousConversation) {
                                startVoiceInput()
                            }
                        }
                    }
                } finally {
                    _isGenerating.value = false
                }
            }
        }
    }

    fun regenerateLastReply() {
        val lastUser = activeMessages.value.lastOrNull { it.isUser } ?: return
        sendUserPrompt(lastUser.text, lastUser.imageUri)
    }

    private suspend fun tryExecuteLocalCommand(
        rawText: String,
        intent: MayaIntent,
        extractedTarget: String,
        missingTime: Boolean,
    ): String? {
        // Check Siri smart skills first (calculator, conversions, timers, alarms, calendar, media, storage, fun, navigation)
        val siriSkill = MayaSiriSkillsEngine.evaluate(rawText)
        if (siriSkill != null) {
            val resolvedCard = when (siriSkill.type) {
                SiriCardType.TIMER -> {
                    val res = phoneControl.setSystemTimer(siriSkill.timerSeconds ?: 60, "MAYA Timer")
                    siriSkill.copy(subtitle = res.message)
                }
                SiriCardType.ALARM -> {
                    val res = phoneControl.setSystemAlarm(siriSkill.alarmHour ?: 7, siriSkill.alarmMinute ?: 0, "MAYA Alarm")
                    siriSkill.copy(subtitle = res.message)
                }
                SiriCardType.CALENDAR -> {
                    val res = phoneControl.addCalendarEvent(siriSkill.calendarTitle ?: "MAYA Event")
                    siriSkill.copy(subtitle = res.message)
                }
                SiriCardType.MEDIA -> {
                    val res = phoneControl.dispatchMediaAction(siriSkill.mediaAction ?: "PLAY_PAUSE")
                    siriSkill.copy(subtitle = res.message)
                }
                SiriCardType.NAVIGATION -> {
                    val res = if (!siriSkill.nearbyQuery.isNullOrBlank()) {
                        phoneControl.openNearbySearch(siriSkill.nearbyQuery)
                    } else {
                        phoneControl.openNavigation(siriSkill.navigationQuery ?: "Home")
                    }
                    siriSkill.copy(subtitle = res.message)
                }
                SiriCardType.COMMUNICATION -> {
                    if (siriSkill.emailMode) {
                        val res = phoneControl.openEmailComposer()
                        siriSkill.copy(subtitle = res.message)
                    } else siriSkill
                }
                SiriCardType.STORAGE -> {
                    val summary = phoneControl.readStorageSummary()
                    siriSkill.copy(
                        value = summary,
                        subtitle = "Internal phone storage",
                        spokenReply = "You have $summary.",
                    )
                }
                else -> siriSkill
            }
            _lastSiriCard.value = resolvedCard
            return resolvedCard.spokenReply
        }

        val lower = rawText.lowercase()
        return when (intent) {
            MayaIntent.SENSITIVE_ACTION -> {
                val number = Regex("""\+?\d[\d\s\-]{5,}""").find(rawText)?.value?.replace(" ", "").orEmpty()
                if (lower.contains("sms") || lower.contains("message")) {
                    _pendingConfirmation.value = PendingConfirmation(
                        title = "Confirm SMS Draft",
                        message = "MAYA will open your SMS app so you can review and send manually. Proceed?",
                        onConfirm = {
                            val res = phoneControl.prepareSms(number, "")
                            _statusBanner.value = res.message
                        },
                    )
                    "Please confirm before I open your SMS draft. I never send messages silently."
                } else if (lower.contains("call") || lower.contains("dial") || lower.contains("phone lagao")) {
                    _pendingConfirmation.value = PendingConfirmation(
                        title = "Confirm Dialer",
                        message = "MAYA will open the Phone dialer${if (number.isNotBlank()) " for $number" else ""}. You decide whether to call.",
                        onConfirm = {
                            val res = phoneControl.openDialer(number)
                            _statusBanner.value = res.message
                        },
                    )
                    "Please confirm before I open the dialer. I never place calls without you."
                } else {
                    "For your safety, destructive or sensitive actions require explicit confirmation inside Privacy Dashboard."
                }
            }

            MayaIntent.NOTE -> {
                val id = dataRepo.addNote(
                    title = extractedTarget.take(36),
                    content = extractedTarget,
                    isVoiceNote = true,
                )
                "Saved offline note #$id: \"$extractedTarget\". You can view or edit it in Notes."
            }

            MayaIntent.REMINDER -> {
                if (missingTime) {
                    _pendingReminderDraftTitle.value = extractedTarget
                    null // Let conversational reply ask for missing time
                } else {
                    val trigger = System.currentTimeMillis() + 60 * 60 * 1000L
                    val remId = dataRepo.addReminder(
                        ReminderEntity(
                            title = extractedTarget,
                            description = "Created from MAYA command",
                            triggerAtMillis = trigger,
                        )
                    )
                    val ok = reminderScheduler.schedule(remId, extractedTarget, "MAYA reminder", trigger)
                    if (ok) "Reminder saved for \"$extractedTarget\" (default +1 hour; edit time anytime in Reminders)."
                    else "Reminder saved locally, though AlarmManager scheduling isn't available yet."
                }
            }

            MayaIntent.PHONE_CONTROL -> {
                val result = when {
                    lower.contains("flashlight on") || lower.contains("torch on") -> phoneControl.toggleFlashlight(true)
                    lower.contains("flashlight off") || lower.contains("torch off") -> phoneControl.toggleFlashlight(false)
                    lower.contains("flashlight") || lower.contains("torch") -> phoneControl.toggleFlashlight()
                    lower.contains("volume up") || lower.contains("awaaz badhao") -> phoneControl.adjustVolume(true)
                    lower.contains("volume down") || lower.contains("awaaz kam") -> phoneControl.adjustVolume(false)
                    lower.contains("wifi") || lower.contains("wi-fi") -> phoneControl.openSystemSettings("WIFI")
                    lower.contains("bluetooth") -> phoneControl.openSystemSettings("BLUETOOTH")
                    lower.contains("mobile network") -> phoneControl.openSystemSettings("MOBILE_NETWORK")
                    lower.contains("location") -> phoneControl.openSystemSettings("LOCATION")
                    lower.contains("display") -> phoneControl.openSystemSettings("DISPLAY")
                    lower.contains("sound") -> phoneControl.openSystemSettings("SOUND")
                    lower.contains("battery") -> phoneControl.openSystemSettings("BATTERY")
                    lower.contains("accessibility") -> phoneControl.openSystemSettings("ACCESSIBILITY")
                    lower.contains("hotspot") -> phoneControl.openSystemSettings("HOTSPOT")
                    lower.contains("airplane") || lower.contains("flight") -> phoneControl.openSystemSettings("AIRPLANE")
                    lower.contains("dnd") || lower.contains("do not disturb") -> phoneControl.openSystemSettings("DND")
                    else -> phoneControl.openSystemSettings("GENERAL")
                }
                refreshDeviceSnapshot()
                result.message
            }

            MayaIntent.APP_LAUNCH -> {
                if (lower.contains("favorite")) {
                    val favs = installedApps.value.filter { it.isFavorite }.map { it.label }
                    if (favs.isEmpty()) "You haven't starred any favorite apps yet. Open App Launcher to star your favorites!"
                    else "Your favorite apps: ${favs.joinToString(", ")}. Open App Launcher to tap any of them."
                } else {
                    val res = phoneControl.launchKnownApp(extractedTarget)
                    res.message
                }
            }

            MayaIntent.WEB_SEARCH -> {
                val res = phoneControl.searchWeb(extractedTarget)
                res.message
            }

            else -> null
        }
    }

    fun startVoiceInput() {
        val lang = MayaLanguage.fromCode(preferences.value.languageCode)
        voiceEngine.startListening(lang) { transcript ->
            sendUserPrompt(transcript, speakReply = true)
        }
    }

    // Device controls directly from UI
    fun toggleFlashlight() {
        val res = phoneControl.toggleFlashlight()
        refreshDeviceSnapshot()
        _statusBanner.value = res.message
    }

    fun setVolumePercent(percent: Int) {
        phoneControl.setMediaVolumePercent(percent)
        refreshDeviceSnapshot()
    }

    fun adjustVolume(up: Boolean) {
        val res = phoneControl.adjustVolume(up)
        refreshDeviceSnapshot()
        _statusBanner.value = res.message
    }

    fun setBrightnessPercent(percent: Int) {
        val res = phoneControl.setBrightnessPercent(percent)
        refreshDeviceSnapshot()
        _statusBanner.value = res.message
    }

    fun openSystemSetting(key: String) {
        val res = phoneControl.openSystemSettings(key)
        _statusBanner.value = res.message
    }

    fun launchApp(app: InstalledAppInfo) {
        val res = phoneControl.launchAppByPackage(app.packageName, app.label)
        viewModelScope.launch { dataRepo.markAppOpened(app.packageName) }
        _statusBanner.value = res.message
    }

    fun toggleFavoriteApp(packageName: String) = viewModelScope.launch {
        dataRepo.toggleFavoriteApp(packageName)
    }

    // Notes CRUD
    fun addNote(title: String, content: String, isVoiceNote: Boolean = false) = viewModelScope.launch {
        dataRepo.addNote(title, content, isVoiceNote)
        _statusBanner.value = "Note saved offline."
    }

    fun updateNote(note: NoteEntity) = viewModelScope.launch {
        dataRepo.updateNote(note)
        _statusBanner.value = "Note updated."
    }

    fun togglePinNote(note: NoteEntity) = viewModelScope.launch {
        dataRepo.togglePinNote(note)
    }

    fun deleteNote(id: Long) = viewModelScope.launch {
        dataRepo.deleteNote(id)
    }

    // Reminders CRUD
    fun saveReminder(
        existingId: Long? = null,
        title: String,
        description: String,
        triggerAtMillis: Long,
        repeatFrequency: String,
    ) = viewModelScope.launch {
        val entity = ReminderEntity(
            id = existingId ?: 0L,
            title = title.trim(),
            description = description.trim(),
            triggerAtMillis = triggerAtMillis,
            repeatFrequency = repeatFrequency,
        )
        val id = if (existingId == null) dataRepo.addReminder(entity) else {
            dataRepo.updateReminder(entity)
            existingId
        }
        val scheduled = reminderScheduler.schedule(id, entity.title, entity.description, triggerAtMillis)
        _statusBanner.value = if (scheduled) {
            "Reminder scheduled with AlarmManager."
        } else {
            "Reminder saved locally."
        }
    }

    fun toggleReminderCompleted(reminder: ReminderEntity) = viewModelScope.launch {
        val next = !reminder.isCompleted
        dataRepo.updateReminder(reminder.copy(isCompleted = next))
        if (next) reminderScheduler.cancel(reminder.id)
        else if (reminder.triggerAtMillis > System.currentTimeMillis()) {
            reminderScheduler.schedule(reminder.id, reminder.title, reminder.description, reminder.triggerAtMillis)
        }
    }

    fun snoozeReminder(reminder: ReminderEntity, minutes: Int = 10) = viewModelScope.launch {
        val nextTime = System.currentTimeMillis() + minutes * 60 * 1000L
        dataRepo.updateReminder(reminder.copy(triggerAtMillis = nextTime, isCompleted = false))
        reminderScheduler.schedule(reminder.id, reminder.title, reminder.description, nextTime)
        _statusBanner.value = "Snoozed for $minutes minutes."
    }

    fun deleteReminder(id: Long) = viewModelScope.launch {
        reminderScheduler.cancel(id)
        dataRepo.deleteReminder(id)
    }

    // Routines CRUD & Run
    fun addOrUpdateRoutine(routine: RoutineEntity) = viewModelScope.launch {
        if (routine.id == 0L) dataRepo.addRoutine(routine) else dataRepo.updateRoutine(routine)
        _statusBanner.value = "Routine saved."
    }

    fun toggleRoutineEnabled(routine: RoutineEntity) = viewModelScope.launch {
        dataRepo.updateRoutine(routine.copy(isEnabled = !routine.isEnabled))
    }

    fun deleteRoutine(id: Long) = viewModelScope.launch {
        dataRepo.deleteRoutine(id)
    }

    fun runRoutine(routine: RoutineEntity, onNavigateApps: () -> Unit) {
        viewModelScope.launch {
            dataRepo.updateRoutine(routine.copy(lastRunAt = System.currentTimeMillis()))
            refreshDeviceSnapshot()
            val snap = _deviceSnapshot.value
            val phrase = routine.triggerPhrase.lowercase()
            when {
                phrase.contains("morning") -> {
                    val count = reminders.value.count { !it.isCompleted }
                    val msg = "Good morning ${preferences.value.displayName}! Time is ${snap.formattedTime}, ${snap.formattedDate}. Battery ${snap.batteryPercent}%${if (snap.isCharging) " charging" else ""}. You have $count upcoming reminders."
                    _lastAssistantReply.value = msg
                    _statusBanner.value = msg
                    voiceEngine.speak(msg)
                }
                phrase.contains("favorite") -> {
                    onNavigateApps()
                }
                phrase.contains("study") -> {
                    dataRepo.addNote("Study Session", "Focus checklist created by MAYA routine.", false)
                    _statusBanner.value = "Study note created. Tap DND in Phone Control to silence alerts."
                    voiceEngine.speak("Study mode ready. I created a quick note for you.")
                }
                else -> {
                    sendUserPrompt(routine.triggerPhrase)
                }
            }
        }
    }

    // Memory CRUD & Export
    fun addMemory(category: String, key: String, value: String) = viewModelScope.launch {
        if (!preferences.value.memoryEnabled) {
            _statusBanner.value = "Memory is currently paused. Enable it to save items."
            return@launch
        }
        dataRepo.addMemory(category, key, value)
        _statusBanner.value = "Memory saved locally."
    }

    fun updateMemory(memory: MemoryEntity) = viewModelScope.launch {
        dataRepo.updateMemory(memory)
    }

    fun deleteMemory(id: Long) = viewModelScope.launch {
        dataRepo.deleteMemory(id)
    }

    fun clearNotificationLogs() = viewModelScope.launch {
        dataRepo.clearNotificationLogs()
        _statusBanner.value = "Notification history cleared."
    }

    fun exportAllData() = viewModelScope.launch {
        val json = withContext(Dispatchers.IO) {
            dataRepo.exportUserDataJson(preferences.value.displayName, preferences.value.languageCode)
        }
        _exportedJson.value = json
        _statusBanner.value = "Local data export ready."
    }

    fun deleteAllUserData() = viewModelScope.launch {
        reminders.value.forEach { reminderScheduler.cancel(it.id) }
        dataRepo.clearAllUserData()
        prefsRepo.resetAllPreferences()
        _activeConversationId.value = 0L
        _statusBanner.value = "All local data and preferences deleted."
    }

    fun toast(context: Context, message: String) {
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
    }

    override fun onCleared() {
        stopGeneration()
        voiceEngine.stopListening()
        voiceEngine.stopSpeaking()
        super.onCleared()
    }
}
