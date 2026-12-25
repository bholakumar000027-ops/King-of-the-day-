package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryStd
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.data.model.DeviceSnapshot
import com.example.data.model.MayaLanguage
import com.example.data.model.MayaOrbState
import com.example.domain.voice.VoiceEngineState
import com.example.ui.components.MayaAiOrb
import com.example.ui.components.MayaBackdrop
import com.example.ui.components.MayaGlassCard
import com.example.ui.components.MayaLocalPreviewBanner
import com.example.ui.components.MayaTopBar
import com.example.ui.components.MayaWaveformVisualizer
import com.example.ui.theme.LocalMayaColors
import java.util.Calendar

@Composable
fun HomeDashboardScreen(
    displayName: String,
    orbState: MayaOrbState,
    voiceState: VoiceEngineState,
    deviceSnapshot: DeviceSnapshot,
    pendingRemindersCount: Int,
    recentChats: List<ConversationEntity>,
    reducedMotion: Boolean,
    hapticsEnabled: Boolean,
    onOpenVoice: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onOpenChat: (Long?) -> Unit,
    onOpenControl: () -> Unit,
    onOpenApps: () -> Unit,
    onOpenNotes: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenRoutines: () -> Unit,
    onOpenMemory: () -> Unit,
    onOpenSettings: () -> Unit,
    onToggleFlashlight: () -> Unit,
) {
    var quickInput by remember { mutableStateOf("") }
    val haptic = LocalHapticFeedback.current
    val greeting = remember(displayName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val part = when (hour) {
            in 4..11 -> "Good Morning"
            in 12..16 -> "Good Afternoon"
            in 17..20 -> "Good Evening"
            else -> "Hello"
        }
        "$part, $displayName"
    }

    MayaBackdrop {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Branded Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MAYA AI",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary,
                        )
                        Text(
                            text = greeting,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onOpenControl,
                            modifier = Modifier.testTag("home_control_shortcut"),
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = "Phone control shortcut")
                        }
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_shortcut"),
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Settings shortcut")
                        }
                    }
                }
            }

            // Status pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusMiniChip(
                        icon = if (deviceSnapshot.isCharging) Icons.Default.BatteryChargingFull else Icons.Default.BatteryStd,
                        text = "${deviceSnapshot.batteryPercent}%",
                        tint = if (deviceSnapshot.batteryPercent < 20) MaterialTheme.colorScheme.error else LocalMayaColors.current.success,
                    )
                    StatusMiniChip(
                        icon = if (deviceSnapshot.isConnected) Icons.Default.Wifi else Icons.Default.WifiOff,
                        text = deviceSnapshot.networkType,
                        tint = if (deviceSnapshot.isConnected) MaterialTheme.colorScheme.tertiary else LocalMayaColors.current.warning,
                    )
                    StatusMiniChip(
                        icon = Icons.Default.Alarm,
                        text = "$pendingRemindersCount Alerts",
                        tint = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenReminders,
                    )
                }
            }

            // Central AI Orb Hero Card
            item {
                MayaGlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MayaAiOrb(
                            state = orbState,
                            rmsLevel = voiceState.rmsDb,
                            reducedMotion = reducedMotion,
                            size = 188.dp,
                            onClick = {
                                if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOpenVoice()
                            },
                            modifier = Modifier.testTag("home_maya_orb"),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = stringResource(R.string.greeting_subtitle),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when (orbState) {
                                MayaOrbState.LISTENING -> "Listening carefully…"
                                MayaOrbState.THINKING -> "Preparing your answer…"
                                MayaOrbState.SPEAKING -> "Speaking aloud…"
                                MayaOrbState.OFFLINE -> "Offline — Local actions ready"
                                MayaOrbState.IDLE -> "Tap the mic or ask in Hindi, English or Hinglish"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Large glowing mic button
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.primary,
                                            MaterialTheme.colorScheme.tertiary,
                                        )
                                    )
                                )
                                .clickable {
                                    if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onOpenVoice()
                                }
                                .testTag("home_mic_button"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = stringResource(R.string.cd_microphone),
                                tint = Color.White,
                                modifier = Modifier.size(32.dp),
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedTextField(
                            value = quickInput,
                            onValueChange = { quickInput = it },
                            placeholder = { Text("Ask MAYA anything…") },
                            singleLine = true,
                            shape = RoundedCornerShape(18.dp),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                if (quickInput.isNotBlank()) {
                                    onSendPrompt(quickInput)
                                    quickInput = ""
                                    onOpenChat(null)
                                }
                            }),
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (quickInput.isNotBlank()) {
                                            onSendPrompt(quickInput)
                                            quickInput = ""
                                            onOpenChat(null)
                                        }
                                    },
                                    modifier = Modifier.testTag("home_send_button"),
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send,
                                        contentDescription = stringResource(R.string.cd_send_message),
                                        tint = MaterialTheme.colorScheme.tertiary,
                                    )
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("home_quick_input"),
                        )
                    }
                }
            }

            // Local Preview notice (because Firebase was declined)
            item {
                MayaLocalPreviewBanner(isOnline = deviceSnapshot.isConnected)
            }

            // Quick Actions Grid
            item {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
            }
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    item {
                        QuickActionTile(
                            title = if (deviceSnapshot.isFlashlightOn) "Torch ON" else "Flashlight",
                            icon = if (deviceSnapshot.isFlashlightOn) Icons.Default.FlashlightOn else Icons.Default.FlashlightOff,
                            tint = if (deviceSnapshot.isFlashlightOn) LocalMayaColors.current.warning else MaterialTheme.colorScheme.tertiary,
                            onClick = onToggleFlashlight,
                        )
                    }
                    item {
                        QuickActionTile("Notes", Icons.Default.EditNote, MaterialTheme.colorScheme.secondary, onOpenNotes)
                    }
                    item {
                        QuickActionTile("Reminders", Icons.Default.Alarm, MaterialTheme.colorScheme.primary, onOpenReminders)
                    }
                    item {
                        QuickActionTile("Apps", Icons.Default.Apps, MaterialTheme.colorScheme.tertiary, onOpenApps)
                    }
                    item {
                        QuickActionTile("Routines", Icons.Default.Bolt, LocalMayaColors.current.success, onOpenRoutines)
                    }
                    item {
                        QuickActionTile("Memory", Icons.Default.Psychology, MaterialTheme.colorScheme.secondary, onOpenMemory)
                    }
                }
            }

            // Recent Chats
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Recent Chats",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenChat(0L) },
                    ) {
                        Text(
                            text = "New Chat",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        )
                    }
                }
            }

            if (recentChats.isEmpty()) {
                item {
                    MayaGlassCard(
                        onClick = { onOpenChat(0L) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("No conversations yet", style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "Tap here to say hello to MAYA in Hindi, English, or Hinglish.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            } else {
                items(recentChats.take(4), key = { it.id }) { chat ->
                    MayaGlassCard(
                        onClick = { onOpenChat(chat.id) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.GraphicEq, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chat.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    "Language: ${MayaLanguage.fromCode(chat.languageCode).label}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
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
private fun StatusMiniChip(
    icon: ImageVector,
    text: String,
    tint: Color,
    onClick: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = tint.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
        modifier = if (onClick != null) Modifier.clip(RoundedCornerShape(50)).clickable(onClick = onClick) else Modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
) {
    MayaGlassCard(
        onClick = onClick,
        modifier = Modifier.width(104.dp),
        borderColor = tint.copy(alpha = 0.35f),
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun VoiceAssistantScreen(
    orbState: MayaOrbState,
    voiceState: VoiceEngineState,
    lastReply: String,
    currentLanguage: MayaLanguage,
    continuousMode: Boolean,
    reducedMotion: Boolean,
    onSelectLanguage: (MayaLanguage) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onRepeat: () -> Unit,
    onToggleContinuous: () -> Unit,
    onClearError: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var micPermissionDenied by remember { mutableStateOf(false) }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        micPermissionDenied = !granted
        if (granted) onStartListening()
    }

    fun triggerMic() {
        if (voiceState.isListening) {
            onStopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            micPermissionDenied = false
            onStartListening()
        } else {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    MayaBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            MayaTopBar(
                title = "Voice Assistant",
                subtitle = voiceState.activeVoiceName.ifBlank { "Ready • ${currentLanguage.label}" },
                onBack = onBack,
                actions = {
                    OutlinedButton(onClick = {
                        (context as? android.app.Activity)?.moveTaskToBack(true)
                    }) {
                        Text("Minimize")
                    }
                },
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                MayaLanguage.entries.forEach { lang ->
                    FilterChip(
                        selected = currentLanguage == lang,
                        onClick = { onSelectLanguage(lang) },
                        label = { Text(lang.label) },
                    )
                }
            }

            Spacer(modifier = Modifier.weight(0.6f))

            MayaAiOrb(
                state = orbState,
                rmsLevel = voiceState.rmsDb,
                reducedMotion = reducedMotion,
                size = 240.dp,
                onClick = ::triggerMic,
                modifier = Modifier.testTag("voice_orb_trigger"),
            )

            Spacer(modifier = Modifier.height(18.dp))

            MayaWaveformVisualizer(
                active = voiceState.isListening || voiceState.isSpeaking,
                rmsLevel = voiceState.rmsDb,
                reducedMotion = reducedMotion,
                modifier = Modifier.padding(horizontal = 36.dp),
            )

            Spacer(modifier = Modifier.height(18.dp))

            MayaGlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
            ) {
                val transcript = when {
                    voiceState.isListening && voiceState.partialTranscript.isNotBlank() -> voiceState.partialTranscript
                    voiceState.isListening -> "Listening in ${currentLanguage.label}… Speak now"
                    micPermissionDenied -> "Microphone permission was denied. Enable it in Settings or use text chat."
                    voiceState.errorMessage != null -> voiceState.errorMessage
                    else -> lastReply
                }
                Text(
                    text = if (voiceState.isListening) "You" else "MAYA",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (voiceState.isListening) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.secondary,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = transcript,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Start,
                )
                if (voiceState.errorMessage != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(onClick = onClearError) { Text("Dismiss") }
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            FilterChip(
                selected = continuousMode,
                onClick = onToggleContinuous,
                label = { Text(if (continuousMode) "Continuous Mode: ON" else "Continuous Mode: OFF") },
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedButton(
                    onClick = onRepeat,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(Icons.Default.Replay, contentDescription = stringResource(R.string.cd_repeat_response))
                }

                Button(
                    onClick = ::triggerMic,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (voiceState.isListening) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .size(80.dp)
                        .testTag("voice_main_mic_button"),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(
                        imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = stringResource(R.string.cd_microphone),
                        modifier = Modifier.size(36.dp),
                    )
                }

                OutlinedButton(
                    onClick = onStopSpeaking,
                    shape = CircleShape,
                    modifier = Modifier.size(56.dp),
                    contentPadding = PaddingValues(0.dp),
                ) {
                    Icon(Icons.Default.Stop, contentDescription = stringResource(R.string.cd_stop_speaking))
                }
            }
        }
    }
}
