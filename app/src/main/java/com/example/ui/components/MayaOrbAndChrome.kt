package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.MayaOrbState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalMayaColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MayaBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val mayaColors = LocalMayaColors.current
    val bg = MaterialTheme.colorScheme.background
    val primaryGlow = mayaColors.glowPrimary
    val accentGlow = mayaColors.glowAccent

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(primaryGlow.copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.1f),
                    radius = size.width * 0.85f,
                ),
                center = Offset(size.width * 0.2f, size.height * 0.1f),
                radius = size.width * 0.85f,
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accentGlow.copy(alpha = 0.18f), Color.Transparent),
                    center = Offset(size.width * 0.9f, size.height * 0.8f),
                    radius = size.width * 0.75f,
                ),
                center = Offset(size.width * 0.9f, size.height * 0.8f),
                radius = size.width * 0.75f,
            )
        }
        content()
    }
}

@Composable
fun MayaGlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    borderColor: Color = LocalMayaColors.current.cardBorder,
    containerColor: Color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Surface(
        modifier = if (onClick != null) {
            modifier.clip(shape).clickable(onClick = onClick)
        } else {
            modifier
        },
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor.copy(alpha = 0.72f)),
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content,
        )
    }
}

@Composable
fun MayaAiOrb(
    state: MayaOrbState,
    rmsLevel: Float = 0f,
    reducedMotion: Boolean = false,
    size: Dp = 208.dp,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val accent = MaterialTheme.colorScheme.tertiary
    val orbCd = stringResource(R.string.cd_maya_orb)

    val transition = rememberInfiniteTransition(label = "maya_orb_transition")
    val pulse by if (reducedMotion) {
        rememberStaticState(1f)
    } else {
        transition.animateFloat(
            initialValue = 0.94f,
            targetValue = when (state) {
                MayaOrbState.LISTENING -> 1.1f
                MayaOrbState.SPEAKING -> 1.07f
                MayaOrbState.THINKING -> 1.04f
                else -> 1.01f
            },
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        MayaOrbState.LISTENING -> 720
                        MayaOrbState.SPEAKING -> 580
                        MayaOrbState.THINKING -> 950
                        else -> 2400
                    },
                    easing = FastOutSlowInEasing,
                ),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "orb_pulse",
        )
    }

    val spin by if (reducedMotion) {
        rememberStaticState(0f)
    } else {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (state) {
                        MayaOrbState.THINKING -> 2600
                        MayaOrbState.LISTENING -> 4200
                        else -> 11000
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "orb_spin",
        )
    }

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_maya_orb_bg)
    } else {
        null
    }

    val audioBoost = (rmsLevel / 12f).coerceIn(0f, 0.14f)
    val effectiveScale = pulse + if (state == MayaOrbState.LISTENING) audioBoost else 0f

    val ringColor = when (state) {
        MayaOrbState.LISTENING -> accent
        MayaOrbState.SPEAKING -> secondary
        MayaOrbState.THINKING -> primary
        MayaOrbState.OFFLINE -> Color(0xFF6B657A)
        MayaOrbState.IDLE -> primary
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = orbCd }
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClick)
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        // Volumetric plasma artwork core
        AsyncImage(
            model = R.drawable.img_maya_orb_bg,
            contentDescription = null,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size * 0.78f * effectiveScale.coerceAtMost(1.12f))
                .clip(CircleShape)
                .alpha(if (state == MayaOrbState.OFFLINE) 0.48f else 0.92f),
        )

        // Dynamic 3D-inspired orbital rings & neon glow
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = (this.size.minDimension / 2f) * 0.86f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ringColor.copy(alpha = 0.36f), Color.Transparent),
                    center = center,
                    radius = radius * 1.15f * effectiveScale.coerceAtMost(1.12f),
                ),
                radius = radius * 1.15f * effectiveScale.coerceAtMost(1.12f),
                center = center,
            )

            rotate(degrees = spin, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, accent, primary, secondary, Color.Transparent),
                        center = center,
                    ),
                    startAngle = 0f,
                    sweepAngle = 220f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.92f, center.y - radius * 0.92f),
                    size = androidx.compose.ui.geometry.Size(radius * 1.84f, radius * 1.84f),
                    style = Stroke(width = 3.5f),
                )
            }

            rotate(degrees = -spin * 0.7f, pivot = center) {
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(Color.Transparent, secondary, accent, Color.Transparent),
                        center = center,
                    ),
                    startAngle = 140f,
                    sweepAngle = 190f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.76f, center.y - radius * 0.76f),
                    size = androidx.compose.ui.geometry.Size(radius * 1.52f, radius * 1.52f),
                    style = Stroke(width = 2.5f),
                )
            }

            // Orbiting star particles
            for (i in 0 until 3) {
                val angleRad = ((spin + i * 120f) * PI / 180.0)
                val px = center.x + (radius * 0.92f * cos(angleRad)).toFloat()
                val py = center.y + (radius * 0.92f * sin(angleRad)).toFloat()
                drawCircle(
                    color = if (i % 2 == 0) accent else secondary,
                    radius = if (state == MayaOrbState.IDLE) 4f else 6f,
                    center = Offset(px, py),
                )
            }
        }

        // Inner state badge
        if (state != MayaOrbState.IDLE) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.88f))
                    .border(1.dp, ringColor.copy(alpha = 0.8f), RoundedCornerShape(50))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text(
                    text = when (state) {
                        MayaOrbState.LISTENING -> "Listening…"
                        MayaOrbState.THINKING -> "Thinking…"
                        MayaOrbState.SPEAKING -> "Speaking…"
                        MayaOrbState.OFFLINE -> "Offline Mode"
                        MayaOrbState.IDLE -> ""
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = ringColor,
                )
            }
        }
    }
}

