package com.monogluco.app.presentation.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

val LocalIsDarkTheme = compositionLocalOf { false }

data class SemanticStatusColors(
    val container: Color,
    val content: Color,
    val accent: Color
)

@Composable
fun safeStatusColors(): SemanticStatusColors = if (LocalIsDarkTheme.current) {
    SemanticStatusColors(
        container = Color(0xFF134E3A),
        content = Color(0xFFD1FAE5),
        accent = Color(0xFF6EE7B7)
    )
} else {
    SemanticStatusColors(
        container = SafeGreenContainer,
        content = Color(0xFF065F46),
        accent = SafeGreen
    )
}

@Composable
fun warningStatusColors(): SemanticStatusColors = if (LocalIsDarkTheme.current) {
    SemanticStatusColors(
        container = Color(0xFF422C12),
        content = Color(0xFFFFE4B5),
        accent = Color(0xFFFFB74D)
    )
} else {
    SemanticStatusColors(
        container = WarningAmberContainer,
        content = Color(0xFF5A3700),
        accent = WarningAmber
    )
}

@Composable
fun dangerStatusColors(): SemanticStatusColors = if (LocalIsDarkTheme.current) {
    SemanticStatusColors(
        container = Color(0xFF4F191E),
        content = Color(0xFFFFDAD6),
        accent = Color(0xFFFF8A80)
    )
} else {
    SemanticStatusColors(
        container = DangerRedContainer,
        content = Color(0xFF7F1D1D),
        accent = DangerRed
    )
}

@Composable
fun highDoseStatusColors(): SemanticStatusColors = if (LocalIsDarkTheme.current) {
    SemanticStatusColors(
        container = Color(0xFF5C1535),
        content = Color(0xFFFFD8E6),
        accent = RoseBright
    )
} else {
    SemanticStatusColors(
        container = DoseRoseContainer,
        content = RosePrimaryDark,
        accent = DoseRose
    )
}

private val LightColorScheme = lightColorScheme(
    primary = RosePrimary,
    onPrimary = Color.White,
    primaryContainer = SakuraContainer,
    onPrimaryContainer = RosePrimaryDark,
    secondary = SafeGreen,
    onSecondary = Color.White,
    secondaryContainer = SafeGreenContainer,
    onSecondaryContainer = Color(0xFF065F46),
    tertiary = RoseBright,
    onTertiary = Color.White,
    tertiaryContainer = SakuraHighlight,
    onTertiaryContainer = RosePrimaryDark,
    background = BlushBackground,
    onBackground = RoseTextPrimary,
    surface = BlushSurface,
    onSurface = RoseTextPrimary,
    surfaceVariant = BlushSurfaceVariant,
    onSurfaceVariant = RoseTextSecondary,
    outline = RoseOutline,
    outlineVariant = RoseOutline.copy(alpha = 0.6f),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColorScheme = darkColorScheme(
    primary = RoseBright,
    onPrimary = Color(0xFF4A0724),
    primaryContainer = Color(0xFF5C1535),
    onPrimaryContainer = Color(0xFFFFD8E6),
    secondary = Color(0xFF6EE7B7),
    onSecondary = Color(0xFF064E3B),
    secondaryContainer = Color(0xFF134E3A),
    onSecondaryContainer = Color(0xFFD1FAE5),
    tertiary = RoseSoft,
    onTertiary = Color(0xFF4A0724),
    background = DarkBackground,
    onBackground = Color(0xFFFCEEF3),
    surface = DarkSurface,
    onSurface = Color(0xFFFCEEF3),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD8B8C7),
    outline = DarkOutline,
    outlineVariant = DarkOutline.copy(alpha = 0.55f),
    error = Color(0xFFFF8A8A),
    onError = Color(0xFF590D0D),
    errorContainer = Color(0xFF5B1B1B),
    onErrorContainer = Color(0xFFFFDAD6)
)

@Composable
fun MonoGlucoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkTheme
            controller.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalIsDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
            typography = MonoGlucoTypography,
            content = content
        )
    }
}
