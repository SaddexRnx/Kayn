package io.github.saddexrnx.radardz.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Ink {
    val night = Color(0xFF090C10)
    val panel = Color(0xFF0F141C)
    val raised = Color(0xFF1C2431)
    val line = Color(0xFF2B384C)
    val text = Color(0xFFF1F5F9)
    val soft = Color(0xFFA9B6C8)
    val blue = Color(0xFF38BDF8)
    val fresh = Color(0xFFFF4D30)
    val older = Color(0xFFFB8C00)
    val oldest = Color(0xFFFFC04D)
    val usual = Color(0xFF8A97AA)
    val quake = Color(0xFFC79BFF)
    val report = Color(0xFF4ADE80)
    val call = Color(0xFFD92D20)
}

private val colors = darkColorScheme(
    primary = Ink.text,
    onPrimary = Ink.night,
    primaryContainer = Ink.raised,
    onPrimaryContainer = Ink.text,
    secondary = Ink.blue,
    onSecondary = Ink.night,
    secondaryContainer = Ink.raised,
    onSecondaryContainer = Ink.text,
    background = Ink.night,
    onBackground = Ink.text,
    surface = Ink.panel,
    onSurface = Ink.text,
    surfaceVariant = Ink.raised,
    onSurfaceVariant = Ink.soft,
    surfaceContainer = Ink.panel,
    surfaceContainerLow = Ink.panel,
    surfaceContainerHigh = Ink.raised,
    outline = Ink.line,
    outlineVariant = Ink.line,
    error = Ink.fresh,
)

private val type = Typography(
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 17.sp, lineHeight = 24.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 21.sp),
    labelLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 20.sp),
    labelMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    labelSmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp),
)

@Composable
fun RadarTheme(content: @Composable () -> Unit) =
    MaterialTheme(colorScheme = colors, typography = type, content = content)
