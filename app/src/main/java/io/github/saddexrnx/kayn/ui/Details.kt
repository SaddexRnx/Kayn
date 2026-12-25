package io.github.saddexrnx.kayn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.kayn.KaynState
import io.github.saddexrnx.kayn.core.LatLng
import io.github.saddexrnx.kayn.core.PlacedSpot
import io.github.saddexrnx.kayn.core.Report
import io.github.saddexrnx.kayn.core.ReportKind
import io.github.saddexrnx.kayn.core.SpotKind
import io.github.saddexrnx.kayn.core.WilayaWeather
import io.github.saddexrnx.kayn.core.distanceKm
import java.util.Locale
import kotlin.math.roundToInt

/** What will be reported when someone says "I can see this fire". */
data class Seen(val kind: ReportKind, val at: LatLng)

/** The panel for what was tapped on the map. Every number comes from a source, never from the app. */
@Composable
fun Details(pick: Pick, state: KaynState, s: Strings, onClose: () -> Unit, onSee: (Seen) -> Unit, onAnswer: (Report, String) -> Unit, onDelete: (Report) -> Unit, onSafe: () -> Unit, onLocate: () -> Unit) {
    val shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp)
    Column(
        Modifier.widthIn(max = 620.dp).fillMaxWidth().shadow(18.dp, shape).clip(shape).background(Ink.panel)
            .clickable(enabled = false) { }.heightIn(max = 620.dp).verticalScroll(rememberScrollState())
            .navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
    ) {
        Grabber()
        when (pick) {
            is Pick.Heat -> if (pick.spot.spot.kind == SpotKind.POSSIBLE_FIRE) FireDetails(pick.spot, state, s, onClose, onSee) else {
                Head(s.usualHeat, s.place(pick.spot.near), s, onClose)
                Gap(16.dp)
                Facts {
                    Fact(s.ago(pick.spot.spot.lastSeen, state.now), s.t("last seen", "dernière vue", "آخر رصد"))
                    Fact("%.1f MW".format(Locale.ROOT, pick.spot.spot.maxPower), s.t("heat", "chaleur", "حرارة"))
                }
                Note(s.usualHeatNote, Modifier.padding(top = 14.dp))
            }
            is Pick.Spot -> {
                Head(s.name(pick.place), listOf(s.useful(pick.place.kind), s.place(state.ground?.places?.nearest(pick.at))).distinct().joinToString(" · "), s, onClose)
                PlaceDetails(pick.place, state, s)
            }
            is Pick.Tremor -> QuakeDetails(pick, state, s, onClose, onSafe)
            is Pick.Sky -> {
                Head(s.wilaya(pick.weather.wilaya), s.forecastFor(s.wilaya(pick.weather.wilaya)), s, onClose)
                Gap(16.dp)
                Forecast(pick.weather, s)
                Note(s.t("Forecast, not an official warning.", "Prévision, pas une alerte officielle.", "توقعات وليست إنذارًا رسميًا."), Modifier.padding(top = 14.dp))
            }
            is Pick.Mine -> ReportDetails(state.reports.find { it.id == pick.report.id } ?: pick.report, state, s, onClose, onAnswer, onDelete, onLocate)
        }
    }
}

@Composable
private fun Head(title: String, note: String, s: Strings, onClose: () -> Unit) = Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
        Text(title, style = MaterialTheme.typography.headlineMedium)
        Note(note.capital())
    }
    RoundButton(Sign.CLOSE, s.close, Ink.card, floating = false, size = 46.dp, onClick = onClose)
}

@Composable
internal fun Facts(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(8.dp), content = content)

@Composable
internal fun RowScope.Fact(value: String, label: String, color: Color = Ink.card) =
    Column(Modifier.weight(1f).fillMaxHeight().clip(RoundedCornerShape(18.dp)).background(color).padding(14.dp), Arrangement.spacedBy(4.dp)) {
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = Ink.soft)
    }

