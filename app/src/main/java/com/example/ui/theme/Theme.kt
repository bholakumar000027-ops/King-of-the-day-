package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val MayaDarkColorScheme = darkColorScheme(
    primary = MayaPrimary,
    onPrimary = Color.White,
    primaryContainer = MayaPrimaryDark,
    onPrimaryContainer = Color.White,
    secondary = MayaSecondary,
    onSecondary = Color(0xFF1A0835),
    secondaryContainer = MayaCard,
    onSecondaryContainer = MayaText,
    tertiary = MayaAccent,
    onTertiary = Color(0xFF022024),
    tertiaryContainer = MayaAccentSoft,
    onTertiaryContainer = Color(0xFFB5F9F9),
    background = MayaBackground,
    onBackground = MayaText,
    surface = MayaSurface,
    onSurface = MayaText,
    surfaceVariant = MayaCard,
    onSurfaceVariant = MayaMuted,
    surfaceContainerLowest = MayaBackground,
    surfaceContainerLow = MayaSurface,
    surfaceContainer = MayaSurfaceElevated,
    surfaceContainerHigh = MayaCard,
    surfaceContainerHighest = Color(0xFF251A40),
    outline = MayaCardBorder,
    outlineVariant = Color(0xFF24183D),
    error = MayaError,
    onError = Color.White,
)

private val MayaLightColorScheme = lightColorScheme(
    primary = MayaLightPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7DCFF),
    onPrimaryContainer = Color(0xFF24075C),
    secondary = MayaLightSecondary,
    onSecondary = Color.White,
    secondaryContainer = MayaLightCard,
    onSecondaryContainer = MayaLightText,
    tertiary = MayaLightAccent,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFF7F7),
    onTertiaryContainer = Color(0xFF003639),
    background = MayaLightBackground,
    onBackground = MayaLightText,
    surface = MayaLightSurface,
    onSurface = MayaLightText,
    surfaceVariant = MayaLightCard,
    onSurfaceVariant = MayaLightMuted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = MayaLightBackground,
    surfaceContainer = MayaLightCard,
    surfaceContainerHigh = Color(0xFFE6DEF5),
    surfaceContainerHighest = Color(0xFFDDD2F0),
    outline = MayaLightBorder,
    outlineVariant = Color(0xFFE6DCF5),
    error = Color(0xFFD6285A),
    onError = Color.White,
)

val MayaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Immutable
data class MayaExtendedColors(
    val isDark: Boolean,
    val cardBorder: Color,
    val subtleText: Color,
    val glowPrimary: Color,
    val glowAccent: Color,
    val success: Color,
    val warning: Color,
)

val LocalMayaColors = staticCompositionLocalOf {
    MayaExtendedColors(
        isDark = true,
        cardBorder = MayaCardBorder,
        subtleText = MayaSubtle,
        glowPrimary = MayaGlowViolet,
        glowAccent = MayaGlowCyan,
        success = MayaSuccess,
        warning = MayaWarning,
    )
}

@Composable
fun MayaTheme(
    themeMode: String = "DARK", // "DARK", "LIGHT", "SYSTEM"
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        "LIGHT" -> false
        "SYSTEM" -> isSystemInDarkTheme()
        else -> true
    }

    val colorScheme = if (darkTheme) MayaDarkColorScheme else MayaLightColorScheme
    val extendedColors = if (darkTheme) {
        MayaExtendedColors(
            isDark = true,
            cardBorder = MayaCardBorder,
            subtleText = MayaSubtle,
            glowPrimary = MayaGlowViolet,
            glowAccent = MayaGlowCyan,
            success = MayaSuccess,
            warning = MayaWarning,
        )
    } else {
        MayaExtendedColors(
            isDark = false,
            cardBorder = MayaLightBorder,
            subtleText = MayaLightMuted,
            glowPrimary = MayaPrimary.copy(alpha = 0.25f),
            glowAccent = MayaLightAccent.copy(alpha = 0.2f),
            success = Color(0xFF0E9F6E),
            warning = Color(0xFFD97706),
        )
    }

    CompositionLocalProvider(LocalMayaColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MayaTypography,
            shapes = MayaShapes,
            content = content,
        )
    }
}
