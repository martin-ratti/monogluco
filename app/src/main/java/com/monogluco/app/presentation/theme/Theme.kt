package com.monogluco.app.presentation.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColorScheme = lightColorScheme(
    primary = MonkeyBrown,
    onPrimary = Color.White,
    primaryContainer = BananaAmberLight,
    onPrimaryContainer = MonkeyBrownDark,
    secondary = SafeGreen,
    onSecondary = Color.White,
    secondaryContainer = SafeGreenContainer,
    onSecondaryContainer = Color(0xFF0E4429),
    tertiary = BananaAmber,
    onTertiary = Color.White,
    background = WarmBackground,
    onBackground = Color(0xFF231A12),
    surface = WarmSurface,
    onSurface = Color(0xFF231A12),
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = Color(0xFF5D4D3F),
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedContainer,
    onErrorContainer = Color(0xFF6B1010)
)

private val DarkColorScheme = darkColorScheme(
    primary = MonkeyCream,
    onPrimary = MonkeyBrownDark,
    primaryContainer = Color(0xFF4D321B),
    onPrimaryContainer = MonkeyCream,
    secondary = Color(0xFF7ADBA5),
    onSecondary = Color(0xFF0B3A21),
    secondaryContainer = Color(0xFF194B30),
    onSecondaryContainer = Color(0xFFDDF5E8),
    tertiary = BananaAmber,
    onTertiary = Color(0xFF2A1900),
    background = DarkBackground,
    onBackground = Color(0xFFF6EFE7),
    surface = DarkSurface,
    onSurface = Color(0xFFF6EFE7),
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = Color(0xFFD4C5B6),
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
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = MonoGlucoTypography,
        content = content
    )
}
