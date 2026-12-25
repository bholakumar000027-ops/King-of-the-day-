package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.model.MayaOrbState
import com.example.domain.siri.SiriCardType
import com.example.domain.siri.SiriSkillResult
import com.example.domain.voice.VoiceEngineState
import com.example.ui.theme.LocalMayaColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SiriCommandSheet(
    orbState: MayaOrbState,
    voiceState: VoiceEngineState,
    lastReply: String,
    activeCard: SiriSkillResult?,
    isBackgroundVoiceOn: Boolean,
    reducedMotion: Boolean,
    onSubmitText: (String) -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onStopSpeaking: () -> Unit,
    onMinimizeToBackground: () -> Unit,
    onToggleBackgroundVoice: (Boolean) -> Unit,
    onOpenFullVoice: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var input by remember { mutableStateOf("") }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartListening()
    }

    fun triggerMic() {
        if (voiceState.isListening) {
            onStopListening()
            return
        }
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) onStartListening() else micLauncher.launch(Manifest.permission.RECORD_AUDIO)
    }

    val quickChips = remember {
        listOf(
            "Set timer 5 min",
            "145 * 24",
            "10 km to miles",
            "Flip a coin",
            "Roll dice",
            "Check storage",
            "Tell me a joke",
            "Next song",
            "Alarm 7:00 am",
        )
    }

    val transition = rememberInfiniteTransition(label = "siri_glow")
    val glowAlpha by if (reducedMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.85f) }
    } else {
        transition.animateFloat(
            initialValue = 0.5f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Reverse),
            label = "siri_alpha",
        )
    }

    val edgeBrush = Brush.horizontalGradient(
        listOf(
            MaterialTheme.colorScheme.primary.copy(alpha = glowAlpha),
            MaterialTheme.colorScheme.tertiary.copy(alpha = glowAlpha),
            MaterialTheme.colorScheme.secondary.copy(alpha = glowAlpha),
        )
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        dragHandle = null,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 2.dp,
                    brush = edgeBrush,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                )
                .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top bar with Minimize & Close
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "MAYA SIRI MODE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    if (isBackgroundVoiceOn) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = LocalMayaColors.current.success.copy(alpha = 0.16f),
                        ) {
                            Text(
                                "BG READY",
                                style = MaterialTheme.typography.labelSmall,
                                color = LocalMayaColors.current.success,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (!isBackgroundVoiceOn) onToggleBackgroundVoice(true)
                            onMinimizeToBackground()
                        },
                        modifier = Modifier.testTag("siri_minimize_button"),
                    ) {
                        Icon(
                            Icons.Default.PictureInPictureAlt,
                            contentDescription = "Minimize to background",
                            tint = MaterialTheme.colorScheme.tertiary,
                        )
                    }
                    IconButton(onClick = onOpenFullVoice) {
                        Icon(Icons.Default.OpenInNew, contentDescription = "Open full voice screen")
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Siri sheet")
                    }
                }
            }

            // Dynamic Siri Answer Card
            AnimatedVisibility(
                visible = activeCard != null,
                enter = fadeIn() + slideInVertically(),
            ) {
                activeCard?.let { card ->
                    SiriAnswerCard(card = card, modifier = Modifier.padding(vertical = 8.dp))
                }
            }

            // Orb + Live Waveform
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                MayaAiOrb(
                    state = orbState,
                    rmsLevel = voiceState.rmsDb,
                    reducedMotion = reducedMotion,
                    size = 96.dp,
                    onClick = ::triggerMic,
                    modifier = Modifier.testTag("siri_sheet_orb"),
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = when {
                            voiceState.isListening -> "Listening…"
                            voiceState.isSpeaking -> "Speaking…"
                            orbState == MayaOrbState.THINKING -> "Thinking…"
                            else -> "How can I help you?"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = when {
                            voiceState.isListening && voiceState.partialTranscript.isNotBlank() -> voiceState.partialTranscript
                            else -> lastReply
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                    )
                }
            }

            MayaWaveformVisualizer(
                active = voiceState.isListening || voiceState.isSpeaking,
                rmsLevel = voiceState.rmsDb,
                reducedMotion = reducedMotion,
                barCount = 24,
                modifier = Modifier.padding(vertical = 4.dp),
            )

            // Quick Siri Skill Chips
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(quickChips) { chip ->
                    AssistChip(
                        onClick = { onSubmitText(chip) },
                        label = { Text(chip) },
                    )
                }
            }

            // Input & Action Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text("Ask Siri-style command…") },
                    singleLine = true,
                    shape = RoundedCornerShape(24.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = {
                        if (input.isNotBlank()) {
                            onSubmitText(input)
                            input = ""
                        }
                    }),
                    trailingIcon = {
                        IconButton(
                            onClick = {
                                if (input.isNotBlank()) {
                                    onSubmitText(input)
                                    input = ""
                                }
                            },
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send command")
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("siri_sheet_input"),
                )

                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            if (voiceState.isListening) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary
                        )
                        .clickable { triggerMic() }
                        .testTag("siri_sheet_mic_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (voiceState.isListening) Icons.Default.Stop else Icons.Default.Mic,
                        contentDescription = "Tap to talk",
                        tint = Color.White,
                    )
                }
            }

            // Background Usage Controls Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = { onMinimizeToBackground() },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Icons.Default.PictureInPictureAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Minimize App", maxLines = 1)
                }
                OutlinedButton(
                    onClick = {
                        if (voiceState.isSpeaking) onStopSpeaking()
                        else onToggleBackgroundVoice(!isBackgroundVoiceOn)
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        when {
                            voiceState.isSpeaking -> "Stop Voice"
                            isBackgroundVoiceOn -> "Bg Voice: ON"
                            else -> "Enable Bg Voice"
                        },
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun SiriAnswerCard(
    card: SiriSkillResult,
    modifier: Modifier = Modifier,
) {
    val icon = when (card.type) {
        SiriCardType.CALCULATION -> Icons.Default.Calculate
        SiriCardType.CONVERSION -> Icons.Default.SwapHoriz
        SiriCardType.TIMER -> Icons.Default.Timer
        SiriCardType.ALARM -> Icons.Default.Alarm
        SiriCardType.CALENDAR -> Icons.Default.CalendarMonth
        SiriCardType.MEDIA -> Icons.Default.MusicNote
        SiriCardType.STORAGE -> Icons.Default.Storage
        SiriCardType.FUN -> Icons.Default.Casino
        SiriCardType.NAVIGATION -> Icons.Default.Map
        SiriCardType.COMMUNICATION -> Icons.Default.Email
        SiriCardType.JOKE -> Icons.Default.Mood
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f)),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    card.title.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.tertiary,
                )
                Text(
                    card.value,
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Start,
                )
                if (card.subtitle.isNotBlank()) {
                    Text(
                        card.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
