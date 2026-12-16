package io.github.saddexrnx.radardz.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract.CommonDataKinds.Phone
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.Locating
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.data.Contact
import io.github.saddexrnx.radardz.data.MedicalCard
import java.util.Locale

/** The pages that open from "Emergency". */
enum class HelpPage { FAMILY, SPEAK, CARD }

private fun LatLng.numbers() = "%.5f, %.5f".format(Locale.ROOT, lat, lng)

@Composable
private fun Top(title: String, note: String?, s: Strings, onBack: () -> Unit) = Row(Modifier.padding(bottom = 4.dp), Arrangement.spacedBy(14.dp)) {
    RoundButton(Sign.BACK, s.t("Back", "Retour", "رجوع"), floating = false, onClick = onBack)
    PageTitle(title, note, Modifier.weight(1f))
}

/** What to say on the phone, big enough to read out while the hands shake. */
@Composable
fun WhereIAm(state: RadarState, s: Strings, onLocate: () -> Unit) {
    val me = state.me
    if (me != null && state.insideAlgeria == true) Card {
        Note(s.t("Say this on the phone", "Dites ceci au téléphone", "قل هذا في الهاتف"))
        Text(s.place(state.ground?.places?.nearest(me)).capital(), Modifier.padding(top = 4.dp), style = MaterialTheme.typography.headlineMedium)
        Text(me.numbers(), Modifier.padding(top = 6.dp), style = MaterialTheme.typography.titleLarge)
        Note(s.t("The numbers are your exact place.", "Ces chiffres donnent votre position exacte.", "هذه الأرقام هي موقعك بالضبط."), Modifier.padding(top = 2.dp))
    } else {
        Note(locationProblem(state, s) ?: s.emergencyNote)
        if (state.locating != Locating.SEARCHING && state.insideAlgeria != false) {
            QuietButton(s.t("Show where I am", "Montrer où je suis", "إظهار مكاني"), Sign.LOCATE, Modifier.fillMaxWidth(), onLocate)
        }
    }
}

/** Up to three people, one message, and the phone's own SMS app sends it when the user presses send. */
@Composable
fun FamilyPage(state: RadarState, s: Strings, onFamily: (List<Contact>) -> Unit, onLocate: () -> Unit, onBack: () -> Unit) = ScrollPage {
    val context = LocalContext.current
    var help by rememberSaveable { mutableStateOf(false) }
    // The phone's contact list hands over the one contact that was picked, so no permission is needed.
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { answer ->
        val uri = answer.data?.data.takeIf { answer.resultCode == Activity.RESULT_OK } ?: return@rememberLauncherForActivityResult
        runCatching {
            context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use {
                if (it.moveToFirst()) {
                    val new = Contact(it.getString(0).orEmpty(), it.getString(1).orEmpty().filter { c -> c.isDigit() || c == '+' })
                    if (new.number.isNotEmpty()) onFamily(state.family.filter { c -> c.number != new.number } + new)
                }
            }
        }
    }
    Top(s.t("My family", "Ma famille", "عائلتي"), s.t("Saved only on this phone", "Enregistré seulement sur ce téléphone", "محفوظة في هذا الهاتف فقط"), s, onBack)
    Card {
        state.family.forEach { c ->
            Row(Modifier.padding(bottom = 10.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(c.name, style = MaterialTheme.typography.titleMedium)
                    Note(c.number)
                }
                RoundButton(Sign.PHONE, s.t("Call", "Appeler", "اتصال") + " " + c.name, Ink.card, false, 44.dp) { context.dial(c.number) }
                RoundButton(Sign.TRASH, s.t("Remove", "Retirer", "إزالة") + " " + c.name, Ink.card, false, 44.dp) { onFamily(state.family - c) }
            }
        }
        if (state.family.isEmpty()) Note(
            s.t("Choose up to 3 people now, so you lose no time later.", "Choisissez jusqu'à 3 proches dès maintenant, pour ne pas perdre de temps le jour venu.", "اختر حتى 3 أشخاص من الآن حتى لا تضيّع الوقت عند الحاجة."),
            Modifier.padding(bottom = 14.dp),
        )
        if (state.family.size < 3) QuietButton(s.t("Add a person", "Ajouter un proche", "إضافة شخص"), Sign.PLUS, Modifier.fillMaxWidth()) {
            runCatching { pick.launch(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI)) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Choice(s.t("I'm safe", "Je vais bien", "أنا بخير"), !help, Modifier.weight(1f)) { help = false }
        Choice(s.t("I need help", "J'ai besoin d'aide", "أحتاج مساعدة"), help, Modifier.weight(1f)) { help = true }
    }
    val message = if (help) helpText(state, s) else safeText(state, s)
    Card {
        Note(s.t("This message will be sent", "Ce message sera envoyé", "ستُرسل هذه الرسالة"))
        Text(message, Modifier.padding(top = 6.dp), style = MaterialTheme.typography.bodyLarge)
        if (state.me == null || state.insideAlgeria != true) {
            QuietButton(s.t("Add my place", "Ajouter ma position", "إضافة موقعي"), Sign.LOCATE, Modifier.padding(top = 14.dp).fillMaxWidth(), onLocate)
            locationProblem(state, s)?.let { Note(it, Modifier.padding(top = 8.dp), Ink.gold.on) }
        }
    }
    if (state.family.isNotEmpty()) MainButton(
        s.t("Write to ${state.family.size} by SMS", "Écrire par SMS (${state.family.size})", "إرسال SMS (${state.family.size})"), Sign.CHECK, Modifier.fillMaxWidth(),
        if (help) Ink.ember.on else Ink.text, if (help) Ink.onEmber else Ink.panel,
    ) {
        context.open(Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + state.family.joinToString(";") { it.number })).putExtra("sms_body", message))
    }
    QuietButton(s.t("WhatsApp or another app", "WhatsApp ou une autre application", "واتساب أو تطبيق آخر"), Sign.SHARE, Modifier.fillMaxWidth()) { context.shareText(message) }
    Note(s.t("Your message app opens with everything written. You only press send. An SMS often gets through when the internet doesn't.", "Votre messagerie s'ouvre avec le texte prêt. Il reste à appuyer sur envoyer. Un SMS passe souvent quand internet ne marche plus.", "يفتح تطبيق الرسائل والنص جاهز، وما عليك إلا الضغط على إرسال. غالبًا ما تصل رسالة SMS حين لا يعمل الإنترنت."))
}

