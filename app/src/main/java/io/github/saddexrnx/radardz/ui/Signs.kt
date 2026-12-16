package io.github.saddexrnx.radardz.ui

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.core.Danger
import io.github.saddexrnx.radardz.core.Day
import io.github.saddexrnx.radardz.core.ReportKind
import io.github.saddexrnx.radardz.core.UsefulKind

/** The signs of the app, drawn for it as lines on a 24 by 24 grid. The map uses the same ones. */
enum class Sign(val path: String) {
    FLAME("M12 3c1 3.5 5.5 5.6 5.5 10.6A5.5 5.5 0 0 1 12 19.5a5.5 5.5 0 0 1-5.5-5.7c0-2.3 1.2-3.8 2.4-5 .3 1.5 1 2.3 1.8 2.6C10.3 8.4 10.7 5.2 12 3z"),
    WATER("M12 3.5c3 3.8 5.5 6.7 5.5 10.2a5.5 5.5 0 0 1-11 0C6.5 10.2 9 7.3 12 3.5zM4.5 4.5l15 15"),
    POWER("M13 3L5.5 13.5H12L11 21l7.5-10.5H12L13 3z"),
    ROAD("M8 4L4.5 20M16 4l3.5 16M12 5v2.5M12 11v2.5M12 17v2.5"),
    WIND("M3 9h11a2.7 2.7 0 1 0-2.6-3.5M3 13h15.5a2.5 2.5 0 1 1-2.4 3.3M3 17h8a2 2 0 1 1-1.9 2.6"),
    QUAKE("M3 12h3.5l2-6 3.5 13 3-10 1.5 3H21"),
    BELL("M6.5 16.5V11a5.5 5.5 0 0 1 11 0v5.5l1.5 1.5H5l1.5-1.5zM10 20.5h4"),
    SEARCH("M4.5 11a6.5 6.5 0 1 0 13 0a6.5 6.5 0 1 0 -13 0zM16 16l4.5 4.5"),
    LAYERS("M12 4l8.5 4.5L12 13 3.5 8.5 12 4zM4 13l8 4.3L20 13"),
    LOCATE("M6.5 12a5.5 5.5 0 1 0 11 0a5.5 5.5 0 1 0 -11 0zM12 3v3.5M12 17.5V21M3 12h3.5M17.5 12H21"),
    MAP("M9 5L3.5 7.5v12L9 17l6 2.5 5.5-2.5V5L15 7.5 9 5zM9 5v12M15 7.5v12"),
    HOME("M4 11l8-7 8 7v8.5h-5.5V14h-5v5.5H4V11z"),
    PLUS("M12 5v14M5 12h14"),
    PHONE("M6 4h3.5l1.5 4-2 1.5a11 11 0 0 0 5 5l1.5-2 4 1.5V18a2 2 0 0 1-2 2A14 14 0 0 1 4 6a2 2 0 0 1 2-2z"),
    SHIELD("M12 3.5l7.5 2.7V12c0 4.5-3.2 7.3-7.5 8.8-4.3-1.5-7.5-4.3-7.5-8.8V6.2L12 3.5zM8.8 12l2.3 2.3 4.2-4.5"),
    CHECK("M5 12.5l4.5 4.5L19 7.5"),
    CLOSE("M6 6l12 12M18 6L6 18"),
    SHARE("M12 15V4M8 7.5L12 3.5l4 4M5 13v6.5h14V13"),
    CAMERA("M4 8h3.5L9 5.5h6L16.5 8H20v11H4V8zM8.5 13a3.5 3.5 0 1 0 7 0a3.5 3.5 0 1 0 -7 0z"),
    PIN("M12 21c4-4.5 6.5-7.5 6.5-11a6.5 6.5 0 0 0-13 0c0 3.5 2.5 6.5 6.5 11zM9.7 10a2.3 2.3 0 1 0 4.6 0a2.3 2.3 0 1 0 -4.6 0z"),
    NEXT("M9 5l7 7-7 7"),
    CAR("M4 16v-4l2-5.5h12L20 12v4H4zM4 12h16M6.5 16v2.5M17.5 16v2.5"),
    FUEL("M5 20V5h9v15M4 20h11M5 11h9M14 9l3.5 2.5V17a1.5 1.5 0 0 0 3 0V9L17 6"),
    RAIN("M7 14.5a4 4 0 0 1 .5-8 5 5 0 0 1 9.3 1.5 3.3 3.3 0 0 1 .2 6.5M8.5 17.5L7.5 20M12.5 17.5l-1 2.5M16.5 17.5l-1 2.5"),
    MORE("M5.4 12a0.6 0.6 0 1 0 1.2 0a0.6 0.6 0 1 0 -1.2 0zM11.4 12a0.6 0.6 0 1 0 1.2 0a0.6 0.6 0 1 0 -1.2 0zM17.4 12a0.6 0.6 0 1 0 1.2 0a0.6 0.6 0 1 0 -1.2 0z"),
    SUN("M8 12a4 4 0 1 0 8 0a4 4 0 1 0 -8 0zM12 3v2M12 19v2M3 12h2M19 12h2M5.6 5.6l1.4 1.4M17 17l1.4 1.4M18.4 5.6L17 7M7 17l-1.4 1.4"),
    CLOUD("M7 18.5a4.5 4.5 0 0 1 .3-9 5.5 5.5 0 0 1 10.4 1.7 3.7 3.7 0 0 1-.2 7.3H7z"),
    STORM("M7 14.5a4 4 0 0 1 .5-8 5 5 0 0 1 9.3 1.5 3.3 3.3 0 0 1 .2 6.5M12.5 11.5l-3 4.5h4l-2.5 4.5"),
    SNOW("M12 3v18M4.2 7.5l15.6 9M19.8 7.5l-15.6 9M9.5 4.5L12 7l2.5-2.5M9.5 19.5L12 17l2.5 2.5"),
    HEAT("M10 14.2V5.5a2 2 0 1 1 4 0v8.7a4 4 0 1 1-4 0zM12 9v8"),
    DUST("M3 8h10a2.5 2.5 0 1 0-2.4-3.2M6 12h14M3 16h9M15 16h4M7 20h8"),
    GEAR("M9 12a3 3 0 1 0 6 0a3 3 0 1 0 -6 0zM12 3.5l1 2.6 2.2.9 2.5-1.2 1.5 1.5-1.2 2.5.9 2.2 2.6 1v0l-2.6 1-.9 2.2 1.2 2.5-1.5 1.5-2.5-1.2-2.2.9-1 2.6-1-2.6-2.2-.9-2.5 1.2-1.5-1.5 1.2-2.5-.9-2.2-2.6-1 2.6-1 .9-2.2L4.8 7.3l1.5-1.5 2.5 1.2 2.2-.9 1-2.6z"),
    CART("M3 5h2.5l2 10h10l2-7H6.2M7.7 19a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0zM14.7 19a1.3 1.3 0 1 0 2.6 0a1.3 1.3 0 1 0 -2.6 0z"),
    PRICE("M4 4.5h7.5l8.5 8.5-7 7L4.5 11.5 4 4.5zM7.3 8.5a1 1 0 1 0 2 0a1 1 0 1 0 -2 0z"),
    DAMAGE("M4 20V9l8-5 8 5v11M4 20h5l1.5-3L9 14.5l3-3-1-2.5M20 20h-6"),
    HOSPITAL("M5 4.5h14v15H5zM12 8.5v7M8.5 12h7"),
    PILL("M5.8 12.3l6.5-6.5a4 4 0 0 1 5.9 5.9l-6.5 6.5a4 4 0 0 1-5.9-5.9zM9 9l6 6"),
    TRUCK("M3 7h10v10H3zM13 10.5h4l3.5 3.5v3H13M6 17v1.8M17 17v1.8M5 4.5h6"),
    TRASH("M5 7h14M9.5 7V4.5h5V7M7 7l.8 12.5h8.4L17 7M10.5 10.5v5.5M13.5 10.5v5.5"),
    REFRESH("M19.5 12a7.5 7.5 0 1 1-2.3-5.4M19.5 4v4h-4"),
    FACTORY("M4 20V10l5 3.5V10l5 3.5V5h4l1.5 15H4zM8 16.8h1.5M13 16.8h1.5"),
    HEART("M12 19.500C6 15.200 3.800 12.200 3.800 9.300A4.300 4.300 0 0 1 12 7.600a4.300 4.300 0 0 1 8.200 1.700c0 2.900-2.200 5.900-8.200 10.200zM5 12.500h4l1.500-2.500 2.500 5 1.500-2.500H19"),
    DEAF("M8 9.500a4.500 4.500 0 0 1 9 0c0 3.500-3.500 3.800-3.500 6.800A2.700 2.700 0 0 1 8.500 18M10.500 10a2 2 0 0 1 4 0M4 4.500l16 16"),
    SCORPION("M9 14.500a3 3.500 0 1 0 6 0a3 3.500 0 1 0 -6 0zM12 11V8.500a3 3 0 0 1 6 0V10l-1.500 1M9 13l-3-1.500L5 8.500M15 13l3 1M9 16l-3 1.500M15 16l3 1.500M10 18l-1.500 2.500M14 18l1.500 2.500M5 8.500L3.500 7M5 8.500L6.500 7"),
    STAR("M12 4l2.4 5 5.5 .7-4 3.8 1 5.500-4.900-2.700L7.100 19l1-5.500-4-3.800 5.500-.7L12 4z"),
    GUARD("M12 3.500l7.500 2.700V12c0 4.500-3.200 7.300-7.500 8.800-4.300-1.500-7.500-4.300-7.500-8.800V6.200L12 3.500z"),
    CROSS("M9.500 4.500h5v5h5v5h-5v5h-5v-5h-5v-5h5z"),
    DROP("M12 3.500c3 3.800 5.500 6.700 5.500 10.200a5.500 5.500 0 0 1-11 0C6.500 10.200 9 7.300 12 3.500z"),
    ROUTE("M12 3.500l8.500 8.500-8.500 8.500L3.500 12 12 3.500zM9.500 15v-3.500h5M12.700 9.300l2.200 2.200-2.200 2.200"),
    BACK("M15 5l-7 7 7 7"),
    WORLD("M3.5 12a8.5 8.5 0 1 0 17 0a8.5 8.5 0 1 0 -17 0zM3.5 12h17M12 3.5c5 5 5 12 0 17M12 3.5c-5 5-5 12 0 17");