@Composable
private fun ColumnScope.FireDetails(f: PlacedSpot, state: KaynState, s: Strings, onClose: () -> Unit, onSee: (Seen) -> Unit) {
    val context = LocalContext.current
    val spot = f.spot
    val w = state.weatherNear(spot.at)
    Head(s.possibleFire, s.place(f.near), s, onClose)
    Gap(16.dp)
    Facts {
        Fact(s.ago(spot.lastSeen, state.now), s.t("last seen", "dernière vue", "آخر رصد"))
        Fact("%.1f MW".format(Locale.ROOT, spot.maxPower), size(spot.maxPower, s))
        if (w != null) Fact(
            "${w.wind.roundToInt()} ${s.t("km/h", "km/h", "كم/س")}",
            w.windFrom?.takeIf { w.wind >= 5 }?.let(s::windTo) ?: s.t("wind", "vent", "رياح"),
        )
    }
    Gap(10.dp)
    Moment(clock(context, spot.lastSeen, s), s.t("${spot.satellites.joinToString(", ")}, ${s.detections(spot.detections)}", "${spot.satellites.joinToString(", ")}, ${s.detections(spot.detections)}", "${spot.satellites.joinToString("، ")}، ${s.detections(spot.detections)}"), true)
    if (spot.firstSeen != spot.lastSeen) Moment(clock(context, spot.firstSeen, s), s.t("seen for the first time", "vu pour la première fois", "رُصد أول مرة"), false)
    Note(
        s.t("This is heat seen from space. Nobody has checked it on the ground.", "C'est de la chaleur vue depuis l'espace. Personne ne l'a vérifiée sur place.", "هذه حرارة رُصدت من الفضاء ولم يتحقق منها أحد ميدانيًا.") +
            " " + s.certainty + s.t(": ", " : ", ": ") + s.certainty(spot.certainty).lowercase(s.language.locale) + ".",
        Modifier.padding(top = 8.dp, bottom = 16.dp),
    )
    MainButton(s.t("Call 1021", "Appeler le 1021", "اتصل بـ 1021"), Sign.PHONE, Modifier.fillMaxWidth(), Ink.ember.on, Ink.onEmber) { context.dial("1021") }
    Gap(10.dp)
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuietButton(s.t("I see it", "Je le vois", "أنا أراه"), Sign.CHECK, Modifier.weight(1f)) { onSee(Seen(ReportKind.FIRE, spot.at)) }
        QuietButton(s.share, Sign.SHARE, Modifier.weight(1f)) {
            context.shareText(s.shareText(s.place(f.near), clock(context, spot.lastSeen, s)) + "\n" + spot.at.link())
        }
    }
}

private fun size(mw: Double, s: Strings) = when {
    mw < 10 -> s.t("heat, small", "chaleur faible", "حرارة ضعيفة")
    mw < 50 -> s.t("heat, medium", "chaleur moyenne", "حرارة متوسطة")
    else -> s.t("heat, strong", "chaleur forte", "حرارة قوية")
}

@Composable
private fun Moment(time: String, text: String, fresh: Boolean) = Row(Modifier.padding(vertical = 5.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
    Box(Modifier.size(10.dp).clip(CircleShape).background(if (fresh) Ink.ember.on else Ink.palette.usual))
    Text(time, style = MaterialTheme.typography.labelMedium)
    Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, color = Ink.soft)
}

@Composable
private fun QuakeDetails(pick: Pick.Tremor, state: KaynState, s: Strings, onClose: () -> Unit, onSafe: () -> Unit) {
    val context = LocalContext.current
    val q = pick.quake.quake
    Head(s.quake(q.magnitude), s.place(pick.quake.near), s, onClose)
    Gap(16.dp)
    Facts {
        Fact(s.ago(q.time, state.now), clock(context, q.time, s))
        Fact("${q.depthKm.roundToInt()} ${s.t("km", "km", "كم")}", s.t("deep", "de profondeur", "العمق"))
    }
    Note(
        when {
            q.magnitude < 3 -> s.t("Usually not felt.", "En général non ressenti.", "لا يُشعر به عادةً.")
            q.magnitude < 4 -> s.t("Often felt nearby, rarely any damage.", "Souvent ressenti à proximité, rarement des dégâts.", "يُشعر به غالبًا بالقرب منه ونادرًا ما يسبب أضرارًا.")
            q.magnitude < 5 -> s.t("Felt by many. Light damage is possible.", "Ressenti par beaucoup. Légers dégâts possibles.", "يشعر به كثيرون وقد يسبب أضرارًا خفيفة.")
            else -> s.t("Can damage buildings near the centre.", "Peut endommager des bâtiments près du centre.", "قد يلحق أضرارًا بالمباني قرب المركز.")
        },
        Modifier.padding(vertical = 14.dp),
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        QuietButton(s.t("I'm safe", "Je vais bien", "أنا بخير"), Sign.SHIELD, Modifier.weight(1f)) { onSafe() }
        QuietButton(s.share, Sign.SHARE, Modifier.weight(1f)) {
            context.shareText("${s.quake(q.magnitude)}, ${s.place(pick.quake.near)}, ${clock(context, q.time, s)}\n${q.at.link()}")
        }
    }
}

