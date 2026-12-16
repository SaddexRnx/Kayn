package io.github.saddexrnx.radardz.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.saddexrnx.radardz.Locating
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.Alerts
import io.github.saddexrnx.radardz.core.distanceKm
import kotlin.math.roundToInt

/** One line in a list: a coloured dot or a picture sign, a title, a note, and maybe a distance. */
@Composable
internal fun NewsRow(title: String, note: String, onClick: (() -> Unit)?, dot: Color? = null, icon: String? = null, end: String? = null) {
    Row(
        Modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.width(26.dp), contentAlignment = Alignment.Center) {
            if (dot != null) Box(Modifier.size(14.dp).clip(CircleShape).background(dot))
            if (icon != null) Text(icon, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
        }
        if (end != null) {
            Spacer(Modifier.width(12.dp))
            Text(end, style = MaterialTheme.typography.labelLarge)
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = Ink.line)
}

@Composable
private fun Header(text: String, note: String? = null) =
    Column(Modifier.padding(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 4.dp)) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = Ink.blue)
        if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    }

fun dangers(w: io.github.saddexrnx.radardz.core.WilayaWeather, s: Strings) = w.warnings.joinToString(", ") { s.danger(it.danger) }

private fun forecast(w: io.github.saddexrnx.radardz.core.WilayaWeather, s: Strings) = listOf(
    s.t("now ${w.temperature.roundToInt()}°", "${w.temperature.roundToInt()}° maintenant", "الآن ${w.temperature.roundToInt()}°"),
    s.t("gusts ${w.maxGust.roundToInt()} km/h", "rafales ${w.maxGust.roundToInt()} km/h", "هبات ${w.maxGust.roundToInt()} كم/س"),
    s.t("rain ${w.rain.roundToInt()} mm", "pluie ${w.rain.roundToInt()} mm", "أمطار ${w.rain.roundToInt()} مم"),
).joinToString(" · ")

/** Everything that is going on: fires, weather and earthquakes, for the country or for my wilaya. */
@Composable
fun LatestSheet(state: RadarState, s: Strings, onSelect: (Pick) -> Unit) {
    var mine by rememberSaveable { mutableStateOf(false) }
    val home = state.home
    val only = home.takeIf { mine }
    val fires = state.fires.filter {
        only == null || it.near?.commune?.wilaya?.code == only.code || distanceKm(it.spot.at, only.at) <= Alerts.FIRE_KM
    }
    val quakes = state.quakes?.filter { only == null || distanceKm(it.quake.at, only.at) <= Alerts.QUAKE_KM }
    val warned = state.warned.filter { only == null || it.wilaya.code == only.code }

    Column {
        SheetTitle(s.latest)
        if (home != null) {
            Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice(s.t("All Algeria", "Toute l'Algérie", "كل الجزائر"), !mine) { mine = false }
                Choice(s.wilaya(home), mine) { mine = true }
            }
        }
        LazyColumn(Modifier.heightIn(max = 560.dp).padding(bottom = 12.dp)) {
            item {
                Header(
                    "${s.t("Fires", "Feux", "الحرائق")}, ${s.lastHours(state.hours).lowercase(s.language.locale)}",
                    when {
                        state.checkedAt == null -> if (state.failed) problem(state, s) else s.neverLoaded
                        state.nothingPassed -> s.noPass(state.hours)
                        fires.isEmpty() -> "${s.noFires}. ${s.noFiresNote}"
                        else -> s.unconfirmed
                    },
                )
            }
            items(fires, key = { "f" + it.spot.id }) {
                NewsRow(
                    s.place(it.near), "${s.ago(it.spot.lastSeen, state.now)} · ${s.detections(it.spot.detections)}",
                    { onSelect(Pick.Heat(it)) }, dot = ageColor(it, state.now),
                )
            }
            item {
                Header(
                    s.t("Weather today", "Météo du jour", "طقس اليوم"),
                    when {
                        state.weather == null -> s.t("Not loaded yet", "Pas encore chargée", "لم يُحمّل بعد")
                        warned.isEmpty() -> s.t("Nothing unusual in the forecast.", "Rien d'inhabituel dans les prévisions.", "لا شيء غير عادي في التوقعات.")
                        else -> s.t("Forecast, not an official warning.", "Prévision, pas une alerte officielle.", "توقعات وليست إنذارًا رسميًا.")
                    },
                )
            }
            items(warned, key = { "w${it.wilaya.code}" }) {
                NewsRow("${s.wilaya(it.wilaya)}: ${dangers(it, s)}", forecast(it, s), { onSelect(Pick.Sky(it)) }, icon = it.warnings.first().danger.icon)
            }
            item {
                Header(
                    s.t("Earthquakes, last 7 days", "Séismes, 7 derniers jours", "الزلازل، آخر 7 أيام"),
                    when {
                        quakes == null -> s.t("Not loaded yet", "Pas encore chargés", "لم تُحمّل بعد")
                        quakes.isEmpty() -> s.t("None recorded.", "Aucun enregistré.", "لم يُسجّل أي زلزال.")
                        else -> null
                    },
                )
            }
            items(quakes.orEmpty(), key = { "q" + it.quake.id }) {
                NewsRow(
                    s.quake(it.quake.magnitude), "${s.place(it.near)} · ${s.ago(it.quake.time, state.now)}",
                    { onSelect(Pick.Tremor(it)) }, dot = Ink.quake,
                )
            }
        }
    }
}

