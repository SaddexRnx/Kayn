package io.github.saddexrnx.radardz.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.saddexrnx.radardz.Locating
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.UsefulKind
import io.github.saddexrnx.radardz.core.Wilaya
import io.github.saddexrnx.radardz.core.WilayaWeather
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/** A page that scrolls, with room at the end for the tab bar. */
@Composable
internal fun ScrollPage(content: @Composable ColumnScope.() -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 100.dp),
    Arrangement.spacedBy(12.dp), content = content,
)

/** What matters today where I live. */
@Composable
fun WilayaPage(state: RadarState, s: Strings, onHome: (Wilaya) -> Unit, onSettings: () -> Unit, onSelect: (Pick) -> Unit) {
    var choosing by rememberSaveable { mutableStateOf(false) }
    val home = state.home
    if (choosing || home == null) {
        if (home != null) BackHandler { choosing = false }
        WilayaPicker(state, s, home?.let { { choosing = false } }) { onHome(it); choosing = false }
        return
    }
    val w = state.weather?.find { it.wilaya.code == home.code }
    ScrollPage {
        Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(10.dp), Alignment.CenterVertically) {
            PageTitle(s.wilaya(home), s.t("What matters today", "À savoir aujourd'hui", "ما يهمّك اليوم"), Modifier.weight(1f))
            RoundButton(Sign.PIN, s.t("Change wilaya", "Changer de wilaya", "تغيير الولاية"), floating = false) { choosing = true }
            RoundButton(Sign.GEAR, s.t("Settings", "Réglages", "الإعدادات"), floating = false, onClick = onSettings)
        }
        if (w == null) Card {
            if (state.loading) { Waiting(180.dp, 20.dp); Gap(12.dp); Waiting(240.dp, 15.dp) } else Note(s.noNetwork)
        } else {
            WarningCard(w, s)
            Card { Days(w, s) }
            if (w.hasForest) w.tomorrow?.let { d ->
                Card {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        SignTile(Sign.FLAME, if (d.fireRisk == 1) Ink.green else if (d.fireRisk <= 3) Ink.gold else Ink.ember)
                        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
                            Text(
                                s.t("Fire risk tomorrow: ", "Risque de feu demain : ", "خطر الحرائق غدًا: ") + riskWord(d.fireRisk, s),
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Note(
                                if (d.rain >= 1) s.t("Rain is expected", "De la pluie est prévue", "يُتوقع هطول أمطار")
                                else s.t("${d.max.roundToInt()}°, air down to ${d.driest}% humidity", "${d.max.roundToInt()}°, humidité minimale ${d.driest} %", "${d.max.roundToInt()}°، أدنى رطوبة ${d.driest}%"),
                            )
                            Meter(d.fireRisk, Modifier.padding(top = 4.dp))
                        }
                    }
                }
            }
            w.dust?.takeIf { it >= 100 }?.let { dust ->
                Card {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        SignTile(Sign.DUST, Ink.gold)
                        Column {
                            Text("${dust.roundToInt()} µg/m³", style = MaterialTheme.typography.titleMedium)
                            Note(dustWord(dust, s))
                        }
                    }
                }
            }
        }
        val fires = state.firesIn(home)
        val quakes = state.quakesIn(home)
        val reports = state.reportsIn(home)
        Card {
            Heading(s.t("Around here", "Près de chez vous", "في منطقتك"))
            Note(
                when {
                    state.firesAt == null -> s.neverLoaded
                    !state.passed(24) -> s.noPass(24)
                    fires.isEmpty() -> s.t("No possible fires seen in the last 24 hours. Small ones can be missed.", "Aucun feu possible détecté en 24 h. Un petit feu peut passer inaperçu.", "لم يُرصد أي حريق محتمل خلال 24 ساعة. قد لا تظهر الحرائق الصغيرة.")
                    else -> s.unconfirmed
                },
                Modifier.padding(top = 4.dp, bottom = 4.dp),
            )
            fires.take(6).forEach { f -> FireRow(f, state, s) { onSelect(Pick.Heat(f)) } }
            reports.take(4).forEach { r -> ReportRow(r, state, s) { onSelect(Pick.Mine(r)) } }
            quakes.take(5).forEach { q -> QuakeRow(q, state, s) { onSelect(Pick.Tremor(q)) } }
        }
    }
}

