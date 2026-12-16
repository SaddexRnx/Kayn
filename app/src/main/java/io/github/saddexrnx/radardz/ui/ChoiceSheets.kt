package io.github.saddexrnx.radardz.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.ReportKind
import io.github.saddexrnx.radardz.core.Wilaya
import io.github.saddexrnx.radardz.data.Layer
import io.github.saddexrnx.radardz.data.MapLook
import io.github.saddexrnx.radardz.data.Settings
import kotlinx.coroutines.delay

@Composable
internal fun Choice(label: String, selected: Boolean, onClick: () -> Unit) = FilterChip(
    selected = selected,
    onClick = onClick,
    label = { Text(label, style = MaterialTheme.typography.labelLarge) },
    colors = FilterChipDefaults.filterChipColors(
        containerColor = Ink.panel, labelColor = Ink.soft, selectedContainerColor = Ink.text, selectedLabelColor = Ink.night,
    ),
    modifier = Modifier.heightIn(min = 44.dp),
)

internal fun layerName(l: Layer, s: Strings) = when (l) {
    Layer.FIRES -> s.t("Fires", "Feux", "الحرائق")
    Layer.QUAKES -> s.t("Earthquakes", "Séismes", "الزلازل")
    Layer.WEATHER -> s.t("Weather", "Météo", "الطقس")
    Layer.HEAT -> s.t("Flares and factories", "Torchères et usines", "شعلات الغاز والمصانع")
    Layer.REPORTS -> s.t("My reports", "Mes signalements", "بلاغاتي")
}

@Composable
private fun SheetColumn(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) = Column(
    Modifier.heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
    content = content,
)

@Composable
private fun Part(text: String) =
    Text(text, Modifier.padding(top = 8.dp), style = MaterialTheme.typography.labelLarge, color = Ink.blue)

