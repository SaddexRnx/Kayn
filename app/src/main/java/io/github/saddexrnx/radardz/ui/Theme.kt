package io.github.saddexrnx.radardz.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import io.github.saddexrnx.radardz.R
import io.github.saddexrnx.radardz.data.Shade

/** A colour with the quiet background that goes under it. */
data class Tone(val on: Color, val under: Color)

class Palette(
    val dark: Boolean,
    val ground: Color, val panel: Color, val card: Color, val line: Color,
    val text: Color, val soft: Color,
    val ember: Tone, val gold: Tone, val water: Tone, val violet: Tone, val green: Tone,
    /** Text on a button filled with ember. */
    val onEmber: Color,
    val older: Color, val usual: Color, val halo: Color,
)

private val NIGHT = Palette(
    dark = true,
    ground = Color(0xFF0A1412), panel = Color(0xFF101C19), card = Color(0xFF182823), line = Color(0xFF264037),
    text = Color(0xFFF4F1E8), soft = Color(0xFFA9B8B0),
    ember = Tone(Color(0xFFFF6A3D), Color(0xFF3A1D14)), gold = Tone(Color(0xFFF2B84B), Color(0xFF352A13)),
    water = Tone(Color(0xFF6CBCEB), Color(0xFF122B38)), violet = Tone(Color(0xFFBDA4F5), Color(0xFF272040)),
    green = Tone(Color(0xFF5CCB92), Color(0xFF14352A)), onEmber = Color(0xFF1C0A04),
    older = Color(0xFFF28A3C), usual = Color(0xFF8FA39A), halo = Color(0xFF0A1412),
)

private val DAY = Palette(
    dark = false,
    ground = Color(0xFFF5F2EA), panel = Color(0xFFFFFEFA), card = Color(0xFFEAE5D8), line = Color(0xFFDFDACB),
    text = Color(0xFF14211D), soft = Color(0xFF52615B),
    ember = Tone(Color(0xFFC93A14), Color(0xFFFBE1D6)), gold = Tone(Color(0xFF855800), Color(0xFFF8E8C4)),
    water = Tone(Color(0xFF1C6E9E), Color(0xFFD9EBF5)), violet = Tone(Color(0xFF6A4BB8), Color(0xFFE8E0F8)),
    green = Tone(Color(0xFF17714A), Color(0xFFD6EFE1)), onEmber = Color.White,
    older = Color(0xFFB8620E), usual = Color(0xFF6F7F78), halo = Color(0xFFFFFEFA),
)

/** The colours in use. Anything that reads them is drawn again when the look changes. */
object Ink {
    var palette by mutableStateOf(NIGHT)
        internal set
    val dark get() = palette.dark
    val ground get() = palette.ground
    val panel get() = palette.panel
    val card get() = palette.card
    val line get() = palette.line
    val text get() = palette.text
    val soft get() = palette.soft
    val ember get() = palette.ember
    val gold get() = palette.gold
    val water get() = palette.water
    val violet get() = palette.violet
    val green get() = palette.green
    val onEmber get() = palette.onEmber
}

/** Readex Pro has Arabic and Latin letters of one family (SIL Open Font License, see assets/licenses). */
private val readex = FontFamily(
    Font(R.font.readex_regular, FontWeight.Normal),
    Font(R.font.readex_medium, FontWeight.Medium),
    Font(R.font.readex_semibold, FontWeight.SemiBold),
    Font(R.font.readex_bold, FontWeight.Bold),
)

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = readex, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

private val type = Typography(
    headlineLarge = style(29, 37, FontWeight.SemiBold),
    headlineMedium = style(25, 32, FontWeight.SemiBold),
    titleLarge = style(19, 26, FontWeight.SemiBold),
    titleMedium = style(16, 23, FontWeight.SemiBold),
    bodyLarge = style(16, 24),
    bodyMedium = style(14, 21),
    bodySmall = style(13, 19),
    labelLarge = style(16, 22, FontWeight.SemiBold),
    labelMedium = style(14, 20, FontWeight.Medium),
    labelSmall = style(12, 16),
)

@Composable
fun RadarTheme(shade: Shade, content: @Composable () -> Unit) {
    val dark = when (shade) {
        Shade.AUTO -> isSystemInDarkTheme()
        Shade.DARK -> true
        Shade.LIGHT -> false
    }
    val p = if (dark) NIGHT else DAY
    if (Ink.palette !== p) Ink.palette = p
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = p.ember.on, onPrimary = p.onEmber, secondary = p.water.on, background = p.ground, onBackground = p.text,
        surface = p.panel, onSurface = p.text, surfaceVariant = p.card, onSurfaceVariant = p.soft,
        surfaceContainer = p.panel, surfaceContainerLow = p.panel, surfaceContainerHigh = p.card, surfaceContainerHighest = p.card,
        outline = p.line, outlineVariant = p.line, error = p.ember.on,
    )
    MaterialTheme(colorScheme = scheme, typography = type) {
        // Without this, text outside a button or a card is black, also at night.
        CompositionLocalProvider(LocalContentColor provides p.text, content = content)
    }
}
