package io.github.saddexrnx.kayn.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

private fun Context.has(permission: String) = ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Context.appSettings() = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

/**
 * What Kayn may do on this phone, each with its own button. Asking again after a "no" only works through the
 * phone's settings, so the button goes there. The list is read again each time the user comes back.
 */
@Composable
fun ColumnScope.Permissions(s: Strings, onLocation: () -> Unit) {
    val context = LocalContext.current
    var seen by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { seen++ }
    var askedNotify by remember { mutableIntStateOf(0) }
    val notify = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok -> if (!ok) askedNotify++; seen++ }
    var askedPlace by remember { mutableIntStateOf(0) }
    val place = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answer ->
        if (answer.values.any { it }) onLocation() else askedPlace++
        seen++
    }
    @Suppress("UNUSED_EXPRESSION") seen
    val location = context.has(Manifest.permission.ACCESS_COARSE_LOCATION)
    val exact = context.has(Manifest.permission.ACCESS_FINE_LOCATION)
    val alerts = NotificationManagerCompat.from(context).areNotificationsEnabled()
    val power = context.getSystemService(PowerManager::class.java)?.isIgnoringBatteryOptimizations(context.packageName) == true

    Access(
        Sign.LOCATE, s.t("Your position", "Votre position", "موقعك"),
        s.t(
            "For what is near you, the nearest pharmacy and \"tell my family\". Only used while the app is open.",
            "Pour ce qui est près de vous, la pharmacie la plus proche et « prévenir ma famille ». Seulement quand l'application est ouverte.",
            "لمعرفة ما يحدث قربك وأقرب صيدلية ولرسالة «أخبر عائلتي». يُستعمل فقط والتطبيق مفتوح.",
        ),
        when {
            exact -> s.t("Allowed", "Autorisée", "مسموح")
            location -> s.t("Allowed, not exact", "Autorisée, approximative", "مسموح، غير دقيق")
            else -> null
        },
        s,
    ) {
        val wanted = arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        if (askedPlace > 0 || location) context.appSettings() else place.launch(wanted)
    }
    Access(
        Sign.BELL, s.t("Notifications", "Notifications", "الإشعارات"),
        s.t("For alerts about fires, earthquakes, storms and confirmed reports in your wilaya.", "Pour les alertes : feux, séismes, tempêtes et signalements confirmés dans votre wilaya.", "لتنبيهات الحرائق والزلازل والعواصف والبلاغات المؤكدة في ولايتك."),
        if (alerts) s.t("Allowed", "Autorisées", "مسموح") else null, s,
    ) {
        if (Build.VERSION.SDK_INT >= 33 && askedNotify == 0 && !context.has(Manifest.permission.POST_NOTIFICATIONS)) notify.launch(Manifest.permission.POST_NOTIFICATIONS)
        else context.open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
    }
    Access(
        Sign.POWER, s.t("Work in the background", "Fonctionner en arrière-plan", "العمل في الخلفية"),
        s.t(
            "Some phones stop apps to save battery, and the alerts never come. In the list, choose Kayn, then \"Don't optimise\" or \"Unrestricted\".",
            "Certains téléphones arrêtent les applications pour économiser la batterie, et les alertes n'arrivent plus. Dans la liste, choisissez Kayn puis « Ne pas optimiser » ou « Sans restriction ».",
            "بعض الهواتف توقف التطبيقات لتوفير البطارية فلا تصل التنبيهات. في القائمة اختر Kayn ثم «عدم التحسين» أو «بلا قيود».",
        ),
        if (power) s.t("Allowed", "Autorisé", "مسموح") else null, s,
    ) {
        if (!context.open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))) context.appSettings()
    }
    Note(
        s.t(
            "Kayn never asks for your contacts, photos or microphone. In \"Tell my family\" you choose one person at a time.",
            "Kayn ne demande jamais vos contacts, photos ou micro. Dans « Prévenir ma famille », vous choisissez une personne à la fois.",
            "لا يطلب Kayn أبدًا جهات الاتصال أو الصور أو الميكروفون. في «أخبر عائلتي» تختار شخصًا واحدًا في كل مرة.",
        ),
    )
}

@Composable
private fun Access(sign: Sign, title: String, why: String, granted: String?, s: Strings, onAllow: () -> Unit) = Card {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        SignTile(sign, if (granted != null) Ink.green else Ink.gold)
        Column(Modifier.weight(1f), Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Note(why)
            if (granted != null) Text(granted, style = MaterialTheme.typography.labelMedium, color = Ink.text)
        }
    }
    QuietButton(
        if (granted != null) s.t("Change", "Modifier", "تغيير") else s.t("Allow", "Autoriser", "سماح"),
        if (granted != null) Sign.GEAR else Sign.CHECK, Modifier.padding(top = 12.dp).fillMaxWidth(), onAllow,
    )
}

/** The first screen, once: what Kayn is, and the permissions it needs. Everything can be skipped. */
@Composable
fun WelcomePage(s: Strings, onLocation: () -> Unit, onDone: () -> Unit) = Column(
    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 24.dp),
    Arrangement.spacedBy(12.dp),
) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Mark(52.dp)
        Text("Kayn", style = MaterialTheme.typography.headlineLarge)
        Text(s.beta, Modifier.border(1.5.dp, Ink.text, CircleShape).padding(horizontal = 10.dp, vertical = 2.dp), style = MaterialTheme.typography.labelMedium)
    }
    Note(
        s.t(
            "Fires, earthquakes, weather, water and power cuts, and help near you, for all of Algeria. Free, without an account.",
            "Feux, séismes, météo, coupures d'eau et d'électricité, et l'aide près de chez vous, partout en Algérie. Gratuit, sans compte.",
            "الحرائق والزلازل والطقس وانقطاع الماء والكهرباء والمساعدة القريبة منك، في كل الجزائر. مجاني ودون حساب.",
        ),
        color = Ink.text,
    )
    Heading(s.t("So that Kayn works well", "Pour que Kayn fonctionne bien", "حتى يعمل Kayn جيدًا"), Modifier.padding(top = 8.dp))
    Permissions(s, onLocation)
    MainButton(s.t("Continue", "Continuer", "متابعة"), Sign.NEXT, Modifier.padding(top = 8.dp).fillMaxWidth(), onClick = onDone)
    Note(s.t("You can change all of this later in Settings.", "Tout cela se change ensuite dans les réglages.", "يمكنك تغيير كل هذا لاحقًا من الإعدادات."))
}
