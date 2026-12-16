package io.github.saddexrnx.radardz.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.PlacedQuake
import io.github.saddexrnx.radardz.core.PlacedSpot
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.WilayaWeather
import io.github.saddexrnx.radardz.data.Layer
import kotlin.math.roundToInt

/** The one line that matters. It never says "all clear", only what was or wasn't seen. */
fun headline(state: RadarState, s: Strings): String = when {
    state.firesAt == null -> if (state.loading) s.t("Looking for fires", "Recherche des feux", "البحث عن الحرائق") else s.neverLoaded
    state.nothingPassed -> s.noPass(state.hours)
    state.fires.isEmpty() -> s.noFires
    else -> s.possibleFires(state.fires.size)
}

/** The panel over the map: the headline, one tile for each kind of news, and the news itself. */
@Composable
fun HomeSheet(
    state: RadarState, s: Strings, focus: Layer?,
    onFocus: (Layer) -> Unit, onPeek: (Dp) -> Unit, onUpdate: () -> Unit, onHours: (Int) -> Unit, onSelect: (Pick) -> Unit,
) {
    val density = LocalDensity.current
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(.9f).padding(horizontal = 20.dp)) {
        item("head") {
            Column(Modifier.onSizeChanged { with(density) { onPeek(it.height.toDp() + 84.dp) } }) {
                Grabber()
                Head(state, s, onUpdate)
                Gap(14.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val known = state.firesAt != null && !state.nothingPassed
                    Tile(Sign.FLAME, Ink.ember, state.fires.size.takeIf { known }, s.t("Fires", "Feux", "حرائق"), state.loading, focus, Layer.FIRES, onFocus)
                    Tile(Sign.WIND, Ink.gold, state.weather?.let { state.warned.size }, s.t("Weather", "Météo", "طقس"), state.loading, focus, Layer.WEATHER, onFocus)
                    Tile(Sign.QUAKE, Ink.violet, state.quakes?.size, s.t("Quakes", "Séismes", "زلازل"), state.loading, focus, Layer.QUAKES, onFocus)
                    Tile(Sign.PIN, Ink.green, state.reports.size, s.t("Mine", "Les miens", "بلاغاتي"), false, focus, Layer.REPORTS, onFocus)
                }
                Gap(4.dp)
            }
        }
        val few = if (focus == null) 3 else Int.MAX_VALUE
        if (focus == null || focus == Layer.FIRES) {
            if (focus == Layer.FIRES) item("hours") {
                Row(Modifier.padding(top = 10.dp, bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
                    for (h in listOf(6, 12, 24)) Choice(s.lastHours(h), state.hours == h) { onHours(h) }
                }
            }
            if (state.firesAt != null && state.fires.isEmpty()) item("nofire") { Note(s.noFiresNote, Modifier.padding(vertical = 12.dp)) }
            fires(state.fires.take(few), state, s, onSelect)
            more(state.fires.size - few, "fires", s) { onFocus(Layer.FIRES) }
        }
        if (focus == null || focus == Layer.WEATHER) {
            section("weather", s.t("Weather today", "Météo du jour", "طقس اليوم"), if (state.weather != null && state.warned.isEmpty()) s.t("Nothing unusual in the forecast.", "Rien d'inhabituel dans les prévisions.", "لا شيء غير عادي في التوقعات.") else null)
            items(state.warned.take(few), { "w${it.wilaya.code}" }) { WeatherRow(it, s) { onSelect(Pick.Sky(it)) } }
            more(state.warned.size - few, "weather", s) { onFocus(Layer.WEATHER) }
        }
        if (focus == null || focus == Layer.QUAKES) {
            val list = state.quakes.orEmpty()
            section("quakes", s.t("Earthquakes, last 7 days", "Séismes, 7 derniers jours", "الزلازل، آخر 7 أيام"), if (state.quakes?.isEmpty() == true) s.t("None recorded.", "Aucun enregistré.", "لم يُسجّل أي زلزال.") else null)
            items(list.take(few), { "q" + it.quake.id }) { QuakeRow(it, state, s) { onSelect(Pick.Tremor(it)) } }
            more(list.size - few, "quakes", s) { onFocus(Layer.QUAKES) }
        }
        if (focus == Layer.REPORTS || focus == null && state.reports.isNotEmpty()) {
            section("reports", s.t("My reports", "Mes signalements", "بلاغاتي"), if (state.reports.isEmpty()) s.t("What you report is kept here.", "Vos signalements sont gardés ici.", "تُحفظ بلاغاتك هنا.") else null)
            items(state.reports.take(few), { "r${it.id}" }) { ReportRow(it, state, s) { onSelect(Pick.Mine(it)) } }
        }
        item("end") { Gap(24.dp) }
    }
}

