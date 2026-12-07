package com.ecosnap.app.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = EcoColors.PrimaryGreen,
    onPrimary = Color.White,
    primaryContainer = EcoColors.SoftGreenBg,
    onPrimaryContainer = EcoColors.PrimaryDarkGreen,
    secondary = EcoColors.TealAccent,
    onSecondary = Color.White,
    secondaryContainer = EcoColors.TealBg,
    background = EcoColors.SoftGreenSurface,
    onBackground = EcoColors.TextPrimary,
    surface = EcoColors.CardWhite,
    onSurface = EcoColors.TextPrimary,
    surfaceVariant = Color(0xFFEEF2EC),
    onSurfaceVariant = EcoColors.TextSecondary,
    error = EcoColors.RedError,
    outline = EcoColors.BorderLight
)

private val DarkColors = darkColorScheme(
    primary = EcoColors.AccentGreen,
    onPrimary = Color(0xFF0A240B),
    primaryContainer = Color(0xFF1E3B20),
    onPrimaryContainer = EcoColors.SoftGreenBg,
    secondary = Color(0xFF4DB6AC),
    background = Color(0xFF111812),
    onBackground = Color(0xFFE8EFE8),
    surface = Color(0xFF19221A),
    onSurface = Color(0xFFE8EFE8),
    surfaceVariant = Color(0xFF233024),
    onSurfaceVariant = Color(0xFFB3C2B4),
    error = Color(0xFFEF5350)
)

@Composable
fun EcoSnapTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