private fun riskWord(level: Int, s: Strings) = when (level) {
    1 -> s.t("low", "faible", "منخفض")
    2 -> s.t("moderate", "modéré", "متوسط")
    3 -> s.t("high", "élevé", "مرتفع")
    4 -> s.t("very high", "très élevé", "مرتفع جدًا")
    else -> s.t("extreme", "extrême", "في أقصى درجة")
}

/** The strongest warning of today, or of tomorrow when today is quiet, with what to do. */
@Composable
private fun WarningCard(w: WilayaWeather, s: Strings) {
    val today = w.warnings.maxByOrNull { it.strong }
    val next = w.tomorrow?.warnings?.maxByOrNull { it.strong }
    val late = today == null || next != null && next.strong && !today.strong
    val warning = (if (late) next else today) ?: return
    val tone = when (warning.danger) {
        io.github.saddexrnx.radardz.core.Danger.RAIN, io.github.saddexrnx.radardz.core.Danger.SNOW, io.github.saddexrnx.radardz.core.Danger.STORM -> Ink.water
        io.github.saddexrnx.radardz.core.Danger.FIRE_WEATHER -> Ink.ember
        else -> Ink.gold
    }
    Card(color = tone.under) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
            SignIcon(warning.danger.sign, 38.dp, tone.on)
            Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                Text(
                    s.danger(warning.danger) + if (late) s.t(" tomorrow", " demain", " غدًا") else s.t(" today", " aujourd'hui", " اليوم"),
                    style = MaterialTheme.typography.titleLarge,
                )
                Note(advice(warning.danger, s), color = Ink.text)
            }
        }
    }
}

private fun advice(d: io.github.saddexrnx.radardz.core.Danger, s: Strings): String = when (d) {
    io.github.saddexrnx.radardz.core.Danger.RAIN -> s.t("Stay away from oueds and underpasses.", "Évitez les oueds et les passages souterrains.", "ابتعد عن الأودية والأنفاق.")
    io.github.saddexrnx.radardz.core.Danger.STORM -> s.t("Stay inside and unplug devices.", "Restez à l'intérieur et débranchez les appareils.", "ابقَ في البيت وافصل الأجهزة الكهربائية.")
    io.github.saddexrnx.radardz.core.Danger.SNOW -> s.t("Check the road before you leave.", "Vérifiez la route avant de partir.", "تحقّق من الطريق قبل الخروج.")
    io.github.saddexrnx.radardz.core.Danger.WIND -> s.t("Tie down loose things, avoid trees.", "Fixez ce qui peut s'envoler et éloignez-vous des arbres.", "ثبّت ما قد تحمله الرياح وابتعد عن الأشجار.")
    io.github.saddexrnx.radardz.core.Danger.HEAT -> s.t("Drink often. Check on children and old people.", "Buvez souvent. Veillez sur les enfants et les personnes âgées.", "اشرب كثيرًا وتفقّد الأطفال وكبار السن.")
    io.github.saddexrnx.radardz.core.Danger.DUST -> s.t("Close the windows. Cover your nose and mouth outside.", "Fermez les fenêtres. Dehors, couvrez-vous le nez et la bouche.", "أغلق النوافذ وغطِّ أنفك وفمك في الخارج.")
    io.github.saddexrnx.radardz.core.Danger.FIRE_WEATHER -> s.t("Don't light any fire outside, not even a barbecue.", "N'allumez aucun feu dehors, même un barbecue.", "لا تُشعل أي نار في الخارج، ولا حتى للشواء.")
}

