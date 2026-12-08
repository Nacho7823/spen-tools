package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = InkLight,
    onPrimary = GraphiteBg,
    primaryContainer = GraphiteSurfaceHigh,
    onPrimaryContainer = TextPrimaryDark,
    secondary = ElectricCyan,
    onSecondary = GraphiteBg,
    secondaryContainer = CyanContainerDark,
    onSecondaryContainer = OnCyanContainerDark,
    tertiary = EmeraldActive,
    onTertiary = GraphiteBg,
    background = GraphiteBg,
    onBackground = TextPrimaryDark,
    surface = GraphiteSurface,
    onSurface = TextPrimaryDark,
    surfaceVariant = GraphiteSurfaceHigh,
    onSurfaceVariant = TextSecondaryDark,
    outline = GraphiteBorder,
    error = CoralAlert,
    onError = Color.White,
)

private val LightColorScheme = lightColorScheme(
    primary = InkDark,
    onPrimary = Color.White,
    primaryContainer = LightSurfaceHigh,
    onPrimaryContainer = TextPrimaryLight,
    secondary = DeepCyan,
    onSecondary = Color.White,
    secondaryContainer = LightCyanContainer,
    onSecondaryContainer = LightOnCyanContainer,
    tertiary = EmeraldActive,
    onTertiary = Color.White,
    background = LightBg,
    onBackground = TextPrimaryLight,
    surface = LightSurface,
    onSurface = TextPrimaryLight,
    surfaceVariant = LightSurfaceHigh,
    onSurfaceVariant = TextSecondaryLight,
    outline = LightBorder,
    error = CoralAlert,
    onError = Color.White,
)

@Composable
fun SPenRadialTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = SPenTypography,
        content = content,
    )
}
