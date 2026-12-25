package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.local.NotificationLogEntity
import com.example.data.model.MayaLanguage
import com.example.data.preferences.MayaUserPreferences
import com.example.domain.voice.VoiceEngineState
import com.example.service.MayaNotificationListenerService
import com.example.ui.components.MayaBackdrop
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaTopBar
import com.example.ui.navigation.MayaRoutes
import com.example.ui.theme.LocalMayaColors

private data class SettingsMenuItem(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
)

@Composable
fun SettingsHubScreen(
    prefs: MayaUserPreferences,
    onNavigate: (String) -> Unit,
) {
    val menuSections = remember(prefs) {
        listOf(
            "Assistant" to listOf(
                SettingsMenuItem("Voice Settings", "Soft female voice, speed & pitch", Icons.Default.GraphicEq, MayaRoutes.VOICE_SETTINGS),
                SettingsMenuItem("Language Settings", MayaLanguage.fromCode(prefs.languageCode).nativeLabel, Icons.Default.Translate, MayaRoutes.LANGUAGE_SETTINGS),
                SettingsMenuItem("Wake-Word Settings", if (prefs.wakeWordEnabled) "Active (Foreground)" else "Disabled by default", Icons.Default.Mic, MayaRoutes.WAKE_WORD_SETTINGS),
                SettingsMenuItem("Notification Settings", "Reminders, alerts & reader", Icons.Default.Notifications, MayaRoutes.NOTIFICATION_SETTINGS),
                SettingsMenuItem("Personal AI Memory", if (prefs.memoryEnabled) "User-controlled & active" else "Paused", Icons.Default.Psychology, MayaRoutes.MEMORY),
            ),
            "Tools" to listOf(
                SettingsMenuItem("Smart Notes", "Offline Room notes & voice-to-note", Icons.Default.EditNote, MayaRoutes.NOTES),
                SettingsMenuItem("Reminders", "Exact AlarmManager scheduling", Icons.Default.Alarm, MayaRoutes.REMINDERS),
                SettingsMenuItem("Smart Routines", "Good Morning, Study & favorites", Icons.Default.Bolt, MayaRoutes.ROUTINES),
                SettingsMenuItem("App Launcher", "Search & favorite installed apps", Icons.Default.Apps, MayaRoutes.APPS),
            ),
            "Account & Trust" to listOf(
                SettingsMenuItem("Profile & Theme", "${prefs.displayName} • ${prefs.themeMode}", Icons.Default.Person, MayaRoutes.PROFILE),
                SettingsMenuItem("Privacy Dashboard", "Permissions, export & delete data", Icons.Default.Security, MayaRoutes.PRIVACY),
                SettingsMenuItem("Help & Support", "Tips & troubleshooting", Icons.Default.HelpOutline, MayaRoutes.HELP),
                SettingsMenuItem("About MAYA", "Version, capabilities & status", Icons.Default.Info, MayaRoutes.ABOUT),
            ),
        )
    }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                MayaTopBar(title = "Settings", subtitle = "Personalize MAYA AI")
            }

            menuSections.forEach { (section, rows) ->
                item {
                    Text(
                        text = section,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(top = 6.dp, bottom = 2.dp),
                    )
                }
                items(rows, key = { it.route }) { row ->
                    MayaGlassCard(
                        onClick = { onNavigate(row.route) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_item_${row.route}"),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(row.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(row.title, style = MaterialTheme.typography.titleMedium)
                                Text(row.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun VoiceSettingsScreen(
    prefs: MayaUserPreferences,
    voiceState: VoiceEngineState,
    onSave: (Float, Float, String, Boolean, Boolean, String, Boolean) -> Unit,
    onPreview: (MayaLanguage?) -> Unit,
    onStop: () -> Unit,
    onRefreshVoices: () -> Unit,
    onDownloadVoicePacks: () -> Unit,
    onBack: () -> Unit,
) {
    var speed by remember(prefs.voiceSpeed) { mutableFloatStateOf(prefs.voiceSpeed) }
    var pitch by remember(prefs.voicePitch) { mutableFloatStateOf(prefs.voicePitch) }
    var presetCode by remember(prefs.voicePresetCode) { mutableStateOf(prefs.voicePresetCode) }
    var naturalPauses by remember(prefs.naturalPausesEnabled) { mutableStateOf(prefs.naturalPausesEnabled) }
    var selectedVoice by remember(prefs.selectedVoiceName) { mutableStateOf(prefs.selectedVoiceName) }
    var autoSpeak by remember(prefs.autoSpeakReplies) { mutableStateOf(prefs.autoSpeakReplies) }
    var continuous by remember(prefs.continuousConversation) { mutableStateOf(prefs.continuousConversation) }
    var previewLang by remember(prefs.languageCode) { mutableStateOf(MayaLanguage.fromCode(prefs.languageCode)) }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(
                    title = "Voice Settings",
                    subtitle = "Premium natural female voice tuning",
                    onBack = onBack,
                    actions = {
                        OutlinedButton(onClick = onRefreshVoices) {
                            Text("Refresh")
                        }
                    },
                )
            }

            // Active Voice Banner
            item {
                MayaGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f),
                ) {
                    Text(
                        text = "ACTIVE VOICE • ${voiceState.activeVoiceQuality.uppercase()}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = voiceState.activeVoiceName.ifBlank { "Auto-selecting best soft female voice…" },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Hindi & English auto-switch per reply with natural sentence pauses and warm prosody.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Voice Personality Presets
            item {
                Text("Voice Personality Presets", style = MaterialTheme.typography.titleLarge)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.example.data.model.VoicePreset.entries.forEach { preset ->
                        val active = presetCode == preset.code
                        MayaGlassCard(
                            onClick = {
                                presetCode = preset.code
                                speed = preset.speed
                                pitch = preset.pitch
                                onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                                onPreview(previewLang)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_preset_${preset.code.lowercase()}"),
                            borderColor = if (active) MaterialTheme.colorScheme.primary else LocalMayaColors.current.cardBorder,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RadioButton(
                                    selected = active,
                                    onClick = {
                                        presetCode = preset.code
                                        speed = preset.speed
                                        pitch = preset.pitch
                                        onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                                        onPreview(previewLang)
                                    },
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(preset.label, style = MaterialTheme.typography.titleMedium)
                                    Text(preset.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(
                                    "${String.format("%.2f", preset.speed)}x • ${String.format("%.2f", preset.pitch)}p",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
            }

            // Fine Tuning & Multilingual Preview
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Fine-Tune Speech Speed (${String.format("%.2f", speed)}x)", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = speed,
                        onValueChange = { speed = it },
                        onValueChangeFinished = {
                            onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                        },
                        valueRange = 0.65f..1.45f,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("Fine-Tune Voice Pitch (${String.format("%.2f", pitch)})", style = MaterialTheme.typography.labelLarge)
                    Slider(
                        value = pitch,
                        onValueChange = { pitch = it },
                        onValueChangeFinished = {
                            onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                        },
                        valueRange = 0.75f..1.38f,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Preview Language", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MayaLanguage.entries.forEach { lang ->
                            androidx.compose.material3.FilterChip(
                                selected = previewLang == lang,
                                onClick = { previewLang = lang },
                                label = { Text(lang.label) },
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { onPreview(previewLang) },
                            modifier = Modifier.weight(1f).testTag("voice_preview_button"),
                        ) {
                            Icon(Icons.Default.VolumeUp, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Preview ${previewLang.label}")
                        }
                        OutlinedButton(onClick = onStop) { Text("Stop") }
                    }
                }
            }

            // Natural Delivery Options
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow("Natural Breathing Pauses", "Add soft pauses & gentle pitch lift on questions", naturalPauses) {
                        naturalPauses = it
                        onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingToggleRow("Auto-speak Replies", "Speak responses aloud automatically", autoSpeak) {
                        autoSpeak = it
                        onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    SettingToggleRow("Continuous Conversation", "Re-open mic after MAYA finishes speaking", continuous) {
                        continuous = it
                        onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                    }
                }
            }

            // Download Better Voices CTA
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Want Even More Human Sound?", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Download Google's official Hindi (India) & English (India) HD female neural voice packs directly in Android Settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onDownloadVoicePacks,
                        modifier = Modifier.fillMaxWidth().testTag("download_voice_packs_button"),
                    ) {
                        Text("Download HD Voice Packs")
                    }
                }
            }

            item {
                Text("Installed Device Voices", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Ranked automatically with premium neural female Hindi & English voices first.",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (voiceState.availableVoices.isEmpty()) {
                item {
                    MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Using system default TextToSpeech voice tuned for soft female delivery. Tap 'Download HD Voice Packs' above to add neural Hindi/English voices.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            } else {
                items(voiceState.availableVoices, key = { it.name }) { voice ->
                    MayaGlassCard(
                        onClick = {
                            selectedVoice = voice.name
                            onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                            onPreview(if (voice.localeTag.startsWith("hi")) MayaLanguage.HINDI else previewLang)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (selectedVoice == voice.name) MaterialTheme.colorScheme.primary else LocalMayaColors.current.cardBorder,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = selectedVoice == voice.name,
                                onClick = {
                                    selectedVoice = voice.name
                                    onSave(speed, pitch, selectedVoice, autoSpeak, continuous, presetCode, naturalPauses)
                                    onPreview(if (voice.localeTag.startsWith("hi")) MayaLanguage.HINDI else previewLang)
                                },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(voice.displayName, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${voice.localeTag} • ${voice.qualityLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (voice.isFemaleHint) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LanguageSettingsScreen(
    prefs: MayaUserPreferences,
    onSelectLanguage: (String, Boolean) -> Unit,
    onBack: () -> Unit,
) {
    MayaBackdrop {
        Column(modifier = Modifier.fillMaxSize()) {
            MayaTopBar(title = "Language Settings", subtitle = "Hindi, English & Hinglish", onBack = onBack)

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                MayaLanguage.entries.forEach { lang ->
                    MayaGlassCard(
                        onClick = { onSelectLanguage(lang.code, prefs.autoDetectLanguage) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RadioButton(
                                selected = prefs.languageCode == lang.code,
                                onClick = { onSelectLanguage(lang.code, prefs.autoDetectLanguage) },
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(lang.label, style = MaterialTheme.typography.titleMedium)
                                Text("${lang.nativeLabel} • Speech: ${lang.speechLocaleTag}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }

                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow(
                        title = "Auto-detect Language",
                        subtitle = "Adapt gently between Hindi, English & Hinglish",
                        checked = prefs.autoDetectLanguage,
                        onCheckedChange = { onSelectLanguage(prefs.languageCode, it) },
                    )
                }
            }
        }
    }
}

@Composable
fun WakeWordSettingsScreen(
    prefs: MayaUserPreferences,
    isServiceRunning: Boolean,
    onToggleWakeWord: (Boolean) -> Unit,
    onToggleBatterySaver: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micOk = results[Manifest.permission.RECORD_AUDIO] == true
        if (micOk) onToggleWakeWord(true)
    }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "Wake-Word Engine", subtitle = "Wake phrase: \"MAYA\"", onBack = onBack)
            }
            item {
                MayaGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f),
                ) {
                    Text("Honest Privacy & Platform Notice", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "• Disabled by default.\n" +
                            "• Uses a visible foreground service notification with a persistent Stop Listening button.\n" +
                            "• Never secretly records or uploads ambient audio.\n" +
                            "• Respects Android background & battery restrictions (not a restricted hardware always-on DSP).",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow(
                        title = "Enable Wake-Word Service",
                        subtitle = if (isServiceRunning) "Foreground indicator currently active" else "Currently turned off",
                        checked = prefs.wakeWordEnabled || isServiceRunning,
                        onCheckedChange = { wantEnable ->
                            if (wantEnable) {
                                val perms = buildList {
                                    add(Manifest.permission.RECORD_AUDIO)
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        add(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                val allGranted = perms.all {
                                    ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                                }
                                if (allGranted) onToggleWakeWord(true)
                                else permLauncher.launch(perms.toTypedArray())
                            } else {
                                onToggleWakeWord(false)
                            }
                        },
                    )
                    if (isServiceRunning) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = { onToggleWakeWord(false) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Stop Listening Now")
                        }
                    }
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow(
                        title = "Battery Saver Mode",
                        subtitle = "Pause wake-word automatically on low battery",
                        checked = prefs.wakeWordBatterySaver,
                        onCheckedChange = onToggleBatterySaver,
                    )
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Minimize & Background Voice", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "• Tap 'Minimize App' inside Siri Mode or Voice Assistant so MAYA keeps speaking replies while you use other apps.\n" +
                            "• Add the 'MAYA AI' Quick Settings Tile from your notification shade to summon MAYA over any app.\n" +
                            "• Long-press the MAYA app icon for Ask MAYA, Quick Note, Reminders & Flashlight shortcuts.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                        addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Open Battery Optimization Settings")
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationSettingsScreen(
    prefs: MayaUserPreferences,
    recentLogs: List<NotificationLogEntity>,
    onUpdateSettings: (Boolean, Boolean, Boolean) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onClearLogs: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val listenerGranted = remember(recentLogs) { MayaNotificationListenerService.isPermissionGranted(context) }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                MayaTopBar(title = "Notifications", subtitle = "Reminders, alerts & optional reader", onBack = onBack)
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingToggleRow(
                        title = "Custom Notification Sound",
                        subtitle = "Play sound for reminders and alarms",
                        checked = prefs.customNotificationSound,
                        onCheckedChange = { onUpdateSettings(prefs.notificationReadingEnabled, prefs.notificationSummaryEnabled, it) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingToggleRow(
                        title = "Read Notifications Aloud",
                        subtitle = "Requires explicit Notification Access below",
                        checked = prefs.notificationReadingEnabled,
                        onCheckedChange = { onUpdateSettings(it, prefs.notificationSummaryEnabled, prefs.customNotificationSound) },
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    SettingToggleRow(
                        title = "Notification Summaries",
                        subtitle = "Group recent alerts locally inside MAYA",
                        checked = prefs.notificationSummaryEnabled,
                        onCheckedChange = { onUpdateSettings(prefs.notificationReadingEnabled, it, prefs.customNotificationSound) },
                    )
                }
            }
            item {
                MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = if (listenerGranted) "Notification Access: Granted" else "Notification Access: Not Granted",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (listenerGranted) LocalMayaColors.current.success else LocalMayaColors.current.warning,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        "Android requires explicit user authorization before any app can read notifications.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(onClick = onOpenNotificationAccess, modifier = Modifier.fillMaxWidth()) {
                        Text("Open Notification Access Settings")
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Recent Local Previews", style = MaterialTheme.typography.titleLarge)
                    if (recentLogs.isNotEmpty()) {
                        OutlinedButton(onClick = onClearLogs) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Clear")
                        }
                    }
                }
            }
            if (recentLogs.isEmpty()) {
                item {
                    MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No notifications captured. Previews appear only after you grant Notification Access.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            } else {
                items(recentLogs, key = { it.id }) { log ->
                    MayaGlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(log.appName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                        Text(log.title, style = MaterialTheme.typography.titleMedium)
                        Text(log.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