@Composable
fun WilayaPicker(state: RadarState, s: Strings, onClose: (() -> Unit)?, onPick: (Wilaya) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val list = remember(query, state.ground) { state.ground?.places?.searchWilayas(query).orEmpty() }
    Column(Modifier.fillMaxSize().imePadding().padding(start = 20.dp, end = 20.dp, top = 16.dp), Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PageTitle(s.t("Where do you live?", "Où habitez-vous ?", "أين تسكن؟"), s.t("Your wilaya stays on your phone.", "Votre wilaya reste sur votre téléphone.", "تبقى ولايتك في هاتفك فقط."), Modifier.weight(1f))
            if (onClose != null) RoundButton(Sign.CLOSE, s.close, floating = false, onClick = onClose)
        }
        Field(query, s.t("Name or number", "Nom ou numéro", "الاسم أو الرقم"), { query = it }, sign = Sign.SEARCH)
        LazyColumn(contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 100.dp)) {
            items(list, { it.code }) { w ->
                Press({ onPick(w) }, Modifier.fillMaxWidth().heightIn(min = 54.dp), RoundedCornerShape(14.dp), align = Alignment.CenterStart) {
                    Row(Modifier.padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${w.code}", Modifier.width(44.dp), color = Ink.soft, style = MaterialTheme.typography.bodyLarge)
                        Text(s.wilaya(w), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}

/** Alerts for my wilaya, and the ones that already came. */
@Composable
fun AlertsPage(state: RadarState, s: Strings, onHome: (Wilaya) -> Unit, onAlerts: (Boolean) -> Unit, onOpen: () -> Unit) {
    val context = LocalContext.current
    var refused by remember { mutableStateOf(false) }
    var choosing by rememberSaveable { mutableStateOf(false) }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        refused = !ok
        if (ok) onAlerts(true)
    }
    LaunchedEffect(Unit) {
        while (true) { // an alert can arrive while this list is open
            onOpen()
            delay(3_000)
        }
    }
    if (choosing) {
        BackHandler { choosing = false }
        WilayaPicker(state, s, { choosing = false }) { onHome(it); choosing = false }
        return
    }
    fun turn(on: Boolean) {
        if (on && Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else onAlerts(on)
    }
    ScrollPage {
        PageTitle(s.alerts, modifier = Modifier.padding(bottom = 4.dp))
        Card {
            val home = state.home
            if (home == null) {
                Text(s.t("Choose your wilaya to get alerts", "Choisissez votre wilaya pour recevoir des alertes", "اختر ولايتك لتصلك التنبيهات"), style = MaterialTheme.typography.titleLarge)
                Note(what(s), Modifier.padding(top = 6.dp, bottom = 16.dp))
                MainButton(s.t("Choose my wilaya", "Choisir ma wilaya", "اختيار ولايتي"), Sign.PIN, Modifier.fillMaxWidth()) { choosing = true }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.t("Alerts for ${s.wilaya(home)}", "Alertes pour ${s.wilaya(home)}", "تنبيهات ${s.wilaya(home)}"), style = MaterialTheme.typography.titleLarge)
                    }
                    Switch(
                        state.alerts, ::turn,
                        colors = SwitchDefaults.colors(checkedTrackColor = Ink.green.on, checkedThumbColor = Ink.panel, uncheckedTrackColor = Ink.card, uncheckedBorderColor = Ink.soft, uncheckedThumbColor = Ink.soft),
                    )
                }
                Note(what(s), Modifier.padding(top = 6.dp, bottom = 14.dp))
                QuietButton(s.t("Change wilaya", "Changer de wilaya", "تغيير الولاية"), Sign.PIN, Modifier.fillMaxWidth()) { choosing = true }
            }
            if (refused) Note(
                s.t("Notifications are blocked. Allow them in the phone's settings.", "Les notifications sont bloquées. Autorisez-les dans les réglages.", "الإشعارات محظورة. اسمح بها من إعدادات الهاتف."),
                Modifier.padding(top = 12.dp), Ink.gold.on,
            )
        }
        Heading(s.t("Received", "Alertes reçues", "التنبيهات السابقة"), Modifier.padding(top = 10.dp))
        if (state.notices.isEmpty()) Note(s.t("No alerts yet.", "Aucune alerte pour l'instant.", "لا تنبيهات بعد."))
        state.notices.forEach { n ->
            Card {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        n.icon == "🔥" -> SignTile(Sign.FLAME, Ink.ember)
                        n.icon == "🌍" -> SignTile(Sign.QUAKE, Ink.violet)
                        else -> SignTile(
                            io.github.saddexrnx.radardz.core.Danger.entries.find { it.icon == n.icon }?.sign
                                ?: io.github.saddexrnx.radardz.core.ReportKind.entries.find { it.icon == n.icon }?.sign ?: Sign.BELL,
                            Ink.gold,
                        )
                    }
                    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                        Text(n.title, style = MaterialTheme.typography.titleMedium)
                        Note(n.text)
                        Text(s.ago(n.time, state.now), style = MaterialTheme.typography.labelSmall, color = Ink.soft)
                    }
                }
            }
        }
    }
}

