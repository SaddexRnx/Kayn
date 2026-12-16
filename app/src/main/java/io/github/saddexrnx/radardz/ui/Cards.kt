package io.github.saddexrnx.radardz.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.SpotKind
import java.util.Locale
import kotlin.math.roundToInt

internal fun Context.open(intent: Intent) {
    try { startActivity(intent) } catch (_: ActivityNotFoundException) { }
}

private fun LatLng.text() = "%.5f,%.5f".format(Locale.ROOT, lat, lng)
internal fun LatLng.link() = "https://www.google.com/maps/search/?api=1&query=${text()}"

internal fun Context.shareText(text: String, photo: Uri? = null) {
    val send = Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_TEXT, text)
    if (photo == null) send.type = "text/plain"
    else send.setType("image/*").putExtra(Intent.EXTRA_STREAM, photo).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        .apply { clipData = android.content.ClipData.newRawUri(null, photo) }
    open(Intent.createChooser(send, null))
}

internal fun reportText(r: Report, place: String, s: Strings): String = listOf(
    "${r.kind.icon} ${s.report(r.kind)}", place, r.text, r.at.link(),
).filter { it.isNotBlank() }.joinToString("\n")

/** The card for what was tapped on the map. */
@Composable
fun PickCard(pick: Pick, state: RadarState, s: Strings, modifier: Modifier, onClose: () -> Unit, onDelete: (Report) -> Unit) {
    val context = LocalContext.current
    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Ink.panel).padding(16.dp)) {
        when (pick) {
            is Pick.Heat -> {
                val spot = pick.spot.spot
                val fire = spot.kind == SpotKind.POSSIBLE_FIRE
                Title(if (fire) s.possibleFire else s.usualHeat, s, onClose, dot = if (fire) ageColor(pick.spot, state.now) else Ink.usual)
                Place(s.place(pick.spot.near), if (fire) s.unconfirmed else s.usualHeatNote)
                Fact(s.seen, "${s.ago(spot.lastSeen, state.now)} (${clock(context, spot.lastSeen, s)})")
                if (spot.firstSeen != spot.lastSeen) Fact(s.firstSeen, clock(context, spot.firstSeen, s))
                Fact(s.satellites, "${spot.satellites.joinToString(", ")} · ${s.detections(spot.detections)}")
                Fact(s.heat, "%.1f MW".format(Locale.ROOT, spot.maxPower))
                if (fire) {
                    Fact(s.certainty, s.certainty(spot.certainty))
                    state.weatherAt(spot.at)?.let {
                        Fact(
                            s.t("Weather in ${s.wilaya(it.wilaya)}", "Météo à ${s.wilaya(it.wilaya)}", "طقس ${s.wilaya(it.wilaya)}"),
                            "${it.temperature.roundToInt()}° · ${wind(it.wind, s)}",
                        )
                    }
                    Buttons(
                        s.openInMaps to { context.openMap(pick.at) },
                        s.share to {
                            context.shareText(s.shareText(s.place(pick.spot.near), clock(context, spot.lastSeen, s)) + "\n" + pick.at.link())
                        },
                    )
                }
            }
            is Pick.Tremor -> {
                val q = pick.quake.quake
                Title(s.quake(q.magnitude), s, onClose, dot = Ink.quake)
                Place(s.place(pick.quake.near), strength(q.magnitude, s))
                Fact(s.t("When", "Quand", "الوقت"), "${s.ago(q.time, state.now)} (${clock(context, q.time, s)})")
                Fact(s.t("Depth", "Profondeur", "العمق"), "${q.depthKm.roundToInt()} ${km(s)}")
                Buttons(
                    s.openInMaps to { context.openMap(pick.at) },
                    s.share to {
                        context.shareText("${s.quake(q.magnitude)}, ${s.place(pick.quake.near)}, ${clock(context, q.time, s)}\n${pick.at.link()}")
                    },
                )
            }
            is Pick.Sky -> {
                val w = pick.weather
                Title(s.wilaya(w.wilaya), s, onClose, icon = w.warnings.firstOrNull()?.danger?.icon ?: "🌤️")
                Place(
                    if (w.warnings.isEmpty()) s.t("Nothing unusual today", "Rien d'inhabituel aujourd'hui", "لا شيء غير عادي اليوم") else dangers(w, s),
                    s.t("Forecast, not an official warning.", "Prévision, pas une alerte officielle.", "توقعات وليست إنذارًا رسميًا."),
                )
                Fact(s.t("Now", "Maintenant", "الآن"), "${w.temperature.roundToInt()}° · ${wind(w.wind, s)}")
                Fact(s.t("Hottest today", "Maximum du jour", "أقصى حرارة اليوم"), "${w.maxTemperature.roundToInt()}°")
                Fact(s.t("Strongest gusts", "Rafales maximales", "أقوى الهبات"), wind(w.maxGust, s))
                Fact(s.t("Rain today", "Pluie du jour", "أمطار اليوم"), "${w.rain.roundToInt()} ${s.t("mm", "mm", "مم")}")
                Fact(s.t("Humidity", "Humidité", "الرطوبة"), "${w.humidity}%")
                w.dust?.let { Fact(s.t("Desert dust", "Poussière du désert", "غبار الصحراء"), "${it.roundToInt()} µg/m³") }
            }
            is Pick.Mine -> {
                val r = pick.report
                val place = s.place(state.ground?.places?.nearest(r.at))
                Title(s.report(r.kind), s, onClose, icon = r.kind.icon)
                Place(place, s.t("Saved on this phone only.", "Enregistré sur ce téléphone seulement.", "محفوظ في هذا الهاتف فقط."))
                if (r.text.isNotBlank()) Text(r.text, style = MaterialTheme.typography.bodyLarge)
                Fact(s.t("Written", "Écrit", "كُتب"), s.ago(r.time, state.now))
                Buttons(
                    s.t("Delete", "Supprimer", "حذف") to { onDelete(r) },
                    s.t("Send", "Envoyer", "إرسال") to { context.shareText(reportText(r, place, s)) },
                )
            }
        }
    }
}

