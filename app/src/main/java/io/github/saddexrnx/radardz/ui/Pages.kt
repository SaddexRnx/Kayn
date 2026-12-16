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
                        n.icon == io.github.saddexrnx.radardz.data.AlertWorker.COLD_ICON -> SignTile(Sign.HOME, Ink.gold)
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
fun EmergencyPage(
    state: RadarState, s: Strings, help: HelpPage?, onHelp: (HelpPage?) -> Unit, onLocate: () -> Unit, onNear: (UsefulKind) -> Unit,
    onFamily: (List<io.github.saddexrnx.radardz.data.Contact>) -> Unit, onCard: (io.github.saddexrnx.radardz.data.MedicalCard) -> Unit,
) {
    val context = LocalContext.current
    var guide by rememberSaveable { mutableStateOf<Guide?>(null) }
    guide?.let { open ->
        BackHandler { guide = null }
        GuidePage(open, s) { guide = null }
        return
    }
    help?.let { open ->
        val back = { onHelp(null) }
        BackHandler(onBack = back)
        when (open) {
            HelpPage.FAMILY -> FamilyPage(state, s, onFamily, onLocate, back)
            HelpPage.SPEAK -> SpeakPage(state, s, onLocate, back)
            HelpPage.CARD -> CardPage(state, s, onCard, back)
        }
        return
    }
    ScrollPage {
        PageTitle(s.emergency)
        WhereIAm(state, s, onLocate)
        Number("1021", s.civilProtection, s.civilProtectionFor, true) { context.dial("1021") }
        Number("1548", s.police, s.t("In towns", "En ville", "في المدن"), false) { context.dial("1548") }
        Number("1055", s.gendarmerie, s.t("Outside towns, main roads", "Hors des villes, grandes routes", "خارج المدن والطرق الكبرى"), false) { context.dial("1055") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Help(Sign.SHIELD, Ink.green, s.t("Tell my family", "Prévenir ma famille", "أخبر عائلتي")) { onHelp(HelpPage.FAMILY) }
            Help(Sign.DEAF, Ink.green, s.t("I can't speak", "Je ne peux pas parler", "لا أستطيع الكلام")) { onHelp(HelpPage.SPEAK) }
            Help(Sign.HOSPITAL, Ink.green, s.t("Medical card", "Fiche médicale", "بطاقتي الطبية")) { onHelp(HelpPage.CARD) }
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
        Heading(s.t("First aid", "Premiers secours", "الإسعافات الأولية"), Modifier.padding(top = 10.dp))
        Guides(Guide.entries.filter { it.firstAid }, s) { guide = it }
        Heading(s.t("What to do, works offline", "Que faire ? Disponible hors ligne", "ماذا تفعل؟ يعمل بلا إنترنت"), Modifier.padding(top = 10.dp))
        Guides(Guide.entries.filter { !it.firstAid }, s) { guide = it }
        Heading(s.t("More numbers", "Autres numéros", "أرقام أخرى"), Modifier.padding(top = 10.dp))
        Number("1054", s.t("Coast guard", "Garde-côtes", "حرس السواحل"), s.t("Danger at sea", "Danger en mer", "خطر في البحر"), false) { context.dial("1054") }
        Number("104", s.t("Missing child", "Enfant disparu", "طفل مفقود"), s.t("Disappearance or kidnapping", "Disparition ou enlèvement", "اختفاء أو اختطاف"), false) { context.dial("104") }
    }
}

@Composable
private fun Guides(list: List<Guide>, s: Strings, onOpen: (Guide) -> Unit) = list.chunked(3).forEach { row ->
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        row.forEach { g -> Help(g.sign, g.tone(), g.title(s)) { onOpen(g) } }
        repeat(3 - row.size) { androidx.compose.foundation.layout.Spacer(Modifier.weight(1f)) }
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
enum class Guide(val sign: Sign, val firstAid: Boolean = false) {
    CPR(Sign.HEART, true), BLEEDING(Sign.DROP, true), CHOKING(Sign.WIND, true), BURN(Sign.FLAME, true), SCORPION(Sign.SCORPION, true), DROWNING(Sign.RAIN, true),
    GAS(Sign.HOME), QUAKE(Sign.QUAKE), FLOOD(Sign.RAIN), FIRE(Sign.FLAME);

    @Composable
    fun tone() = when (this) { CPR, BLEEDING, CHOKING, BURN, SCORPION -> Ink.ember; DROWNING -> Ink.water; GAS -> Ink.gold; QUAKE -> Ink.violet; FLOOD -> Ink.water; FIRE -> Ink.ember }

    fun title(s: Strings) = when (this) {
        CPR -> s.t("Not breathing", "Ne respire pas", "لا يتنفس")
        BLEEDING -> s.t("Heavy bleeding", "Saignement grave", "نزيف شديد")
        CHOKING -> s.t("Choking", "Étouffement", "اختناق بالطعام")
        BURN -> s.t("Burn", "Brûlure", "حرق")
        SCORPION -> s.t("Scorpion", "Scorpion", "لسعة عقرب")
        DROWNING -> s.t("Drowning", "Noyade", "غرق")
        GAS -> s.t("Heater gas", "Gaz du chauffage", "غاز التدفئة")
        QUAKE -> s.t("Earthquake", "Séisme", "زلزال")
        FLOOD -> s.t("Flood", "Inondation", "فيضان")
        FIRE -> s.t("Forest fire", "Feu de forêt", "حريق غابة")
    }

    /** The first pair is for right now, the second one for staying safe. */
    fun steps(s: Strings): List<Pair<String, List<String>>> = when (this) {
        // Resuscitation Council UK and ERC 2025, NHS, Red Cross. Scorpion: Institut Pasteur d'Algérie.
        CPR -> listOf(
            s.t("Doesn't react and doesn't breathe normally", "Ne réagit pas et ne respire pas normalement", "لا يستجيب ولا يتنفس بشكل طبيعي") to listOf(
                s.t("Call 1021 and put the phone on speaker.", "Appelez le 1021 et mettez le haut-parleur.", "اتصل بـ 1021 وشغّل مكبّر الصوت."),
                s.t("Lay the person on their back, on something hard.", "Allongez la personne sur le dos, sur une surface dure.", "مدّده على ظهره فوق سطح صلب."),
                s.t("Put both hands, one on the other, on the middle of the chest.", "Posez vos deux mains l'une sur l'autre, au milieu de la poitrine.", "ضع يديك فوق بعضهما في وسط الصدر."),
                s.t("Push hard, 5 to 6 cm down, about 2 times a second. Let the chest come back up each time.", "Appuyez fort, de 5 à 6 cm, environ 2 fois par seconde. Laissez la poitrine remonter à chaque fois.", "اضغط بقوة بعمق 5 إلى 6 سم، نحو مرتين في الثانية، واترك الصدر يرتفع بعد كل ضغطة."),
                s.t("Don't stop until help arrives. Take turns if you are two.", "N'arrêtez pas avant l'arrivée des secours. À deux, relayez-vous.", "لا تتوقف حتى تصل النجدة. إن كنتما اثنين فتناوبا."),
            ),
            s.t("Good to know", "À savoir", "من المهم أن تعرف") to listOf(
                s.t("Short, noisy gasps aren't normal breathing.", "Des râles courts et bruyants ne sont pas une respiration normale.", "الشهقات القصيرة ذات الصوت ليست تنفسًا طبيعيًا."),
                s.t("For a small child push with one hand, for a baby with two fingers, about a third of the chest down.", "Pour un petit enfant, une seule main ; pour un bébé, deux doigts. Enfoncez d'un tiers de la poitrine.", "للطفل الصغير استعمل يدًا واحدة، وللرضيع إصبعين، واضغط نحو ثلث عمق الصدر."),
            ),
        )
        BLEEDING -> listOf(
            s.t("Blood flows and doesn't stop", "Le sang coule sans s'arrêter", "الدم يسيل ولا يتوقف") to listOf(
                s.t("Press hard on the wound with a clean cloth, or with your hand.", "Appuyez fort sur la plaie avec un linge propre, ou avec la main.", "اضغط بقوة على الجرح بقماش نظيف أو بيدك."),
                s.t("Call 1021. Keep pressing while you talk.", "Appelez le 1021 sans relâcher la pression.", "اتصل بـ 1021 وأنت تواصل الضغط."),
                s.t("If blood comes through, add another cloth on top. Don't remove the first.", "Si le sang traverse, ajoutez un linge par-dessus. Ne retirez pas le premier.", "إذا نفذ الدم فأضف قماشًا فوقه ولا تنزع الأول."),
                s.t("Lay the person down and keep them warm.", "Allongez la personne et gardez-la au chaud.", "مدّد المصاب وأبقه دافئًا."),
            ),
            s.t("Don't", "À ne pas faire", "لا تفعل") to listOf(
                s.t("Don't pull out something stuck in the wound. Press around it.", "Ne retirez pas un objet planté. Appuyez autour.", "لا تنزع شيئًا مغروزًا في الجرح. اضغط حوله."),
                s.t("Don't give food or drink.", "Ne donnez ni à manger ni à boire.", "لا تعطه طعامًا ولا شرابًا."),
            ),
        )
        CHOKING -> listOf(
            s.t("Can't speak, cough or breathe", "Ne peut ni parler, ni tousser, ni respirer", "لا يستطيع الكلام ولا السعال ولا التنفس") to listOf(
                s.t("Lean the person forward and hit 5 times between the shoulder blades with the heel of your hand.", "Penchez la personne en avant et donnez 5 claques dans le dos, entre les omoplates, avec le talon de la main.", "أمِله إلى الأمام واضربه 5 مرات بين الكتفين بأسفل راحة يدك."),
                s.t("Still blocked: from behind, put a fist above the navel, hold it with the other hand and pull in and up 5 times.", "Toujours bloqué : placez-vous derrière, le poing au-dessus du nombril, l'autre main dessus, et tirez 5 fois vers vous et vers le haut.", "إن بقي مختنقًا: قف خلفه، ضع قبضتك فوق السرة وأمسكها باليد الأخرى واسحب 5 مرات نحوك وإلى الأعلى."),
                s.t("Call 1021 and repeat 5 and 5 until it comes out.", "Appelez le 1021 et alternez 5 et 5 jusqu'à ce que ça sorte.", "اتصل بـ 1021 وكرّر 5 ثم 5 حتى يخرج الشيء."),
                s.t("If they collapse and don't breathe, start pushing on the chest.", "Si la personne s'effondre et ne respire plus, commencez le massage cardiaque.", "إذا سقط ولم يعد يتنفس فابدأ الضغط على الصدر."),
            ),
            s.t("Baby under one year", "Bébé de moins d'un an", "رضيع أقل من سنة") to listOf(
                s.t("Face down on your arm, head lower than the body: 5 blows between the shoulder blades.", "À plat ventre sur votre bras, la tête plus basse : 5 claques entre les omoplates.", "على بطنه فوق ذراعك ورأسه إلى الأسفل: 5 ضربات بين الكتفين."),
                s.t("Then on the back: 5 pushes in the middle of the chest with two fingers. Never on the belly.", "Puis sur le dos : 5 pressions au milieu de la poitrine avec deux doigts. Jamais sur le ventre.", "ثم على ظهره: 5 ضغطات بإصبعين في وسط الصدر. لا تضغط على البطن أبدًا."),
                s.t("If they can still cough, let them cough.", "S'il tousse encore, laissez-le tousser.", "إن كان لا يزال يسعل فدعه يسعل."),
            ),
        )
        BURN -> listOf(
            s.t("Right away", "Tout de suite", "فورًا") to listOf(
                s.t("Cool it under cool running water for 20 minutes.", "Refroidissez sous l'eau courante fraîche pendant 20 minutes.", "برّد الحرق تحت ماء جارٍ بارد (غير مثلج) لمدة 20 دقيقة."),
                s.t("Take off rings and clothes near it, but not what sticks to the skin.", "Retirez bagues et vêtements autour, mais pas ce qui colle à la peau.", "انزع الخواتم والملابس القريبة، لكن لا تنزع ما التصق بالجلد."),
                s.t("Cover it loosely with cling film or a clean cloth.", "Couvrez sans serrer avec du film alimentaire ou un linge propre.", "غطّه دون شدّ بغلاف بلاستيكي للطعام أو قماش نظيف."),
                s.t("See a doctor if it's bigger than a hand, on the face, hands or genitals, or if it's a child.", "Voyez un médecin si la brûlure dépasse la taille d'une main, touche le visage, les mains ou les parties intimes, ou s'il s'agit d'un enfant.", "راجع الطبيب إن كان الحرق أكبر من كف اليد أو في الوجه أو اليدين أو الأعضاء الحساسة، أو كان المصاب طفلًا."),
            ),
            s.t("Don't", "À ne pas faire", "لا تفعل") to listOf(
                s.t("No ice, toothpaste, butter, oil or coffee.", "Pas de glace, dentifrice, beurre, huile ni café.", "لا ثلج ولا معجون أسنان ولا زبدة ولا زيت ولا قهوة."),
                s.t("Don't break the blisters.", "Ne percez pas les cloques.", "لا تفقأ الفقاعات."),
            ),
        )
        SCORPION -> listOf(
            s.t("After a sting", "Après une piqûre", "بعد اللسعة") to listOf(
                s.t("Calm the person. They shouldn't run or walk far.", "Calmez la personne. Elle ne doit pas courir.", "هدّئ المصاب ولا تدعه يركض."),
                s.t("Go to the nearest health centre as fast as you can, even if it hardly hurts. Children first.", "Allez au centre de santé le plus proche, le plus vite possible, même si la douleur est faible. Surtout pour un enfant.", "اذهب إلى أقرب مركز صحي بأسرع ما يمكن حتى لو كان الألم خفيفًا، خاصة إن كان طفلًا."),
                s.t("Too far or getting worse? Call 1021.", "Trop loin, ou l'état s'aggrave ? Appelez le 1021.", "المركز بعيد أو الحالة تسوء؟ اتصل بـ 1021."),
            ),
            s.t("Don't", "À ne pas faire", "لا تفعل") to listOf(
                s.t("Don't cut, don't suck, don't tie the arm or leg.", "Pas d'incision, pas de succion, pas de garrot.", "لا تجرح مكان اللسعة ولا تمصّه ولا تربط الطرف."),
                s.t("No black stone and no butane gas.", "Ni pierre noire ni gaz butane.", "لا تستعمل الحجر الأسود ولا غاز البوتان."),
                s.t("To avoid it: shake your shoes and clothes, and don't lay babies on the ground.", "Pour l'éviter : secouez chaussures et vêtements, ne posez pas les bébés au sol.", "للوقاية: انفض الأحذية والملابس ولا تضع الرضّع على الأرض."),
            ),
        )
        DROWNING -> listOf(
            s.t("Someone is in trouble in the water", "Quelqu'un est en difficulté dans l'eau", "شخص في خطر في الماء") to listOf(
                s.t("Call 1021, or 1054 at sea.", "Appelez le 1021, ou le 1054 en mer.", "اتصل بـ 1021، أو بـ 1054 في البحر."),
                s.t("Throw something that floats, or reach out a rope or a branch. Don't jump in if you aren't trained.", "Lancez un objet qui flotte, ou tendez une corde ou une branche. Ne sautez pas si vous n'êtes pas formé.", "ارمِ له شيئًا يطفو أو مدّ له حبلًا أو غصنًا. لا تقفز إن لم تكن مدرّبًا."),
                s.t("Out of the water and not breathing normally: push on the chest, as under \"Not breathing\".", "Sortie de l'eau sans respiration normale : massage cardiaque, voir « Ne respire pas ».", "إن خرج ولا يتنفس بشكل طبيعي: اضغط على الصدر كما في «لا يتنفس»."),
                s.t("Breathing: dry, warm, lying on the side, and to a doctor, even if they feel fine.", "Elle respire : séchez-la, réchauffez-la, couchez-la sur le côté et consultez, même si elle va bien.", "إن كان يتنفس: جفّفه ودفّئه ومدّده على جانبه وخذه إلى الطبيب حتى لو بدا بخير."),
            ),
            s.t("Every summer", "Chaque été", "كل صيف") to listOf(
                s.t("Never swim in dams, ponds or oueds. The mud holds you.", "Ne nagez jamais dans les barrages, mares ou oueds. La vase vous retient.", "لا تسبح أبدًا في السدود والبرك والأودية، فالوحل يشدّك إلى القاع."),
                s.t("Swim where there are lifeguards, and watch children every second.", "Baignez-vous sur une plage surveillée et ne quittez pas les enfants des yeux.", "اسبح في شاطئ محروس ولا تغفل عن الأطفال لحظة."),
            ),
        )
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
        if (part == 1 && g.firstAid) Note(s.t("A short reminder. It doesn't replace a first aid course.", "Un simple rappel, qui ne remplace pas une formation aux premiers secours.", "تذكير مختصر لا يعوّض دورة في الإسعافات الأولية."))
        if (part == 0) MainButton(s.t("Call 1021", "Appeler le 1021", "اتصل بـ 1021"), Sign.PHONE, Modifier.fillMaxWidth(), Ink.ember.on, Ink.onEmber) { context.dial("1021") }
    }
}