private fun what(s: Strings) = s.t(
    "Possible fires, earthquakes from magnitude 3, dangerous weather, and reports that people confirmed. The app checks about every hour, also when it's closed.",
    "Feux possibles, séismes de magnitude 3 et plus, météo dangereuse et signalements confirmés. Kayen vérifie environ toutes les heures, même fermé.",
    "حرائق محتملة وزلازل بقوة 3 فما فوق وطقس خطير وبلاغات مؤكدة. يتحقق التطبيق كل ساعة تقريبًا حتى وهو مغلق.",
)

/** The numbers first, then help nearby, then what to do. All of it works without internet. */
@Composable
fun EmergencyPage(state: RadarState, s: Strings, onLocate: () -> Unit, onNear: (UsefulKind) -> Unit) {
    val context = LocalContext.current
    var guide by rememberSaveable { mutableStateOf<Guide?>(null) }
    guide?.let { open ->
        BackHandler { guide = null }
        GuidePage(open, s) { guide = null }
        return
    }
    ScrollPage {
        PageTitle(s.emergency)
        val me = state.me
        if (me != null && state.insideAlgeria == true) {
            val place = s.place(state.ground?.places?.nearest(me))
            Note(s.t("You are $place. Say this first.", "Vous êtes $place. Dites-le en premier.", "أنت $place. قل هذا أولًا."), color = Ink.text)
        } else {
            Note(locationProblem(state, s) ?: s.emergencyNote)
            if (state.locating != Locating.SEARCHING && state.insideAlgeria != false) {
                QuietButton(s.t("Show where I am", "Montrer où je suis", "إظهار مكاني"), Sign.LOCATE, Modifier.fillMaxWidth(), onLocate)
            }
        }
        Number("1021", s.civilProtection, s.civilProtectionFor, true) { context.dial("1021") }
        Number("1548", s.police, s.t("In towns", "En ville", "في المدن"), false) { context.dial("1548") }
        Number("1055", s.gendarmerie, s.t("Outside towns, main roads", "Hors des villes, grandes routes", "خارج المدن والطرق الكبرى"), false) { context.dial("1055") }
        Press({ context.shareText(safeText(state, s)) }, Modifier.fillMaxWidth().padding(top = 4.dp), RoundedCornerShape(26.dp), Ink.green.under) {
            Row(Modifier.padding(horizontal = 20.dp, vertical = 17.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
                SignIcon(Sign.SHIELD, 32.dp, Ink.green.on)
                Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                    Text(s.t("Tell my family I'm safe", "Rassurer ma famille", "طمئن عائلتك"), style = MaterialTheme.typography.titleMedium)
                    Text(s.t("By SMS or WhatsApp", "Par SMS ou WhatsApp", "برسالة SMS أو واتساب"), style = MaterialTheme.typography.bodySmall)
                }
                SignIcon(Sign.NEXT, 22.dp, Ink.green.on, modifier = Modifier.turned(Sign.NEXT))
            }
        }
        Heading(s.t("Find near me", "Trouver près de moi", "أقرب مكان"), Modifier.padding(top = 10.dp))
        listOf(
            listOf(UsefulKind.HOSPITAL, UsefulKind.PHARMACY, UsefulKind.RESCUE),
            listOf(UsefulKind.POLICE, UsefulKind.GENDARMERIE, UsefulKind.BLOOD),
        ).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { k -> Help(k.sign, k.tone(), s.useful(k, many = true)) { onNear(k) } }
            }
        }
        Heading(s.t("What to do, works offline", "Que faire ? Disponible hors ligne", "ماذا تفعل؟ يعمل بلا إنترنت"), Modifier.padding(top = 10.dp))
        Guide.entries.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { g -> Help(g.sign, g.tone(), g.title(s)) { guide = g } }
            }
        }
    }
}