@Composable
private fun rememberStaticState(value: Float): androidx.compose.runtime.State<Float> =
    androidx.compose.runtime.remember { androidx.compose.runtime.mutableFloatStateOf(value) }

@Composable
fun MayaWaveformVisualizer(
    active: Boolean,
    rmsLevel: Float = 0f,
    reducedMotion: Boolean = false,
    barCount: Int = 18,
    modifier: Modifier = Modifier,
) {
    val primary = MaterialTheme.colorScheme.primary
    val accent = MaterialTheme.colorScheme.tertiary
    val transition = rememberInfiniteTransition(label = "wave")
    val phase by if (active && !reducedMotion) {
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing)),
            label = "wave_phase",
        )
    } else {
        rememberStaticState(0f)
    }

    Canvas(modifier = modifier.height(34.dp).fillMaxWidth()) {
        val totalSpacing = size.width / barCount
        val barWidth = (totalSpacing * 0.45f).coerceAtLeast(3f)
        val midY = size.height / 2f
        val energy = if (active) (0.35f + (rmsLevel / 14f)).coerceIn(0.35f, 1f) else 0.14f

        for (i in 0 until barCount) {
            val wave = if (active && !reducedMotion) {
                (0.45f + 0.55f * kotlin.math.abs(sin(phase + i * 0.55f))) * energy
            } else {
                0.2f + 0.12f * kotlin.math.abs(sin(i * 0.7f))
            }
            val barHeight = (size.height * wave).coerceIn(5f, size.height)
            val x = i * totalSpacing + totalSpacing / 2f
            val color = if (i % 3 == 0) accent else primary
            drawLine(
                color = color.copy(alpha = if (active) 0.92f else 0.4f),
                start = Offset(x, midY - barHeight / 2f),
                end = Offset(x, midY + barHeight / 2f),
                strokeWidth = barWidth,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        }
    }
}

@Composable
fun MayaTopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    subtitle: String? = null,
    actions: @Composable () -> Unit = {},
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground,
                )
            }
        } else {
            Spacer(modifier = Modifier.width(12.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        actions()
    }
}

@Composable
fun MayaLocalPreviewBanner(
    isOnline: Boolean,
    modifier: Modifier = Modifier,
) {
    val mayaColors = LocalMayaColors.current
    val tint = if (!isOnline) mayaColors.warning else MaterialTheme.colorScheme.tertiary
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = if (!isOnline) Icons.Default.CloudOff else Icons.Default.Info,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (!isOnline) {
                    "Offline Mode • Local notes, reminders, voice & phone controls active."
                } else {
                    stringResource(R.string.firebase_notice_short)
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
fun MayaFormattedText(
    text: String,
    color: Color = MaterialTheme.colorScheme.onSurface,
) {
    val codeBg = MaterialTheme.colorScheme.background.copy(alpha = 0.8f)
    val accent = MaterialTheme.colorScheme.tertiary
    val segments = text.split("```")

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        segments.forEachIndexed { index, part ->
            if (index % 2 == 1) {
                val lines = part.trim().lines()
                val lang = if (lines.size > 1 && lines.first().length <= 16 && !lines.first().contains(" ")) lines.first() else null
                val code = if (lang != null) lines.drop(1).joinToString("\n") else part.trim()
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(codeBg)
                        .border(1.dp, LocalMayaColors.current.cardBorder, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                ) {
                    if (lang != null) {
                        Text(
                            text = lang.uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = code,
                        style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            } else if (part.isNotBlank()) {
                val annotated = buildAnnotatedString {
                    val boldParts = part.trim().split("**")
                    boldParts.forEachIndexed { bIdx, bText ->
                        if (bIdx % 2 == 1) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = color)) {
                                append(bText)
                            }
                        } else {
                            append(bText)
                        }
                    }
                }
                Text(
                    text = annotated,
                    style = MaterialTheme.typography.bodyLarge,
                    color = color,
                )
            }
        }
    }
}

@Composable
fun MayaConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String = "Confirm",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                modifier = Modifier.testTag("confirm_dialog_button"),
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
