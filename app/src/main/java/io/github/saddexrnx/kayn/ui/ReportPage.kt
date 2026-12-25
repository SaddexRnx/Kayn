package io.github.saddexrnx.kayn.ui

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.kayn.KaynState
import io.github.saddexrnx.kayn.core.LatLng
import io.github.saddexrnx.kayn.core.ReportKind
import io.github.saddexrnx.kayn.core.distanceKm
import io.github.saddexrnx.kayn.data.NEAR_KM
import io.github.saddexrnx.kayn.data.Refusal

/** A report that is being written. It survives a look at the map. */
@Stable
class ReportDraft {
    var kind by mutableStateOf<ReportKind?>(null)
    var text by mutableStateOf("")
    var at by mutableStateOf<LatLng?>(null)
    /** Use the position of the phone when it's known. */
    var here by mutableStateOf(true)

    fun start(seen: Seen) { clear(); kind = seen.kind; at = seen.at; here = false }
    fun clear() { kind = null; text = ""; at = null; here = true }
}

@Composable
fun rememberReportDraft(): ReportDraft = rememberSaveable(
    saver = listSaver(
        save = { listOf(it.kind?.name, it.text, it.at?.lat, it.at?.lng, it.here) },
        restore = { v ->
            ReportDraft().apply {
                kind = (v[0] as String?)?.let(ReportKind::valueOf)
                text = v[1] as String
                at = (v[2] as Double?)?.let { LatLng(it, v[3] as Double) }
                here = v[4] as Boolean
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
fun ReportPage(
    state: KaynState, s: Strings, draft: ReportDraft,
    onClose: () -> Unit, onPlace: () -> Unit, onLocate: () -> Unit, onEmergency: () -> Unit, onSend: (ReportKind, String, LatLng) -> Unit,
) {
    val me = state.me?.takeIf { draft.here && state.insideAlgeria == true }
    // Everybody sees it, so the place is always chosen, never guessed.
    val at = me ?: draft.at
    val place = remember(at, state.language) { at?.let { s.place(state.ground?.places?.nearest(it)) } }
    val kind = draft.kind

    Column(Modifier.fillMaxSize().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
            Arrangement.spacedBy(16.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PageTitle(
                    s.t("What is happening?", "Que se passe-t-il ?", "ماذا يحدث؟"),
                    s.t("Everyone will see it. No account, no name.", "Visible par tous. Pas de compte, votre nom n'apparaît pas.", "سيراه الجميع، من دون حساب ولا ذكر لاسمك."),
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
                MainButton(s.t("Someone in danger? Call first", "Quelqu'un en danger ? Appelez d'abord", "هناك شخص في خطر؟ اتصل أولًا"), Sign.PHONE, Modifier.fillMaxWidth(), Ink.ember.on, Ink.onEmber, onClick = onEmergency)
            }
            Card {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    SignIcon(Sign.PIN, 26.dp, Ink.ember.on)
                    Column(Modifier.weight(1f)) {
                        Text(place?.capital() ?: s.t("Where is it?", "Où ça se passe ?", "أين يحدث هذا؟"), style = MaterialTheme.typography.titleMedium)
                        Note(
                            if (me != null) s.t("Your position, shown to about 100 m", "Votre position, affichée à 100 m près", "موقعك، ويظهر للناس بدقة 100 م تقريبًا")
                            else if (at != null) s.t("Place on the map", "Lieu choisi sur la carte", "المكان الذي اخترته على الخريطة")
                            else s.t("Choose the place to share your report.", "Indiquez d'abord le lieu.", "حدّد المكان أولًا."),
                        )
                    }
                }
                Row(Modifier.padding(top = 14.dp), Arrangement.spacedBy(8.dp)) {
                    QuietButton(s.t("Here", "Ici", "هنا"), Sign.LOCATE, Modifier.weight(1f)) { draft.here = true; onLocate() }
                    QuietButton(s.t("On the map", "Sur la carte", "على الخريطة"), Sign.MAP, Modifier.weight(1.4f), onPlace)
                }
                if (draft.here) locationProblem(state, s)?.let { Note(it, Modifier.padding(top = 10.dp), Ink.gold.on) }
                val mine = state.me?.takeIf { state.insideAlgeria == true }
                if (!draft.here && at != null && mine != null && distanceKm(mine, at) > NEAR_KM) {
                    Note(s.refusal(Refusal.FAR), Modifier.padding(top = 10.dp), Ink.gold.on)
                }
            }
            Field(draft.text, s.t("Add a detail, if you want", "Ajoutez un détail (facultatif)", "أضف تفاصيل إن أردت"), { draft.text = it.take(300) }, lines = 3)
        }
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp), Arrangement.spacedBy(10.dp)) {
            state.refusal?.let { Note(s.refusal(it), color = Ink.ember.on) }
            if (state.refusal == Refusal.HERE) QuietButton(s.t("Allow my position", "Autoriser ma position", "السماح بمعرفة موقعي"), Sign.LOCATE, Modifier.fillMaxWidth(), onLocate)
            MainButton(
                if (state.sending) s.t("Sending", "Envoi en cours", "جارٍ الإرسال") else s.t("Share with everyone", "Publier pour tous", "انشر للجميع"),
                Sign.CHECK, Modifier.fillMaxWidth(), enabled = kind != null && at != null && !state.sending,
            ) { if (kind != null && at != null) onSend(kind, draft.text.trim(), at) }
        }
    }
}
