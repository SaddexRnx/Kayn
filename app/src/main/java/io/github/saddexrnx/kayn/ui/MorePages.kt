package io.github.saddexrnx.kayn.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.kayn.KaynState
import io.github.saddexrnx.kayn.core.LatLng
import io.github.saddexrnx.kayn.data.Layer
import io.github.saddexrnx.kayn.data.MapLook
import io.github.saddexrnx.kayn.data.Shade

/** Where Kayn can be downloaded, with its privacy page. */
const val SITE = "https://kayn.sdxrnx.xyz"

@Composable
fun SearchPage(state: KaynState, s: Strings, onClose: () -> Unit, onPick: (LatLng, Double) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val places = state.ground?.places
    val wilayas = remember(query, places) { places?.searchWilayas(query).orEmpty() }
    val communes = remember(query, places) { places?.searchCommunes(query).orEmpty() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().imePadding().padding(start = 16.dp, end = 16.dp, top = 12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            RoundButton(Sign.BACK, s.t("Back", "Retour", "رجوع"), floating = false, onClick = onClose)
            Field(query, s.searchHint, { query = it }, Modifier.weight(1f).focusRequester(focus))
        }
        LazyColumn(Modifier.padding(top = 8.dp)) {
            if (wilayas.isEmpty() && communes.isEmpty()) item { Note(s.nothingFound, Modifier.padding(16.dp)) }
            if (wilayas.isNotEmpty()) item { Heading(s.wilayas, Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)) }
            items(wilayas, { "w${it.code}" }) { w ->
                Place(s.wilaya(w), w.code.toString()) { onPick(w.at, if (w.at.lat < 33) 6.5 else 8.0) }
            }
            if (communes.isNotEmpty()) item { Heading(s.communes, Modifier.padding(start = 4.dp, top = 16.dp, bottom = 4.dp)) }
            items(communes) { c ->
                Place(if (s.language == Language.ARABIC) c.nameAr else c.nameFr, s.wilaya(c.wilaya)) { onPick(c.at, 10.5) }
            }
        }
    }
}

