package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ObsidianCivicColorScheme = darkColorScheme(
    primary = Color(0xFFF1F5F9),
    onPrimary = Color(0xFF090C10),
    primaryContainer = RadarSurfaceElevated,
    onPrimaryContainer = RadarTextPrimary,
    secondary = Color(0xFF94A3B8),
    onSecondary = Color(0xFF090C10),
    secondaryContainer = RadarSurfaceCard,
    onSecondaryContainer = RadarTextPrimary,
    tertiary = Color(0xFF38BDF8),
    onTertiary = Color(0xFF090C10),
    background = RadarBackground,
    onBackground = RadarTextPrimary,
    surface = RadarSurface,
    onSurface = RadarTextPrimary,
    surfaceVariant = RadarSurfaceElevated,
    onSurfaceVariant = RadarTextSecondary,
    outline = RadarSurfaceBorder,
    outlineVariant = RadarSurfaceBorderSubtle,
    error = EventAccidentColor,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ObsidianCivicColorScheme,
        typography = Typography,
        content = content
    )
}