@Composable
private fun Head(state: RadarState, s: Strings, onUpdate: () -> Unit) {
    val context = LocalContext.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
            Text(headline(state, s), Modifier.semantics { heading() }, style = MaterialTheme.typography.headlineMedium)
            val seen = state.newestData
            when {
                state.failed -> Note(s.noNetwork, color = Ink.gold.on)
                seen != null -> {
                    val at = shortClock(context, seen, state.now, s)
                    Note(
                        if (state.fires.isEmpty()) s.satelliteDataUntil(at)
                        else s.t("Seen by satellite, last at $at. Not checked on the ground.", "Vus par satellite, dernier à $at. Non vérifiés sur place.", "رصدتها الأقمار الصناعية، آخرها $at. لم تُؤكد ميدانيًا."),
                    )
                }
                state.loading -> Waiting(210.dp, 15.dp, Modifier.padding(vertical = 3.dp))
                else -> Note(s.t("NASA hasn't answered yet.", "La NASA n'a pas encore répondu.", "لم تُجب ناسا بعد."))
            }
        }
        val spin = androidx.compose.animation.core.rememberInfiniteTransition(label = "update")
        val turn by spin.run {
            animateFloat(0f, 360f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
        }
        Press(onUpdate, Modifier.size(46.dp), RoundedCornerShape(23.dp), Ink.card, label = s.update, enabled = !state.loading) {
            SignIcon(Sign.REFRESH, 21.dp, modifier = if (state.loading) Modifier.graphicsLayer { rotationZ = turn } else Modifier)
        }
    }
}

@Composable
private fun RowScope.Tile(sign: Sign, tone: Tone, count: Int?, name: String, loading: Boolean, focus: Layer?, layer: Layer, onFocus: (Layer) -> Unit) {
    val on = focus == layer
    val fade by animateFloatAsState(if (focus == null || on) 1f else .55f, label = "tile")
    Press(
        { onFocus(layer) }, Modifier.weight(1f).heightIn(min = 92.dp).graphicsLayer { alpha = fade }, RoundedCornerShape(20.dp),
        if (on) tone.under else Ink.card, selected = on,
    ) {
        Column(Modifier.padding(vertical = 11.dp), Arrangement.spacedBy(5.dp), Alignment.CenterHorizontally) {
            SignIcon(sign, 24.dp, tone.on, strong = true)
            if (count == null && loading) Waiting(22.dp, 18.dp, Modifier.padding(vertical = 2.dp))
            else Text(count?.toString() ?: "–", style = MaterialTheme.typography.titleLarge.copy(lineHeight = MaterialTheme.typography.titleMedium.lineHeight))
            Text(name, style = MaterialTheme.typography.labelSmall, color = Ink.soft, maxLines = 1)
        }
    }
}

private fun LazyListScope.section(key: String, title: String, note: String?) = item("s$key") {
    Column(Modifier.padding(top = 22.dp, bottom = 4.dp)) {
        Heading(title)
        if (note != null) Note(note, Modifier.padding(top = 4.dp))
    }
}

private fun LazyListScope.more(hidden: Int, key: String, s: Strings, onClick: () -> Unit) {
    if (hidden > 0) item("m$key") {
        Box(Modifier.fillMaxWidth().padding(top = 10.dp)) {
            QuietButton(s.t("Show $hidden more", "Afficher $hidden de plus", "عرض $hidden أخرى"), modifier = Modifier.fillMaxWidth(), onClick = onClick)
        }
    }
}

private fun LazyListScope.fires(list: List<PlacedSpot>, state: RadarState, s: Strings, onSelect: (Pick) -> Unit) =
    items(list, { "f" + it.spot.id }) { FireRow(it, state, s, Modifier.animateItem()) { onSelect(Pick.Heat(it)) } }

@Composable
fun FireRow(f: PlacedSpot, state: RadarState, s: Strings, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val wind = state.weatherNear(f.spot.at)?.wind
    NewsRow(
        Sign.FLAME, Tone(ageColor(f, state.now), Ink.ember.under), s.place(f.near),
        listOfNotNull(s.ago(f.spot.lastSeen, state.now), wind?.let { wind(it, s) }).joinToString(" · "), modifier, onClick = onClick,
    )
}

@Composable
fun WeatherRow(w: WilayaWeather, s: Strings, onClick: () -> Unit) {
    val first = w.warnings.firstOrNull { it.strong } ?: w.warnings.firstOrNull()
    NewsRow(
        first?.danger?.sign ?: w.today.sign, if (first == null) Ink.water else Ink.gold,
        "${s.wilaya(w.wilaya)}${w.warnings.joinToString("") { ", " + s.danger(it.danger).lowercase(s.language.locale) }}",
        "${w.temperature.roundToInt()}° · " + s.t("gusts ${w.today.gust.roundToInt()} km/h", "rafales ${w.today.gust.roundToInt()} km/h", "هبات ${w.today.gust.roundToInt()} كم/س"),
        onClick = onClick,
    )
}

@Composable
fun QuakeRow(q: PlacedQuake, state: RadarState, s: Strings, onClick: () -> Unit) =
    NewsRow(Sign.QUAKE, Ink.violet, s.quake(q.quake.magnitude), "${s.place(q.near)} · ${s.ago(q.quake.time, state.now)}", onClick = onClick)

@Composable
fun ReportRow(r: Report, state: RadarState, s: Strings, onClick: () -> Unit) =
    NewsRow(r.kind.sign, Ink.green, s.report(r.kind), "${s.place(state.ground?.places?.nearest(r.at))} · ${s.ago(r.time, state.now)}", onClick = onClick)

fun wind(speed: Double, s: Strings) =
    s.t("wind ${speed.roundToInt()} km/h", "vent ${speed.roundToInt()} km/h", "رياح ${speed.roundToInt()} كم/س")