/** The message for the family. The place is only in it when the phone knows it. */
fun safeText(state: KaynState, s: Strings): String {
    val me = state.me ?: return s.t("I'm safe.", "Je vais bien.", "أنا بخير.")
    val place = s.place(state.ground?.places?.nearest(me))
    return s.t("I'm safe. I am $place.", "Je vais bien. Je suis $place.", "أنا بخير. أنا $place.") + "\n" + me.link()
}

@Composable
internal fun Forecast(w: WilayaWeather, s: Strings) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    for (warning in w.warnings) {
        val tone = if (warning.strong) Ink.ember else Ink.gold
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(tone.under).padding(14.dp),
            Arrangement.spacedBy(12.dp), Alignment.CenterVertically,
        ) {
            SignIcon(warning.danger.sign, 26.dp, tone.on)
            Text(s.danger(warning.danger), style = MaterialTheme.typography.titleMedium)
        }
    }
    Facts {
        Fact("${w.temperature.roundToInt()}°", s.t("now", "maintenant", "الآن"))
        Fact("${w.today.gust.roundToInt()} ${s.t("km/h", "km/h", "كم/س")}", s.t("strongest gusts", "rafales", "أقوى الهبات"))
        Fact("${w.today.rain.roundToInt()} ${s.t("mm", "mm", "مم")}", s.t("rain today", "pluie du jour", "أمطار اليوم"))
    }
    Facts {
        Fact("${w.humidity}%", s.t("humidity", "humidité", "الرطوبة"))
        if (w.dust != null) Fact("${w.dust.roundToInt()} µg/m³", dustWord(w.dust, s))
    }
    Days(w, s, Modifier.clip(RoundedCornerShape(18.dp)).background(Ink.card).padding(vertical = 14.dp))
}

fun dustWord(dust: Double, s: Strings) = when {
    dust < 100 -> s.t("dust, clear air", "poussière, air clair", "غبار قليل، الهواء صافٍ")
    dust < 400 -> s.t("dust, hazy air", "poussière, air voilé", "غبار في الهواء")
    else -> s.t("dust, stay inside if you can", "poussière, restez à l'intérieur", "غبار كثيف، ابقَ في الداخل إن أمكن")
}

@Composable
internal fun Days(w: WilayaWeather, s: Strings, modifier: Modifier = Modifier) = Row(modifier.fillMaxWidth()) {
    w.days.take(4).forEachIndexed { i, d ->
        Column(Modifier.weight(1f), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
            Text(if (i == 0) s.t("Today", "Auj.", "اليوم") else weekday(d.date, s), style = MaterialTheme.typography.bodySmall, color = Ink.soft)
            SignIcon(d.sign, 25.dp, if (d.sign in setOf(Sign.RAIN, Sign.SNOW, Sign.STORM)) Ink.water.on else if (d.sign == Sign.CLOUD) Ink.soft else Ink.gold.on)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("${d.max.roundToInt()}°", style = MaterialTheme.typography.titleMedium)
                Text("${d.min.roundToInt()}°", style = MaterialTheme.typography.titleMedium, color = Ink.soft)
            }
        }
    }
}