private fun Context.openMap(p: LatLng) = open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:${p.text()}?q=${p.text()}")))

private fun wind(speed: Double, s: Strings) =
    s.t("wind ${speed.roundToInt()} km/h", "vent ${speed.roundToInt()} km/h", "رياح ${speed.roundToInt()} كم/س")

private fun strength(m: Double, s: Strings) = when {
    m < 3 -> s.t("Usually not felt.", "En général non ressenti.", "لا يُشعر به عادةً.")
    m < 4 -> s.t("Often felt nearby, rarely any damage.", "Souvent ressenti à proximité, rarement des dégâts.", "يُشعر به غالبًا بالقرب منه ونادرًا ما يسبب أضرارًا.")
    m < 5 -> s.t("Felt by many. Light damage is possible.", "Ressenti par beaucoup. Légers dégâts possibles.", "يشعر به كثيرون وقد يسبب أضرارًا خفيفة.")
    else -> s.t("Can damage buildings near the centre.", "Peut endommager des bâtiments près du centre.", "قد يلحق أضرارًا بالمباني قرب المركز.")
}

@Composable
private fun Title(text: String, s: Strings, onClose: () -> Unit, dot: Color? = null, icon: String? = null) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (dot != null) Box(Modifier.size(13.dp).clip(CircleShape).background(dot))
        if (icon != null) Text(icon, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.width(10.dp))
        Text(text, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        CloseButton(s.close, onClose)
    }

@Composable
private fun Place(text: String, note: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge)
    Text(note, Modifier.padding(top = 2.dp, bottom = 8.dp), style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
}

@Composable
private fun Fact(label: String, value: String) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
    Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    Text(value, Modifier.weight(1.5f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
}

@Composable
private fun Buttons(vararg buttons: Pair<String, () -> Unit>) =
    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        buttons.forEach { (label, action) ->
            OutlinedButton(action, Modifier.weight(1f).heightIn(min = 48.dp)) { Text(label) }
        }
    }