@Composable
private fun SwitchRow(label: String, on: Boolean, mark: @Composable () -> Unit = {}, onChange: (Boolean) -> Unit) = Row(
    Modifier.fillMaxWidth().clickable { onChange(!on) }.heightIn(min = 52.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    mark()
    Text(label, Modifier.weight(1f).padding(end = 12.dp), style = MaterialTheme.typography.bodyLarge)
    Switch(
        on, onChange,
        colors = SwitchDefaults.colors(checkedTrackColor = Ink.blue, checkedThumbColor = Ink.night, uncheckedTrackColor = Ink.raised),
    )
}

/** Map style, layers and what every sign on the map means. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MapSheet(state: RadarState, s: Strings, onLook: (MapLook) -> Unit, onToggle: (Layer) -> Unit) = SheetColumn {
    Text(s.map, style = MaterialTheme.typography.titleLarge)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Choice(s.t("Dark", "Sombre", "داكنة"), state.look == MapLook.DARK) { onLook(MapLook.DARK) }
        Choice(s.t("Streets", "Rues", "الشوارع"), state.look == MapLook.LIGHT) { onLook(MapLook.LIGHT) }
        Choice(s.t("From space", "Depuis l'espace", "من الفضاء"), state.look == MapLook.SPACE) { onLook(MapLook.SPACE) }
    }
    if (state.look == MapLook.SPACE) {
        Text(
            s.t(
                "NASA's photo of ${spacePhotoDay()}. Large smoke plumes and sandstorms show up on it. It gets blurry when you zoom in.",
                "Photo de la NASA du ${spacePhotoDay()}. Les grandes fumées et les vents de sable y sont visibles. Elle devient floue en zoomant.",
                "صورة ناسا ليوم ${spacePhotoDay()}. تظهر فيها أعمدة الدخان الكبيرة والزوابع الرملية. تصبح ضبابية عند التكبير.",
            ),
            style = MaterialTheme.typography.bodyMedium, color = Ink.soft,
        )
    }
    Part(s.t("Show on the map", "Afficher sur la carte", "إظهار على الخريطة"))
    Layer.entries.forEach { layer ->
        SwitchRow(
            layerName(layer, s), layer in state.layers,
            mark = {
                Box(Modifier.width(34.dp)) {
                    when (layer) {
                        Layer.FIRES -> Dot(Ink.fresh)
                        Layer.QUAKES -> Dot(Ink.quake)
                        Layer.HEAT -> Dot(Ink.usual)
                        Layer.WEATHER -> Text("🌤️")
                        Layer.REPORTS -> Text("📍")
                    }
                }
            },
        ) { onToggle(layer) }
    }
    Part(s.t("Age of a fire", "Âge d'un feu", "عمر الحريق"))
    Legend(Ink.fresh, s.t("Seen less than 6 hours ago", "Vu il y a moins de 6 h", "رُصد قبل أقل من 6 ساعات"))
    Legend(Ink.older, s.t("6 to 12 hours ago", "Il y a 6 à 12 h", "قبل 6 إلى 12 ساعة"))
    Legend(Ink.oldest, s.t("12 to 24 hours ago", "Il y a 12 à 24 h", "قبل 12 إلى 24 ساعة"))
}

@Composable private fun Dot(color: Color) = Box(Modifier.size(15.dp).clip(CircleShape).background(color))

@Composable
private fun Legend(color: Color, text: String) = Row(verticalAlignment = Alignment.CenterVertically) {
    Dot(color)
    Spacer(Modifier.width(19.dp))
    Text(text, style = MaterialTheme.typography.bodyLarge)
}

@Composable
private fun HomePicker(state: RadarState, s: Strings, onHome: (Wilaya) -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    OutlinedButton({ open = !open }, Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(14.dp)) {
        Text(s.t("My wilaya", "Ma wilaya", "ولايتي"), Modifier.weight(1f), color = Ink.soft)
        Text(state.home?.let(s::wilaya) ?: s.t("Choose", "Choisir", "اختر"), style = MaterialTheme.typography.titleMedium)
    }
    if (open) {
        OutlinedTextField(
            query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text(s.search) }, singleLine = true, shape = RoundedCornerShape(14.dp),
        )
        val list = remember(query, state.ground) { state.ground?.places?.searchWilayas(query).orEmpty() }
        Column(Modifier.heightIn(max = 260.dp).verticalScroll(rememberScrollState())) {
            list.forEach { w ->
                Row(
                    Modifier.fillMaxWidth().clickable { onHome(w); open = false; query = "" }.heightIn(min = 48.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("${w.code}", Modifier.width(40.dp), color = Ink.soft)
                    Text(s.wilaya(w), style = MaterialTheme.typography.titleMedium)
                }
            }
        }
    }
}

/** Alerts for my wilaya, and the ones that already came. */
@Composable
fun AlertsSheet(state: RadarState, s: Strings, onHome: (Wilaya) -> Unit, onAlerts: (Boolean) -> Unit, onOpen: () -> Unit) {
    val context = LocalContext.current
    var refused by remember { mutableStateOf(false) }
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
    SheetColumn {
        Text(s.alerts, style = MaterialTheme.typography.titleLarge)
        Text(
            s.t(
                "The app checks about every hour, also when it's closed: possible fires, earthquakes from magnitude 3 and dangerous weather in your wilaya.",
                "L'application vérifie environ chaque heure, même fermée : feux possibles, séismes à partir de 3 et météo dangereuse dans votre wilaya.",
                "يتحقق التطبيق كل ساعة تقريبًا حتى وهو مغلق: حرائق محتملة، زلازل من 3 درجات، وطقس خطير في ولايتك.",
            ),
            style = MaterialTheme.typography.bodyMedium, color = Ink.soft,
        )
        HomePicker(state, s, onHome)
        if (state.home != null) {
            SwitchRow(s.t("Send me alerts", "M'envoyer des alertes", "أرسل لي تنبيهات"), state.alerts) { on ->
                if (on && Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) ask.launch(Manifest.permission.POST_NOTIFICATIONS) else onAlerts(on)
            }
        }
        if (refused) {
            Text(
                s.t("Notifications are blocked. Allow them in the phone's settings.", "Les notifications sont bloquées. Autorisez-les dans les réglages.", "الإشعارات محظورة. اسمح بها من إعدادات الهاتف."),
                color = Ink.oldest, style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (state.alerts && !state.hasNasaKey) {
            Text(
                s.t("Without a NASA key, fires are only checked on Wi-Fi.", "Sans clé NASA, les feux ne sont vérifiés qu'en Wi-Fi.", "بدون مفتاح ناسا، لا تُفحص الحرائق إلا عبر الواي فاي."),
                color = Ink.soft, style = MaterialTheme.typography.bodyMedium,
            )
        }
        Part(s.t("Received", "Reçues", "الواردة"))
        if (state.notices.isEmpty()) Text(s.t("No alerts yet.", "Aucune alerte pour l'instant.", "لا تنبيهات بعد."), color = Ink.soft)
        state.notices.forEach { n ->
            Row(Modifier.padding(vertical = 6.dp)) {
                Text(n.icon, Modifier.width(36.dp), style = MaterialTheme.typography.titleLarge)
                Column {
                    Text(n.title, style = MaterialTheme.typography.titleMedium)
                    Text(n.text, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
                    Text(s.ago(n.time, state.now), style = MaterialTheme.typography.labelSmall, color = Ink.soft)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(state: RadarState, s: Strings, onLanguage: (Language) -> Unit, onHome: (Wilaya) -> Unit, onKey: (String) -> Unit) {
    val context = LocalContext.current
    var key by rememberSaveable { mutableStateOf(state.ownNasaKey) }
    SheetColumn {
        Text(s.t("Settings", "Réglages", "الإعدادات"), style = MaterialTheme.typography.titleLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Language.entries.forEach { Choice(it.label, state.language == it) { onLanguage(it) } }
        }
        HomePicker(state, s, onHome)

        Part(s.t("NASA key", "Clé NASA", "مفتاح ناسا"))
        Text(
            if (state.keyRefused) problem(state, s)
            else if (state.hasNasaKey) s.t("A key is set. Updates take a few KB.", "Une clé est enregistrée. Une mise à jour prend quelques Ko.", "المفتاح مُسجّل. كل تحديث يستهلك بضعة كيلوبايت.")
            else s.t("Without a key, an update takes about 10 MB. The key is free.", "Sans clé, une mise à jour prend environ 10 Mo. La clé est gratuite.", "بدون مفتاح، يستهلك التحديث حوالي 10 ميغابايت. المفتاح مجاني."),
            style = MaterialTheme.typography.bodyMedium, color = if (state.keyRefused) Ink.oldest else Ink.soft,
        )
        val valid = key.isBlank() || Settings.KEY.matches(key.trim())
        OutlinedTextField(
            key, { key = it }, Modifier.fillMaxWidth(), singleLine = true, isError = !valid, shape = RoundedCornerShape(14.dp),
            placeholder = { Text(s.t("Paste your key", "Collez votre clé", "ألصق مفتاحك")) },
            supportingText = if (valid) null else {
                { Text(s.t("A key has 32 letters and digits.", "Une clé a 32 lettres et chiffres.", "يتكوّن المفتاح من 32 حرفًا ورقمًا.")) }
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Ltr),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button({ onKey(key.trim()) }, Modifier.heightIn(min = 48.dp), enabled = valid && key.trim() != state.ownNasaKey) {
                Text(s.t("Save", "Enregistrer", "حفظ"))
            }
            OutlinedButton(
                { context.open(Intent(Intent.ACTION_VIEW, Uri.parse("https://firms.modaps.eosdis.nasa.gov/api/map_key/"))) },
                Modifier.heightIn(min = 48.dp),
            ) { Text(s.t("Get a key", "Obtenir une clé", "الحصول على مفتاح")) }
        }

        HorizontalDivider(Modifier.padding(top = 8.dp), color = Ink.line)
        Part(s.aboutTitle)
        s.aboutText.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = Ink.soft) }
        Text(
            s.t(
                "Weather signs appear from 40° heat, 70 km/h gusts, 25 mm of rain in a day or 400 µg/m³ of dust. Red means 45°, 90 km/h, 50 mm or 1000 µg/m³. They aren't official warnings.",
                "Les signes météo apparaissent à partir de 40°, de rafales de 70 km/h, de 25 mm de pluie par jour ou de 400 µg/m³ de poussière. Rouge : 45°, 90 km/h, 50 mm ou 1000 µg/m³. Ce ne sont pas des alertes officielles.",
                "تظهر علامات الطقس ابتداءً من 40° أو هبات 70 كم/س أو 25 مم من المطر في اليوم أو 400 µg/m³ من الغبار. الأحمر يعني 45° أو 90 كم/س أو 50 مم أو 1000 µg/m³. ليست إنذارات رسمية.",
            ),
            style = MaterialTheme.typography.bodyMedium, color = Ink.soft,
        )
        state.satellites.forEach { sat ->
            Text(sat.newest?.let { "${sat.name}: ${clock(context, it, s)}" } ?: s.noDataFrom(sat.name), style = MaterialTheme.typography.bodyMedium)
        }
        Text(
            "NASA FIRMS / LANCE, NASA GIBS · EMSC, USGS · Weather data by Open-Meteo.com (CC BY 4.0), CAMS · " +
                "OpenFreeMap © OpenMapTiles, data from OpenStreetMap · GeoNames · Natural Earth",
            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr), color = Ink.soft,
        )
    }
}

/** Writes a report. It's kept on the phone, and the user sends it to whoever they want. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReportSheet(state: RadarState, s: Strings, mapCenter: LatLng, onSave: (Report) -> Unit, onEmergency: () -> Unit) {
    val context = LocalContext.current
    var kind by rememberSaveable { mutableStateOf<ReportKind?>(null) }
    var text by rememberSaveable { mutableStateOf("") }
    var photo by rememberSaveable { mutableStateOf<Uri?>(null) }
    var here by rememberSaveable { mutableStateOf(state.me != null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) photo = it }
    val at = state.me?.takeIf { here } ?: mapCenter
    val place = remember(at, state.language) { s.place(state.ground?.places?.nearest(at)) }

    SheetColumn {
        Text(s.t("New report", "Nouveau signalement", "بلاغ جديد"), style = MaterialTheme.typography.titleLarge)
        Text(
            s.t(
                "It's saved on your phone and you choose who to send it to. It isn't public.",
                "Il est enregistré sur votre téléphone et vous choisissez à qui l'envoyer. Il n'est pas public.",
                "يُحفظ في هاتفك وأنت تختار لمن ترسله. ليس منشورًا للعموم.",
            ),
            style = MaterialTheme.typography.bodyMedium, color = Ink.soft,
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ReportKind.entries.forEach { k -> Choice("${k.icon} ${s.report(k)}", kind == k) { kind = k } }
        }
        if (kind == ReportKind.FIRE || kind == ReportKind.ACCIDENT || kind == ReportKind.FLOOD) {
            Button(
                onEmergency, Modifier.fillMaxWidth().heightIn(min = 54.dp), shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Ink.call, contentColor = Color.White),
            ) { Text(s.t("Someone in danger? Call first", "Quelqu'un en danger ? Appelez d'abord", "هل هناك خطر؟ اتصل أولًا")) }
        }
        OutlinedTextField(
            text, { text = it.take(500) }, Modifier.fillMaxWidth(), minLines = 3, shape = RoundedCornerShape(14.dp),
            placeholder = { Text(s.t("What do you see?", "Que voyez-vous ?", "ماذا ترى؟")) },
        )
        Text("📍 $place", style = MaterialTheme.typography.bodyLarge)
        if (state.me != null) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Choice(s.t("My position", "Ma position", "موقعي"), here) { here = true }
                Choice(s.t("Middle of the map", "Centre de la carte", "وسط الخريطة"), !here) { here = false }
            }
        } else {
            Text(
                s.t("This is the middle of the map. Move the map to change it.", "C'est le centre de la carte. Déplacez la carte pour changer.", "هذا وسط الخريطة. حرّك الخريطة لتغييره."),
                style = MaterialTheme.typography.bodyMedium, color = Ink.soft,
            )
        }
        OutlinedButton(
            { if (photo == null) pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) else photo = null },
            Modifier.fillMaxWidth().heightIn(min = 50.dp), shape = RoundedCornerShape(14.dp),
        ) {
            Text(
                if (photo == null) s.t("Add a photo", "Ajouter une photo", "إضافة صورة")
                else s.t("Photo added. Tap to remove", "Photo ajoutée. Touchez pour la retirer", "أُضيفت الصورة. اضغط لإزالتها"),
            )
        }
        Button(
            {
                val now = System.currentTimeMillis()
                val report = Report(now, kind!!, text.trim(), at, now)
                context.shareText(reportText(report, place, s), photo)
                onSave(report)
            },
            Modifier.fillMaxWidth().heightIn(min = 54.dp), enabled = kind != null, shape = RoundedCornerShape(14.dp),
        ) { Text(s.t("Save and send", "Enregistrer et envoyer", "حفظ وإرسال")) }
    }
}