@Composable
private fun ReportDetails(r: Report, state: KaynState, s: Strings, onClose: () -> Unit, onAnswer: (Report, String) -> Unit, onDelete: (Report) -> Unit, onLocate: () -> Unit) {
    val context = LocalContext.current
    val place = s.place(state.ground?.places?.nearest(r.at))
    val mine = r.id in state.mine
    val tone = r.kind.tone()
    Head(s.report(r.kind), "$place · ${s.ago(r.time, state.now)}", s, onClose)
    Row(
        Modifier.padding(top = 14.dp).clip(RoundedCornerShape(14.dp)).background(if (r.yes > 0) Ink.green.under else Ink.card).padding(horizontal = 12.dp, vertical = 8.dp),
        Arrangement.spacedBy(8.dp), Alignment.CenterVertically,
    ) {
        if (r.yes > 0) SignIcon(Sign.CHECK, 18.dp, Ink.green.on, strong = true)
        Text(
            s.confirmed(r.yes) + if (r.yes > 0) ", " + s.ago(r.last, state.now) else "",
            style = MaterialTheme.typography.labelMedium, color = if (r.yes > 0) Ink.green.on else Ink.soft,
        )
    }
    // What other sources say about the same place, so that people can judge for themselves.
    val heat = r.kind == ReportKind.FIRE && state.fires.any { distanceKm(it.spot.at, r.at) <= 3 }
    val dry = (r.kind == ReportKind.FLOOD || r.kind == ReportKind.WEATHER) &&
        state.weatherNear(r.at)?.let { w -> w.today.rain < 1 && w.warnings.none { it.danger == io.github.saddexrnx.kayn.core.Danger.RAIN || it.danger == io.github.saddexrnx.kayn.core.Danger.STORM } } == true
    if (heat) Note(s.t("Satellites also see heat here.", "Les satellites voient aussi de la chaleur ici.", "الأقمار الصناعية ترصد حرارة هنا أيضًا."), Modifier.padding(top = 10.dp), Ink.ember.on)
    if (dry) Note(s.t("No rain is forecast here today. Check before you share it.", "Aucune pluie prévue ici aujourd'hui. Vérifiez avant de partager.", "لا يُتوقع مطر هنا اليوم. تحقّق قبل أن تشاركه."), Modifier.padding(top = 10.dp), Ink.gold.on)
    if (r.text.isNotBlank()) Text(r.text, Modifier.padding(top = 14.dp), style = MaterialTheme.typography.bodyLarge)
    Gap(18.dp)
    val answer = state.answered[r.id]
    when {
        mine -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(s.t("Delete", "Supprimer", "حذف"), Sign.TRASH, Modifier.weight(1f)) { onDelete(r) }
            MainButton(s.over(r.kind), modifier = Modifier.weight(1.4f), color = Ink.green.on, content = Ink.panel, enabled = !state.sending && answer != "over") { onAnswer(r, "over") }
        }
        answer == "yes" -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Note(s.t("You confirmed this. Tell people when it ends.", "Vous avez confirmé. Prévenez les autres quand c'est terminé.", "أنت أكّدت هذا البلاغ. أخبر الناس حين تنتهي المشكلة."))
            MainButton(s.over(r.kind), modifier = Modifier.fillMaxWidth(), color = Ink.green.on, content = Ink.panel, enabled = !state.sending) { onAnswer(r, "over") }
        }
        answer != null -> Note(s.t("Thank you, your answer counts.", "Merci, c'est noté.", "شكرًا، وصلت إجابتك."))
        else -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            MainButton(s.t("Me too", "Je confirme", "أؤكد ذلك"), modifier = Modifier.weight(1f), color = tone.on, content = Ink.panel, enabled = !state.sending) { onAnswer(r, "yes") }
            QuietButton(s.over(r.kind), modifier = Modifier.weight(1.2f)) { onAnswer(r, "over") }
        }
    }
    state.refusal?.let { Note(s.refusal(it), Modifier.padding(top = 10.dp), Ink.ember.on) }
    if (state.refusal == io.github.saddexrnx.kayn.data.Refusal.HERE) {
        QuietButton(s.t("Allow my position", "Autoriser ma position", "السماح بمعرفة موقعي"), Sign.LOCATE, Modifier.padding(top = 10.dp).fillMaxWidth(), onLocate)
    }
    Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
        QuietButton(s.share, Sign.SHARE, Modifier.weight(1f)) { context.shareText(reportText(r, place, s)) }
        if (!mine && answer == null) QuietButton(s.t("This is wrong", "Fausse info", "بلاغ خاطئ"), modifier = Modifier.weight(1f)) { onAnswer(r, "wrong") }
    }
}

fun reportText(r: Report, place: String, s: Strings): String =
    listOf("${r.kind.icon} ${s.report(r.kind)}", place, r.text, r.at.link()).filter { it.isNotBlank() }.joinToString("\n")