    private val thin by lazy { draw(1.8f) }
    private val bold by lazy { draw(2.3f) }
    fun image(strong: Boolean = false): ImageVector = if (strong) bold else thin

    private fun draw(width: Float) = ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
        pathData = addPathNodes(path), stroke = SolidColor(Color.White), strokeLineWidth = width,
        strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
    ).build()
}

@Composable
fun SignIcon(sign: Sign, size: Dp = 24.dp, color: Color = LocalContentColor.current, strong: Boolean = false, modifier: Modifier = Modifier) =
    Icon(sign.image(strong), null, modifier.size(size), color)

val Danger.sign: Sign
    get() = when (this) {
        Danger.HEAT -> Sign.HEAT
        Danger.WIND -> Sign.WIND
        Danger.RAIN -> Sign.RAIN
        Danger.STORM -> Sign.STORM
        Danger.SNOW -> Sign.SNOW
        Danger.DUST -> Sign.DUST
        Danger.FIRE_WEATHER -> Sign.FLAME
    }

val Day.sign: Sign
    get() = when {
        code >= 95 -> Sign.STORM
        code in 71..77 || code in 85..86 -> Sign.SNOW
        code in 51..82 -> Sign.RAIN
        gust >= 60 -> Sign.WIND
        code in 2..48 -> Sign.CLOUD
        else -> Sign.SUN
    }

