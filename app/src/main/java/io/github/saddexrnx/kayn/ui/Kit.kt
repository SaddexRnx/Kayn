package io.github.saddexrnx.kayn.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.kayn.KaynState
import io.github.saddexrnx.kayn.core.LatLng
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

/** The surface under every button: it gives way a little under the finger. */
@Composable
fun Press(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(18.dp),
    color: Color = Color.Transparent,
    content: Color = Ink.text,
    label: String? = null,
    selected: Boolean? = null,
    enabled: Boolean = true,
    align: Alignment = Alignment.Center,
    inner: @Composable BoxScope.() -> Unit,
) {
    val touch = remember { MutableInteractionSource() }
    val pressed by touch.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) .965f else 1f, tween(if (pressed) 70 else 180), label = "press")
    Box(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; alpha = if (enabled) 1f else .45f }
            .clip(shape).background(color)
            .clickable(touch, ripple(), enabled, role = Role.Button, onClick = onClick)
            .semantics {
                if (label != null) contentDescription = label
                if (selected != null) this.selected = selected
            },
        contentAlignment = align,
    ) { CompositionLocalProvider(LocalContentColor provides content) { inner() } }
}

@Composable
fun RoundButton(sign: Sign, label: String, color: Color = Ink.panel, floating: Boolean = true, size: Dp = 50.dp, onClick: () -> Unit) =
    Press(
        onClick, (if (floating) Modifier.shadow(10.dp, CircleShape) else Modifier).size(size),
        CircleShape, color, label = label,
    ) { SignIcon(sign, 23.dp, modifier = Modifier.turned(sign)) }

/** "Back" and "next" point the other way in Arabic. */
@Composable
fun Modifier.turned(sign: Sign): Modifier =
    if ((sign == Sign.BACK || sign == Sign.NEXT) && LocalLayoutDirection.current == LayoutDirection.Rtl) graphicsLayer { scaleX = -1f } else this

@Composable
fun MainButton(
    text: String, sign: Sign? = null, modifier: Modifier = Modifier, color: Color = Ink.text, content: Color = Ink.panel,
    enabled: Boolean = true, onClick: () -> Unit,
) = Press(onClick, modifier.heightIn(min = 54.dp), RoundedCornerShape(18.dp), color, content, enabled = enabled) {
    Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
        if (sign != null) SignIcon(sign, 22.dp, strong = true)
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun QuietButton(text: String, sign: Sign? = null, modifier: Modifier = Modifier, onClick: () -> Unit) =
    MainButton(text, sign, modifier, Ink.card, Ink.text, onClick = onClick)

/** A sign in a soft square of its own colour. */
@Composable
fun SignTile(sign: Sign, tone: Tone, size: Dp = 46.dp) =
    Box(Modifier.size(size).clip(RoundedCornerShape(size * .33f)).background(tone.under), Alignment.Center) {
        SignIcon(sign, size * .52f, tone.on)
    }

@Composable
fun Card(modifier: Modifier = Modifier, color: Color = Ink.panel, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp)).background(color).padding(18.dp), content = content)

@Composable
fun NewsRow(sign: Sign, tone: Tone, title: String, note: String, modifier: Modifier = Modifier, end: String? = null, line: Boolean = true, onClick: () -> Unit) =
    Press(onClick, modifier.fillMaxWidth(), RoundedCornerShape(14.dp)) {
        Column {
            Row(Modifier.padding(vertical = 13.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
                SignTile(sign, tone)
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(title.capital(), style = MaterialTheme.typography.titleMedium)
                    Text(note.capital(), style = MaterialTheme.typography.bodySmall, color = Ink.soft)
                }
                if (end != null) Text(end, style = MaterialTheme.typography.labelMedium)
            }
            if (line) Line()
        }
    }

@Composable
fun Line() = Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.line))

@Composable
fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)

@Composable
fun PageTitle(text: String, note: String? = null, modifier: Modifier = Modifier) = Column(modifier) {
    Text(text, Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineLarge)
    if (note != null) Text(note, Modifier.padding(top = 4.dp), style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
}

@Composable
fun Note(text: String, modifier: Modifier = Modifier, color: Color = Ink.soft) =
    Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = color)

/** One of a few choices. */
@Composable
fun Choice(text: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) = Press(
    onClick, modifier.heightIn(min = 46.dp), RoundedCornerShape(16.dp),
    if (selected) Ink.text else Ink.card, if (selected) Ink.panel else Ink.text, selected = selected,
) { Text(text, Modifier.padding(horizontal = 16.dp, vertical = 10.dp), style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis) }

/** Five small bars, filled up to [level]. */
@Composable
fun Meter(level: Int, modifier: Modifier = Modifier) = Row(modifier, Arrangement.spacedBy(4.dp)) {
    for (i in 1..5) {
        val full = when (level) { 1 -> Ink.green.on; 2, 3 -> Ink.gold.on; else -> Ink.ember.on }
        Box(Modifier.width(24.dp).height(8.dp).clip(CircleShape).background(if (i <= level) full else Ink.line))
    }
}

