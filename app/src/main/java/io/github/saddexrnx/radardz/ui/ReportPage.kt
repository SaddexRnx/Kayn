package io.github.saddexrnx.radardz.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.ReportKind

/** A report that is being written. It survives a look at the map. */
@Stable
class ReportDraft {
    var kind by mutableStateOf<ReportKind?>(null)
    var text by mutableStateOf("")
    var photo by mutableStateOf<Uri?>(null)
    var at by mutableStateOf<LatLng?>(null)
    /** Use the position of the phone when it's known. */
    var here by mutableStateOf(true)

    fun start(seen: Seen) { clear(); kind = seen.kind; at = seen.at; here = false }
    fun clear() { kind = null; text = ""; photo = null; at = null; here = true }
}

@Composable
fun rememberReportDraft(): ReportDraft = rememberSaveable(
    saver = listSaver(
        save = { listOf(it.kind?.name, it.text, it.photo?.toString(), it.at?.lat, it.at?.lng, it.here) },
        restore = { v ->
            ReportDraft().apply {
                kind = (v[0] as String?)?.let(ReportKind::valueOf)
                text = v[1] as String
                photo = (v[2] as String?)?.let(Uri::parse)
                at = (v[3] as Double?)?.let { LatLng(it, v[4] as Double) }
                here = v[5] as Boolean
            }
        },
    ),
) { ReportDraft() }

@Composable
internal fun Field(value: String, hint: String, onChange: (String) -> Unit, modifier: Modifier = Modifier, lines: Int = 1, sign: Sign? = null) = OutlinedTextField(
    value, onChange, modifier.fillMaxWidth(),
    textStyle = MaterialTheme.typography.bodyLarge,
    placeholder = { Text(hint, style = MaterialTheme.typography.bodyLarge, color = Ink.soft) },
    leadingIcon = sign?.let { { SignIcon(it, 22.dp) } },
    singleLine = lines == 1, minLines = lines, shape = RoundedCornerShape(20.dp),
    colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = Ink.panel, unfocusedContainerColor = Ink.panel, focusedBorderColor = Ink.soft, unfocusedBorderColor = Ink.line,
        focusedTextColor = Ink.text, unfocusedTextColor = Ink.text, cursorColor = Ink.ember.on,
    ),
)

@Composable
private fun ReportKind.tone(): Tone = when (this) {
    ReportKind.FIRE, ReportKind.ACCIDENT -> Ink.ember
    ReportKind.FLOOD, ReportKind.WATER, ReportKind.WEATHER -> Ink.water
    ReportKind.ELECTRICITY, ReportKind.FUEL, ReportKind.PRICE -> Ink.gold
    ReportKind.ROAD, ReportKind.INFRASTRUCTURE -> Ink.violet
    ReportKind.PRODUCT, ReportKind.OTHER -> Ink.green
}

@Composable
fun ReportPage(
    state: RadarState, s: Strings, draft: ReportDraft, mapCenter: LatLng,
    onClose: () -> Unit, onPlace: () -> Unit, onLocate: () -> Unit, onEmergency: () -> Unit, onSave: (Report) -> Unit,
) {
    val context = LocalContext.current
    val start = remember { mapCenter }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) draft.photo = it }
    val me = state.me?.takeIf { draft.here && state.insideAlgeria == true }
    val at = me ?: draft.at ?: start
    val place = remember(at, state.language) { s.place(state.ground?.places?.nearest(at)) }
    val kind = draft.kind

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PageTitle(
                    s.t("What is happening?", "Que se passe-t-il ?", "ماذا يحدث؟"),
                    s.t("Saved on your phone. You choose who gets it.", "Gardé sur votre téléphone. Vous choisissez à qui l'envoyer.", "يُحفظ في هاتفك وأنت تختار لمن ترسله."),
                    Modifier.weight(1f),
                )
                RoundButton(Sign.CLOSE, s.close, floating = false, size = 46.dp, onClick = onClose)
            }
            ReportKind.entries.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { k ->
                        val on = kind == k
                        val tone = k.tone()
                        Press(
                            { draft.kind = k },
                            Modifier.weight(1f).heightIn(min = 88.dp)
                                .then(if (on) Modifier.border(BorderStroke(2.dp, tone.on), RoundedCornerShape(20.dp)) else Modifier),
                            RoundedCornerShape(20.dp), if (on) tone.under else Ink.panel, selected = on, label = s.report(k),
                        ) {
                            Column(Modifier.padding(vertical = 10.dp, horizontal = 2.dp), Arrangement.spacedBy(8.dp), Alignment.CenterHorizontally) {
                                SignIcon(k.sign, 27.dp, tone.on)
                                Text(s.reportShort(k), style = MaterialTheme.typography.labelSmall, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (kind == ReportKind.FIRE || kind == ReportKind.ACCIDENT || kind == ReportKind.FLOOD) {
                MainButton(s.t("Someone in danger? Call first", "Quelqu'un en danger ? Appelez d'abord", "هل هناك خطر؟ اتصل أولًا"), Sign.PHONE, Modifier.fillMaxWidth(), onClick = onEmergency)
            }
            Card {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SignIcon(Sign.PIN, 26.dp, Ink.ember.on)
                    Column(Modifier.weight(1f)) {
                        Text(place.capital(), style = MaterialTheme.typography.titleMedium)
                        Note(
                            if (me != null) s.t("Your position", "Votre position", "موقعك")
                            else s.t("Place on the map", "Lieu sur la carte", "مكان على الخريطة"),
                        )
                    }
                }
                Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp)) {
                    QuietButton(s.t("Here", "Ici", "هنا"), Sign.LOCATE, Modifier.weight(1f)) { draft.here = true; onLocate() }
                    QuietButton(s.t("On the map", "Sur la carte", "على الخريطة"), Sign.MAP, Modifier.weight(1.4f), onPlace)
                }
                if (draft.here) locationProblem(state, s)?.let { Note(it, Modifier.padding(top = 10.dp), Ink.gold.on) }
            }
            Field(draft.text, s.t("Add a detail, if you want", "Ajoutez un détail si vous voulez", "أضف تفصيلًا إن أردت"), { draft.text = it.take(500) }, lines = 3)
        }
        Row(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            QuietButton(
                if (draft.photo == null) s.t("Photo", "Photo", "صورة") else s.t("Added", "Ajoutée", "أُضيفت"),
                if (draft.photo == null) Sign.CAMERA else Sign.CHECK, Modifier.weight(1f),
            ) {
                if (draft.photo == null) pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) else draft.photo = null
            }
            MainButton(s.t("Save and send", "Enregistrer et envoyer", "حفظ وإرسال"), modifier = Modifier.weight(1.7f), enabled = kind != null) {
                val now = System.currentTimeMillis()
                val report = Report(now, kind!!, draft.text.trim(), at, now)
                context.shareText(reportText(report, place, s), draft.photo)
                onSave(report)
            }
        }
    }
}