@Composable
fun NearMeSheet(state: RadarState, s: Strings, onLocate: () -> Unit, onDenied: () -> Unit, onSelect: (Pick) -> Unit) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answer ->
        if (answer.values.any { it }) onLocate() else onDenied()
    }
    fun allowed() = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    LaunchedEffect(Unit) { if (allowed()) onLocate() }

    @Composable
    fun Message(text: String, button: String?, onClick: () -> Unit = {}) {
        SheetTitle(s.nearMe)
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = Ink.soft)
            if (button != null) Button(onClick, Modifier.padding(top = 16.dp).heightIn(min = 50.dp)) { Text(button) }
        }
    }

    Column(Modifier.padding(bottom = 24.dp)) {
        val me = state.me
        when {
            state.locating == Locating.SEARCHING -> Row(
                Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), color = Ink.blue, strokeWidth = 3.dp)
                Spacer(Modifier.width(14.dp))
                Text(s.locating, style = MaterialTheme.typography.bodyLarge)
            }
            state.locating == Locating.NOT_FOUND -> Message(s.locationNotFound, s.tryAgain, onLocate)
            state.locating == Locating.DENIED && !allowed() -> Message(s.locationDenied, s.openSettings) {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                )
            }
            me == null -> Message(s.allowLocation, s.allowLocationButton) {
                if (allowed()) onLocate() else ask.launch(
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
                )
            }
            state.insideAlgeria == false -> Message(s.outsideAlgeria, null)
            else -> {
                val fires = state.firesNear(50.0)
                val quakes = state.quakesNear(Alerts.QUAKE_KM)
                val age = s.satelliteDataUntil(state.newestData?.let { clock(context, it, s) } ?: "–")
                SheetTitle(
                    when {
                        state.checkedAt == null -> s.neverLoaded
                        !state.passed(24) -> s.noPass(24)
                        fires.isEmpty() -> s.nothingNear
                        else -> s.within50(fires.size)
                    },
                    if (state.checkedAt == null) problem(state, s).takeIf { state.failed }
                    else "${s.lastHours(24)}. $age. ${if (fires.isEmpty()) s.noFiresNote else s.unconfirmed}",
                )
                LazyColumn(Modifier.heightIn(max = 460.dp)) {
                    items(fires, key = { "f" + it.first.spot.id }) { (f, km) ->
                        NewsRow(
                            s.place(f.near), s.ago(f.spot.lastSeen, state.now), { onSelect(Pick.Heat(f)) },
                            dot = ageColor(f, state.now), end = "${km.roundToInt().coerceAtLeast(1)} ${km(s)}",
                        )
                    }
                    state.weatherAt(me)?.let { w ->
                        item {
                            NewsRow(
                                if (w.warnings.isEmpty()) s.t("Weather in ${s.wilaya(w.wilaya)}", "Météo à ${s.wilaya(w.wilaya)}", "طقس ${s.wilaya(w.wilaya)}")
                                else "${s.wilaya(w.wilaya)}: ${dangers(w, s)}",
                                forecast(w, s), { onSelect(Pick.Sky(w)) }, icon = w.warnings.firstOrNull()?.danger?.icon ?: "🌤️",
                            )
                        }
                    }
                    items(quakes, key = { "q" + it.first.quake.id }) { (q, km) ->
                        NewsRow(
                            s.quake(q.quake.magnitude), s.ago(q.quake.time, state.now), { onSelect(Pick.Tremor(q)) },
                            dot = Ink.quake, end = "${km.roundToInt()} ${km(s)}",
                        )
                    }
                }
            }
        }
    }
}