val ReportKind.sign: Sign
    get() = when (this) {
        ReportKind.FIRE -> Sign.FLAME
        ReportKind.FLOOD -> Sign.RAIN
        ReportKind.WEATHER -> Sign.STORM
        ReportKind.ROAD -> Sign.ROAD
        ReportKind.ACCIDENT -> Sign.CAR
        ReportKind.WATER -> Sign.WATER
        ReportKind.ELECTRICITY -> Sign.POWER
        ReportKind.FUEL -> Sign.FUEL
        ReportKind.PRODUCT -> Sign.CART
        ReportKind.PRICE -> Sign.PRICE
        ReportKind.INFRASTRUCTURE -> Sign.DAMAGE
        ReportKind.OTHER -> Sign.MORE
    }

fun ReportKind.tone(): Tone = when (this) {
    ReportKind.FIRE, ReportKind.ACCIDENT -> Ink.ember
    ReportKind.FLOOD, ReportKind.WATER, ReportKind.WEATHER -> Ink.water
    ReportKind.ELECTRICITY, ReportKind.FUEL, ReportKind.PRICE -> Ink.gold
    ReportKind.ROAD, ReportKind.INFRASTRUCTURE -> Ink.violet
    ReportKind.PRODUCT, ReportKind.OTHER -> Ink.green
}

val UsefulKind.sign: Sign
    get() = when (this) {
        UsefulKind.HOSPITAL -> Sign.HOSPITAL
        UsefulKind.PHARMACY -> Sign.PILL
        UsefulKind.CLINIC -> Sign.CROSS
        UsefulKind.RESCUE -> Sign.TRUCK
        UsefulKind.POLICE -> Sign.STAR
        UsefulKind.GENDARMERIE -> Sign.GUARD
        UsefulKind.FUEL -> Sign.FUEL
        UsefulKind.BLOOD -> Sign.DROP
    }

fun UsefulKind.tone(): Tone = when (this) {
    UsefulKind.HOSPITAL, UsefulKind.RESCUE, UsefulKind.BLOOD -> Ink.ember
    UsefulKind.POLICE, UsefulKind.GENDARMERIE -> Ink.water
    UsefulKind.CLINIC -> Ink.violet
    UsefulKind.FUEL -> Ink.gold
    UsefulKind.PHARMACY -> Ink.green
}
