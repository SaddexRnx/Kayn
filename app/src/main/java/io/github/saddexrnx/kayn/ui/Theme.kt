package io.github.saddexrnx.kayn.ui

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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp
import io.github.saddexrnx.kayn.R
import io.github.saddexrnx.kayn.data.Shade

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

// Black or white. Colour is only for signs that mean something. "Green" tones are plain black and white.
private val NIGHT = Palette(
    dark = true,
    ground = Color.Black, panel = Color(0xFF111111), card = Color(0xFF202020), line = Color(0xFF343434),
    text = Color.White, soft = Color(0xFFB8B8B8),
    ember = Tone(Color(0xFFFF5233), Color(0xFF33130C)), gold = Tone(Color(0xFFFFC043), Color(0xFF33270C)),
    water = Tone(Color(0xFF6CC0FF), Color(0xFF0E2638)), violet = Tone(Color(0xFFC3A9FF), Color(0xFF261D3D)),
    green = Tone(Color.White, Color(0xFF2C2C2C)), onEmber = Color.Black,
    older = Color(0xFFFF8F3F), usual = Color(0xFF8E8E8E), halo = Color.Black,
)

private val DAY = Palette(
    dark = false,
    ground = Color(0xFFF4F4F4), panel = Color.White, card = Color(0xFFEDEDED), line = Color(0xFFDADADA),
    text = Color.Black, soft = Color(0xFF565656),
    ember = Tone(Color(0xFFD2310F), Color(0xFFFFE3DC)), gold = Tone(Color(0xFF8A5B00), Color(0xFFFFEFC9)),
    water = Tone(Color(0xFF0E6AA8), Color(0xFFDDEFFC)), violet = Tone(Color(0xFF6645BE), Color(0xFFEAE2FC)),
    green = Tone(Color.Black, Color(0xFFDEDEDE)), onEmber = Color.White,
    older = Color(0xFFB85F0A), usual = Color(0xFF757575), halo = Color.White,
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
fun KaynTheme(shade: Shade, big: Boolean = false, content: @Composable () -> Unit) {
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
        val d = LocalDensity.current
        CompositionLocalProvider(
            LocalContentColor provides p.text,
            LocalDensity provides if (big) Density(d.density, d.fontScale * 1.2f) else d,
            content = content,
        )
    }
}