@Composable
private fun Place(name: String, note: String, onClick: () -> Unit) =
    Press(onClick, Modifier.fillMaxWidth().heightIn(min = 52.dp), RoundedCornerShape(14.dp)) {
        Row(Modifier.padding(horizontal = 4.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
        }
    }

/** The look of the map, what is on it, and what the colours mean. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapSheet(state: KaynState, s: Strings, onLook: (MapLook) -> Unit, onToggle: (Layer) -> Unit) = Column(
    Modifier.heightIn(max = 640.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(start = 20.dp, end = 20.dp, bottom = 20.dp),
) {
    Text(s.map, style = MaterialTheme.typography.headlineMedium)
    Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp)) {
        Choice(s.t("Simple", "Simple", "بسيطة"), state.look == MapLook.DARK, Modifier.weight(1f)) { onLook(MapLook.DARK) }
        Choice(s.t("Streets", "Rues", "شوارع"), state.look == MapLook.LIGHT, Modifier.weight(1f)) { onLook(MapLook.LIGHT) }
        Choice(s.t("Satellite", "Satellite", "قمر صناعي"), state.look == MapLook.SPACE, Modifier.weight(1f)) { onLook(MapLook.SPACE) }
    }
    if (state.look == MapLook.SPACE) Note(
        s.t(
            "NASA's photo of ${spacePhotoDay()}. Big smoke and sandstorms show up on it. It gets blurry when you zoom in.",
            "Photo de la NASA du ${spacePhotoDay()}. On y voit les grandes fumées et les vents de sable. Elle devient floue en zoomant.",
            "صورة ناسا ليوم ${spacePhotoDay()}. تظهر فيها أعمدة الدخان الكبيرة والزوابع الرملية. تصبح ضبابية عند التكبير.",
        ),
        Modifier.padding(top = 12.dp),
    )
    Gap(10.dp)
    Toggle(Sign.FLAME, Ink.ember, s.t("Fires", "Feux", "الحرائق"), Layer.FIRES, state, onToggle)
    Toggle(Sign.WIND, Ink.gold, s.t("Weather", "Météo", "الطقس"), Layer.WEATHER, state, onToggle)
    Toggle(Sign.QUAKE, Ink.violet, s.t("Earthquakes", "Séismes", "الزلازل"), Layer.QUAKES, state, onToggle)
    Toggle(Sign.PIN, Ink.green, s.t("Reports from people", "Signalements des habitants", "بلاغات الناس"), Layer.REPORTS, state, onToggle)
    Toggle(Sign.FACTORY, Tone(Ink.palette.usual, Ink.card), s.t("Gas flares and factories", "Torchères et usines", "شعلات الغاز والمصانع"), Layer.HEAT, state, onToggle)
    Heading(s.t("Age of a fire", "Âge d'un feu", "عمر الحريق"), Modifier.padding(top = 16.dp, bottom = 8.dp))
    Legend(Ink.ember.on, s.t("Less than 6 hours", "Moins de 6 h", "أقل من 6 ساعات"))
    Legend(Ink.palette.older, s.t("6 to 12 hours", "6 à 12 h", "من 6 إلى 12 ساعة"))
    Legend(Ink.gold.on, s.t("12 to 24 hours", "12 à 24 h", "من 12 إلى 24 ساعة"))
}

@Composable
private fun Toggle(sign: Sign, tone: Tone, name: String, layer: Layer, state: KaynState, onToggle: (Layer) -> Unit) =
    Press({ onToggle(layer) }, Modifier.fillMaxWidth(), RoundedCornerShape(16.dp)) {
        Row(Modifier.padding(vertical = 7.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
            SignTile(sign, tone, 42.dp)
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Switch(
                layer in state.layers, { onToggle(layer) },
                colors = SwitchDefaults.colors(checkedTrackColor = Ink.green.on, checkedThumbColor = Ink.panel, uncheckedTrackColor = Ink.card, uncheckedBorderColor = Ink.soft, uncheckedThumbColor = Ink.soft),
            )
        }
    }

@Composable
private fun Legend(color: Color, text: String) = Row(Modifier.padding(vertical = 5.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
    Box(Modifier.size(15.dp).clip(CircleShape).background(color))
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsPage(
    state: KaynState, s: Strings, onBack: () -> Unit, onLanguage: (Language) -> Unit, onShade: (Shade) -> Unit,
    onBigText: (Boolean) -> Unit, onAlerts: () -> Unit, onLocation: () -> Unit, onForget: () -> Unit,
) = ScrollPage {
    val context = LocalContext.current
    var forgetting by remember { mutableStateOf(false) }
    Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(14.dp), Alignment.CenterVertically) {
        RoundButton(Sign.BACK, s.t("Back", "Retour", "رجوع"), floating = false, onClick = onBack)
        PageTitle(s.t("Settings", "Réglages", "الإعدادات"), modifier = Modifier.weight(1f))
    }
    Card {
        Heading(s.t("Language", "Langue", "اللغة"), Modifier.padding(bottom = 12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { Choice(it.label, state.language == it) { onLanguage(it) } }
        }
        Heading(s.t("Look", "Apparence", "المظهر"), Modifier.padding(top = 20.dp, bottom = 12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice(s.t("Like the phone", "Comme le téléphone", "حسب الهاتف"), state.shade == Shade.AUTO) { onShade(Shade.AUTO) }
            Choice(s.t("Dark", "Sombre", "داكن"), state.shade == Shade.DARK) { onShade(Shade.DARK) }
            Choice(s.t("White", "Clair", "فاتح"), state.shade == Shade.LIGHT) { onShade(Shade.LIGHT) }
        }
        Heading(s.t("Text size", "Taille du texte", "حجم الخط"), Modifier.padding(top = 20.dp, bottom = 12.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Choice(s.t("Normal", "Normale", "عادي"), !state.bigText) { onBigText(false) }
            Choice(s.t("Large", "Grande", "كبير"), state.bigText) { onBigText(true) }
        }
    }
    Card {
        Heading(s.t("Alerts", "Alertes", "التنبيهات"))
        Note(
            state.home?.let { h ->
                if (state.alerts) s.t("On, for ${s.wilaya(h)}", "Activées pour ${s.wilaya(h)}", "مفعّلة لولاية ${s.wilaya(h)}")
                else s.t("Off. Wilaya: ${s.wilaya(h)}", "Désactivées. Wilaya : ${s.wilaya(h)}", "متوقفة. الولاية: ${s.wilaya(h)}")
            } ?: s.t("Off. No wilaya chosen yet.", "Désactivées. Aucune wilaya choisie.", "متوقفة. لم تختر ولاية بعد."),
            Modifier.padding(top = 6.dp, bottom = 12.dp),
        )
        QuietButton(s.t("Alerts and my wilaya", "Alertes et ma wilaya", "التنبيهات وولايتي"), Sign.BELL, Modifier.fillMaxWidth(), onAlerts)
    }
    Heading(s.t("Permissions", "Autorisations", "الأذونات"), Modifier.padding(top = 8.dp))
    Permissions(s, onLocation)
    Card {
        Heading(s.t("My data", "Mes données", "بياناتي"))
        Note(
            s.t(
                "Your family, medical card and history are kept only on this phone. Reports you send are public and disappear by themselves.",
                "Votre famille, votre fiche médicale et votre historique restent sur ce téléphone. Les signalements envoyés sont publics et s'effacent d'eux-mêmes.",
                "عائلتك وبطاقتك الطبية وسجلّك تبقى في هذا الهاتف فقط. البلاغات التي ترسلها علنية وتختفي من تلقاء نفسها.",
            ),
            Modifier.padding(top = 6.dp, bottom = 12.dp),
        )
        if (!forgetting) QuietButton(s.t("Delete my data", "Effacer mes données", "حذف بياناتي"), Sign.TRASH, Modifier.fillMaxWidth()) { forgetting = true }
        else {
            Note(s.t("Delete family, medical card, alerts and history?", "Effacer famille, fiche médicale, alertes et historique ?", "حذف العائلة والبطاقة الطبية والتنبيهات والسجل؟"), color = Ink.ember.on)
            Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
                QuietButton(s.t("Cancel", "Annuler", "إلغاء"), modifier = Modifier.weight(1f)) { forgetting = false }
                MainButton(s.t("Delete", "Effacer", "حذف"), Sign.TRASH, Modifier.weight(1f), Ink.ember.on, Ink.onEmber) { onForget(); forgetting = false }
            }
        }
    }
    Card {
        Heading(s.aboutTitle)
        s.aboutText.forEach { Note(it, Modifier.padding(top = 10.dp)) }
        Note(s.t("Version", "Version", "الإصدار") + " " + io.github.saddexrnx.kayn.BuildConfig.VERSION_NAME + " " + s.beta, Modifier.padding(top = 10.dp))
        Note(
            s.t("This is a test version. Something wrong or missing? Tell us, it helps a lot.", "Ceci est une version d'essai. Un problème ou un manque ? Dites-le-nous, ça aide beaucoup.", "هذه نسخة تجريبية. هل هناك خلل أو شيء ناقص؟ أخبرنا، فهذا يساعد كثيرًا."),
            Modifier.padding(top = 6.dp, bottom = 12.dp),
        )
        QuietButton(s.t("Report a problem on Telegram", "Signaler un problème sur Telegram", "أبلغ عن مشكلة على تيليغرام"), Sign.SHARE, Modifier.fillMaxWidth()) {
            context.open(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("https://t.me/Saddex_x")))
        }
        Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
            QuietButton(s.t("Share Kayn", "Partager Kayn", "شارك Kayn"), Sign.SHARE, Modifier.weight(1f)) {
                context.shareText(s.t("Kayn shows fires, earthquakes, weather and water or power cuts near you in Algeria. Free: ", "Kayn montre les feux, séismes, la météo et les coupures près de chez vous en Algérie. Gratuit : ", "يعرض Kayn الحرائق والزلازل والطقس وانقطاع الماء والكهرباء قربك في الجزائر. مجاني: ") + SITE)
            }
            QuietButton(s.t("Privacy", "Confidentialité", "الخصوصية"), Sign.SHIELD, Modifier.weight(1f)) {
                context.open(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("$SITE/privacy")))
            }
        }
    }
    Card {
        Heading(s.t("When a sign appears", "Quand un signe apparaît", "متى تظهر العلامات؟"))
        Note(
            s.t(
                "Weather signs appear from 40° heat, 70 km/h gusts, 25 mm of rain in a day or 400 µg/m³ of dust. They count as strong from 45°, 90 km/h, 50 mm or 1000 µg/m³. Fire risk is a simple estimate from heat, dryness and wind. None of this is an official warning.",
                "Les signes météo apparaissent à partir de 40°, de rafales de 70 km/h, de 25 mm de pluie par jour ou de 400 µg/m³ de poussière. Ils sont forts à partir de 45°, 90 km/h, 50 mm ou 1000 µg/m³. Le risque de feu est une estimation simple selon la chaleur, la sécheresse et le vent. Rien de tout cela n'est une alerte officielle.",
                "تظهر علامات الطقس ابتداءً من 40° أو هبات 70 كم/س أو 25 مم من المطر في اليوم أو 400 µg/m³ من الغبار، وتُعد قوية من 45° أو 90 كم/س أو 50 مم أو 1000 µg/m³. خطر الحرائق تقدير بسيط من الحرارة والجفاف والرياح. لا شيء من هذا إنذار رسمي.",
            ),
            Modifier.padding(top = 10.dp),
        )
    }
    Card {
        Heading(s.t("Sources", "Sources", "المصادر"), Modifier.padding(bottom = 8.dp))
        state.satellites.forEach { sat ->
            Note(sat.newest?.let { "${sat.name}: ${clock(context, it, s)}" } ?: s.noDataFrom(sat.name))
        }
        Text(
            "NASA FIRMS, NASA GIBS\nEMSC, USGS\nWeather data by Open-Meteo.com (CC BY 4.0), CAMS\nOpenFreeMap © OpenMapTiles, data from © OpenStreetMap contributors\nGeoNames, Natural Earth\nIBM Plex Sans Arabic (SIL Open Font License)",
            Modifier.padding(top = 10.dp), color = Ink.soft,
            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Ltr),
        )
    }
}