fun helpText(state: RadarState, s: Strings): String {
    val me = state.me?.takeIf { state.insideAlgeria == true } ?: return s.t("I need help. Call me.", "J'ai besoin d'aide. Appelez-moi.", "أحتاج مساعدة. اتصلوا بي.")
    val place = s.place(state.ground?.places?.nearest(me))
    return s.t("I need help. I am $place. Call me, or 1021.", "J'ai besoin d'aide. Je suis $place. Appelez-moi, ou le 1021.", "أحتاج مساعدة. أنا $place. اتصلوا بي أو بالرقم 1021.") + "\n" + me.link()
}

/** Held up to a passer-by. Always black on white, in Arabic and French, whatever the app's own language is. */
@Composable
fun SpeakPage(state: RadarState, s: Strings, onLocate: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val ar = Strings.of(Language.ARABIC)
    val fr = Strings.of(Language.FRENCH)
    val me = state.me?.takeIf { state.insideAlgeria == true }
    val near = me?.let { state.ground?.places?.nearest(it) }
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), Arrangement.spacedBy(18.dp)) {
            RoundButton(Sign.CLOSE, s.close, Color(0xFFEDEDED), false, 46.dp, onBack)
            @Composable fun big(text: String) = Text(
                text, Modifier.fillMaxWidth(), Color.Black, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, style = MaterialTheme.typography.headlineLarge,
            )
            big("لا أستطيع السمع أو الكلام. من فضلك اتصل بالرقم 1021 من أجلي.")
            big("Je ne peux ni entendre ni parler. Appelez le 1021 pour moi, s'il vous plaît.")
            if (me != null) {
                big("أنا " + ar.place(near))
                big("Je suis " + fr.place(near))
                big(me.numbers())
                Note(s.t("Share my place", "Partager ma position", "مشاركة موقعي"), color = Color(0xFF565656))
                MainButton(s.share, Sign.SHARE, Modifier.fillMaxWidth(), Color.Black, Color.White) { context.shareText(helpText(state, s)) }
            } else MainButton(s.t("Add my place", "Ajouter ma position", "إضافة موقعي"), Sign.LOCATE, Modifier.fillMaxWidth(), Color.Black, Color.White, onClick = onLocate)
        }
    }
}

@Composable
fun CardPage(state: RadarState, s: Strings, onCard: (MedicalCard) -> Unit, onBack: () -> Unit) = ScrollPage {
    val c = state.card
    Top(s.t("Medical card", "Fiche médicale", "بطاقتي الطبية"), s.t("Show it to a doctor or a rescuer. It never leaves this phone.", "À montrer au médecin ou aux secours. Elle ne quitte jamais ce téléphone.", "أظهرها للطبيب أو المسعف. لا تغادر هذا الهاتف أبدًا."), s, onBack)
    Field(c.name, s.t("Name and year of birth", "Nom et année de naissance", "الاسم وسنة الميلاد"), { onCard(c.copy(name = it.take(80))) })
    Card {
        Text(s.t("Blood type", "Groupe sanguin", "فصيلة الدم"), style = MaterialTheme.typography.titleMedium)
        listOf(listOf("A+", "A−", "B+", "B−"), listOf("AB+", "AB−", "O+", "O−")).forEach { row ->
            Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(8.dp)) {
                row.forEach { b -> Choice("\u2066$b\u2069", c.blood == b, Modifier.weight(1f)) { onCard(c.copy(blood = if (c.blood == b) "" else b)) } }
            }
        }
        Note(s.t("Only if you have a paper that says so.", "Seulement si un document le confirme.", "فقط إن كانت لديك وثيقة تؤكدها."), Modifier.padding(top = 10.dp))
    }
    Field(c.allergies, s.t("Allergies", "Allergies", "الحساسية"), { onCard(c.copy(allergies = it.take(200))) }, lines = 2)
    Field(c.illnesses, s.t("Illnesses, for example diabetes or asthma", "Maladies, par exemple diabète ou asthme", "الأمراض، مثل السكري أو الربو"), { onCard(c.copy(illnesses = it.take(200))) }, lines = 2)
    Field(c.medicines, s.t("Medicines I take", "Médicaments que je prends", "الأدوية التي أتناولها"), { onCard(c.copy(medicines = it.take(200))) }, lines = 2)
    Note(s.t("Saved as you type.", "Enregistré au fur et à mesure.", "تُحفظ تلقائيًا أثناء الكتابة."))
    if (!c.empty) QuietButton(s.t("Delete everything", "Tout effacer", "حذف الكل"), Sign.TRASH, Modifier.fillMaxWidth()) { onCard(MedicalCard()) }
}