@Composable
private fun Number(number: String, name: String, note: String, main: Boolean, onClick: () -> Unit) =
    Press(onClick, Modifier.fillMaxWidth(), RoundedCornerShape(26.dp), if (main) Ink.ember.on else Ink.panel, if (main) Ink.onEmber else Ink.text) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = if (main) 21.dp else 16.dp), Arrangement.spacedBy(16.dp), Alignment.CenterVertically) {
            SignIcon(Sign.PHONE, if (main) 30.dp else 25.dp)
            Column(Modifier.weight(1f), Arrangement.spacedBy(2.dp)) {
                Text(name, style = if (main) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium)
                Text(note, style = MaterialTheme.typography.bodySmall)
            }
            Text(number, style = if (main) MaterialTheme.typography.headlineLarge else MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
        }
    }

@Composable
private fun RowScope.Help(sign: Sign, tone: Tone, name: String, onClick: () -> Unit) =
    Press(onClick, Modifier.weight(1f).heightIn(min = 100.dp), RoundedCornerShape(22.dp), Ink.panel) {
        Column(Modifier.padding(horizontal = 6.dp, vertical = 14.dp), Arrangement.spacedBy(10.dp), Alignment.CenterHorizontally) {
            SignIcon(sign, 28.dp, tone.on)
            Text(name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
        }
    }

/** Short instructions, the same ones Civil Protection services teach. */
enum class Guide(val sign: Sign) {
    GAS(Sign.HOME), QUAKE(Sign.QUAKE), FLOOD(Sign.RAIN), FIRE(Sign.FLAME);

    @Composable
    fun tone() = when (this) { GAS -> Ink.gold; QUAKE -> Ink.violet; FLOOD -> Ink.water; FIRE -> Ink.ember }

    fun title(s: Strings) = when (this) {
        GAS -> s.t("Heater gas", "Gaz du chauffage", "غاز التدفئة")
        QUAKE -> s.t("Earthquake", "Séisme", "زلزال")
        FLOOD -> s.t("Flood", "Inondation", "فيضان")
        FIRE -> s.t("Forest fire", "Feu de forêt", "حريق غابة")
    }

    /** The first pair is for right now, the second one for staying safe. */
    fun steps(s: Strings): List<Pair<String, List<String>>> = when (this) {
        GAS -> listOf(
            s.t("Headache, dizzy or sick near a heater?", "Mal de tête, vertiges ou nausées près d'un chauffage ?", "صداع أو دوخة أو غثيان قرب المدفأة؟") to listOf(
                s.t("Open the windows and doors.", "Ouvrez portes et fenêtres.", "افتح النوافذ والأبواب."),
                s.t("Turn the heater off if you can do it quickly.", "Éteignez le chauffage si vous pouvez le faire vite.", "أطفئ المدفأة إن استطعت فعل ذلك بسرعة."),
                s.t("Get everybody outside, and wake those who sleep.", "Faites sortir tout le monde et réveillez ceux qui dorment.", "أخرج الجميع وأيقظ النائمين."),
                s.t("Call 1021 from outside. Don't go back in.", "Appelez le 1021 depuis l'extérieur. N'y retournez pas.", "اخرج ثم اتصل بـ 1021، ولا تعد إلى الداخل."),
            ),
            s.t("Every winter", "Chaque hiver", "كل شتاء") to listOf(
                s.t("Carbon monoxide has no smell and no colour.", "Le monoxyde de carbone n'a ni odeur ni couleur.", "غاز أحادي أكسيد الكربون بلا رائحة ولا لون."),
                s.t("Have the heater and its pipe checked and cleaned.", "Faites vérifier et ramoner le chauffage et son conduit.", "اطلب من مختص فحص المدفأة وتنظيف مدخنتها."),
                s.t("Never block the air vents.", "Ne bouchez jamais les aérations.", "لا تسدّ فتحات التهوية أبدًا."),
                s.t("Never heat a room with a charcoal burner or a cooker.", "Ne chauffez jamais une pièce avec un brasero ou une cuisinière.", "لا تدفئ البيت أبدًا بالكانون (الفحم) أو بالطابونة."),
            ),
        )
        QUAKE -> listOf(
            s.t("While it shakes", "Pendant la secousse", "أثناء الهزة") to listOf(
                s.t("Inside: get under a strong table and hold on.", "À l'intérieur : abritez-vous sous une table solide et tenez-la.", "في الداخل: احتمِ تحت طاولة متينة وتمسّك بها."),
                s.t("Protect your head. Stay away from windows.", "Protégez votre tête et éloignez-vous des fenêtres.", "احمِ رأسك وابتعد عن النوافذ."),
                s.t("Don't run to the stairs or use the lift.", "Ne courez pas vers les escaliers et ne prenez pas l'ascenseur.", "لا تركض نحو السلالم ولا تستعمل المصعد."),
                s.t("Outside: move away from buildings and cables.", "Dehors : éloignez-vous des bâtiments et des câbles.", "في الخارج: ابتعد عن المباني والأسلاك."),
            ),
            s.t("After it stops", "Après la secousse", "بعد توقفها") to listOf(
                s.t("Turn off gas, electricity and water.", "Coupez le gaz, l'électricité et l'eau.", "اقطع الغاز والكهرباء والماء."),
                s.t("Go out carefully, to an open place.", "Sortez prudemment vers un lieu dégagé.", "اخرج بحذر إلى مكان مفتوح."),
                s.t("Expect more shaking. Stay out of damaged buildings.", "D'autres secousses sont possibles. N'entrez pas dans les bâtiments abîmés.", "توقّع هزات أخرى ولا تدخل المباني المتضررة."),
                s.t("Send a message rather than calling, to keep lines free.", "Envoyez un message plutôt que d'appeler, pour laisser les lignes libres.", "أرسل رسالة بدل الاتصال لتبقى الخطوط متاحة."),
            ),
        )
        FLOOD -> listOf(
            s.t("Water is rising", "L'eau monte", "الماء يرتفع") to listOf(
                s.t("Go up, to a higher floor or higher ground.", "Montez à l'étage ou sur une hauteur.", "اصعد إلى طابق أعلى أو مكان مرتفع."),
                s.t("Never cross moving water, on foot or by car.", "Ne traversez jamais l'eau qui coule, à pied ou en voiture.", "لا تعبر المياه الجارية أبدًا، مشيًا أو بالسيارة."),
                s.t("Leave oueds, underpasses and basements at once.", "Quittez tout de suite oueds, trémies et sous-sols.", "غادر الأودية والأنفاق والأقبية فورًا."),
                s.t("In a car that stalls in water, get out and go up.", "Si la voiture cale dans l'eau, sortez et gagnez un point haut.", "إذا توقفت السيارة في الماء فاخرج واصعد."),
            ),
            s.t("Before and after", "Avant et après", "قبلها وبعدها") to listOf(
                s.t("Don't park or camp in a dry oued. Water arrives in minutes.", "Ne stationnez pas et ne campez pas dans un oued à sec. L'eau arrive en quelques minutes.", "لا توقف سيارتك ولا تخيّم في وادٍ جاف. قد يصل الماء في دقائق."),
                s.t("Switch off the electricity if you can reach it dry.", "Coupez l'électricité si vous pouvez l'atteindre sans toucher l'eau.", "اقطع الكهرباء إن استطعت الوصول إليها دون لمس الماء."),
                s.t("Don't drink tap water until it's said to be safe.", "Ne buvez pas l'eau du robinet avant confirmation.", "لا تشرب ماء الحنفية حتى يُعلن أنه آمن."),
            ),
        )
        FIRE -> listOf(
            s.t("A fire is near", "Un feu est proche", "حريق قريب") to listOf(
                s.t("Call 1021. Say the place, the wind and who is in danger.", "Appelez le 1021. Dites le lieu, le vent et qui est en danger.", "اتصل بـ 1021 واذكر المكان والرياح ومن في خطر."),
                s.t("Leave early, when told to or when smoke comes near.", "Partez tôt, dès qu'on vous le demande ou que la fumée approche.", "غادر باكرًا إذا طُلب منك ذلك أو اقترب الدخان."),
                s.t("Move away from the smoke, to bare or already burnt ground. Not uphill.", "Éloignez-vous de la fumée, vers un sol nu ou déjà brûlé. Ne montez pas la pente.", "ابتعد عن الدخان نحو أرض جرداء أو محترقة، ولا تصعد المنحدر."),
                s.t("Cover your nose and mouth with a damp cloth.", "Couvrez nez et bouche d'un linge humide.", "غطِّ أنفك وفمك بقماش مبلل."),
            ),
            s.t("If you can't leave", "Si vous ne pouvez pas partir", "إذا تعذّرت المغادرة") to listOf(
                s.t("Go into a solid house. Close doors, shutters and vents.", "Entrez dans une maison solide. Fermez portes, volets et aérations.", "ادخل بيتًا متينًا وأغلق الأبواب والنوافذ والفتحات."),
                s.t("Put wet cloths under the doors.", "Mettez des linges mouillés sous les portes.", "ضع أقمشة مبللة تحت الأبواب."),
                s.t("In a car, close the windows and switch on the lights.", "En voiture, fermez les vitres et allumez les phares.", "في السيارة أغلق النوافذ وأشعل الأضواء."),
            ),
        )
    }
}

@Composable
private fun GuidePage(g: Guide, s: Strings, onBack: () -> Unit) = ScrollPage {
    val context = LocalContext.current
    Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        RoundButton(Sign.BACK, s.t("Back", "Retour", "رجوع"), floating = false, onClick = onBack)
        PageTitle(g.title(s), modifier = Modifier.weight(1f))
    }
    g.steps(s).forEachIndexed { part, (title, steps) ->
        Card(color = if (part == 0) g.tone().under else Ink.panel) {
            Heading(title)
            steps.forEachIndexed { i, step ->
                Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(12.dp)) {
                    Text(if (part == 0) "${i + 1}" else "·", Modifier.width(18.dp), color = g.tone().on, style = MaterialTheme.typography.titleMedium)
                    Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (part == 0) MainButton(s.t("Call 1021", "Appeler le 1021", "اتصل بـ 1021"), Sign.PHONE, Modifier.fillMaxWidth(), Ink.ember.on, Ink.onEmber) { context.dial("1021") }
    }
}