/** A grey shape in place of text that is still on its way. */
@Composable
fun Waiting(width: Dp, height: Dp, modifier: Modifier = Modifier) {
    val glow by rememberInfiniteTransition(label = "waiting")
        .animateFloat(.45f, 1f, infiniteRepeatable(tween(800), RepeatMode.Reverse), label = "glow")
    Box(modifier.width(width).height(height).graphicsLayer { alpha = glow }.clip(RoundedCornerShape(height / 3)).background(Ink.line))
}

/** Turns round and round, for as long as something is loading. */
@Composable
fun Modifier.turning(): Modifier {
    val turn by rememberInfiniteTransition(label = "turning").animateFloat(0f, 360f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "turn")
    return graphicsLayer { rotationZ = turn }
}

/** The sign of Kayn: the last letter of كاين as a pin and a shield, with a dot where it happens. */
@Composable
fun Mark(size: Dp, color: Color = Ink.text, dot: Color = Ink.ember.on) = Canvas(Modifier.size(size)) {
    val u = this.size.minDimension / 100
    val letter = Path().apply {
        moveTo(22 * u, 15 * u); lineTo(22 * u, 38 * u)
        cubicTo(22 * u, 56 * u, 38 * u, 67 * u, 50 * u, 79 * u)
        cubicTo(62 * u, 67 * u, 78 * u, 56 * u, 78 * u, 38 * u); lineTo(78 * u, 15 * u)
    }
    drawPath(letter, color, style = Stroke(15 * u, join = StrokeJoin.Miter))
    drawCircle(dot, 10.5f * u, Offset(50 * u, 34 * u))
}

/** Says how old the news is and when the next look is. Only this line is drawn again each second. */
@Composable
fun LiveLine(state: KaynState, s: Strings, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) { while (true) { delay(1000); now = System.currentTimeMillis() } }
    val last = state.liveAt
    val age = last?.let { ((now - it) / 1000).coerceAtLeast(0) }
    val next = ((state.nextAt - now) / 1000).coerceAtLeast(0)
    val text = when {
        state.offline && age != null -> s.offlineSince(age)
        state.offline -> s.noNetwork
        age == null || next == 0L -> s.updating
        else -> s.live(age, "%d:%02d".format(Locale.ROOT, next / 60, next % 60))
    }
    Row(
        modifier.clip(CircleShape).background(Ink.palette.halo.copy(alpha = .82f)).padding(horizontal = 12.dp, vertical = 5.dp).clearAndSetSemantics { },
        Arrangement.spacedBy(7.dp), Alignment.CenterVertically,
    ) {
        Box(Modifier.size(7.dp).background(if (state.offline) Ink.gold.on else Ink.ember.on, CircleShape))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Ink.text, maxLines = 1)
    }
}

@Composable
fun Grabber() = Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), Alignment.Center) {
    Box(Modifier.width(40.dp).height(5.dp).clip(CircleShape).background(Ink.line))
}

@Composable
fun Gap(size: Dp) = Spacer(Modifier.size(size))

fun String.capital() = replaceFirstChar { it.titlecase(Locale.getDefault()) }

/** "16 Dec, 13:49" in the phone's own time zone and 12 or 24 hour habit. */
fun clock(context: Context, time: Long, s: Strings): String = format(
    context, time, s, if (DateFormat.is24HourFormat(context)) "dMMMHHmm" else "dMMMhhmma",
)

/** Only the hour when it is today. */
fun shortClock(context: Context, time: Long, now: Long, s: Strings): String {
    val sameDay = SimpleDateFormat("yyyyMMdd", Locale.ROOT).let { it.format(Date(time)) == it.format(Date(now)) }
    return if (sameDay) format(context, time, s, if (DateFormat.is24HourFormat(context)) "HHmm" else "hhmma") else clock(context, time, s)
}

private fun format(context: Context, time: Long, s: Strings, skeleton: String): String =
    SimpleDateFormat(DateFormat.getBestDateTimePattern(s.language.locale, skeleton), s.language.locale).format(Date(time))

/** "Thu" for "2026-12-17". */
fun weekday(date: String, s: Strings): String = runCatching {
    SimpleDateFormat("EEE", s.language.locale).format(SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(date)!!)
}.getOrDefault(date)

/** False when no app on the phone can open it. */
fun Context.open(intent: Intent): Boolean =
    try { startActivity(intent); true } catch (_: ActivityNotFoundException) { false }

/** Opens the dialer with the number filled in. The user still presses the call button. */
fun Context.dial(number: String) { open(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number"))) }

private fun LatLng.text() = "%.5f,%.5f".format(Locale.ROOT, lat, lng)
fun LatLng.link() = "https://www.google.com/maps/search/?api=1&query=${text()}"
fun Context.openMap(p: LatLng) = open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${p.text()}?q=${p.text()}")))
/** The way there, in whatever map app the phone has. */
fun Context.route(to: LatLng) =
    open(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/maps/dir/?api=1&destination=${to.text()}")))

fun Context.shareText(text: String, photo: Uri? = null) {
    val send = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, text)
    if (photo == null) send.type = "text/plain"
    else send.setType("image/*").putExtra(Intent.EXTRA_STREAM, photo).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .apply { clipData = ClipData.newRawUri(null, photo) }
    open(Intent.createChooser(send, null))
}
