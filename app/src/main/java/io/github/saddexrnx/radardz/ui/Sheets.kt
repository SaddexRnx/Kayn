package io.github.saddexrnx.radardz.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.text.format.DateFormat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import io.github.saddexrnx.radardz.Locating
import io.github.saddexrnx.radardz.PlacedSpot
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Places
import io.github.saddexrnx.radardz.core.SpotKind
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

/** "16 Dec, 13:49" in the phone's own time zone and 12 or 24 hour habit. */
fun clock(context: Context, time: Long, s: Strings): String {
    val pattern = DateFormat.getBestDateTimePattern(
        s.language.locale,
        if (DateFormat.is24HourFormat(context)) "dMMMHHmm" else "dMMMhhmma",
    )
    return SimpleDateFormat(pattern, s.language.locale).format(Date(time))
}

@Composable
private fun SheetTitle(text: String, note: String? = null) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
        Text(text, style = MaterialTheme.typography.titleLarge)
        if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    }
}

@Composable
private fun SpotRow(spot: PlacedSpot, s: Strings, now: Long, distance: Double?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 20.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).clip(CircleShape).background(ageColor(spot, now)))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(s.place(spot.near), style = MaterialTheme.typography.titleMedium)
            Text(
                "${s.ago(spot.spot.lastSeen, now)} · ${s.detections(spot.spot.detections)}",
                style = MaterialTheme.typography.bodyMedium,
                color = Ink.soft,
            )
        }
        if (distance != null) {
            Spacer(Modifier.width(12.dp))
            Text("${distance.roundToInt().coerceAtLeast(1)} ${km(s)}", style = MaterialTheme.typography.labelLarge)
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = 20.dp), color = Ink.line)
}

private fun km(s: Strings) = if (s.language == Language.ARABIC) "كم" else "km"

@Composable
fun LatestSheet(state: RadarState, s: Strings, onSelect: (PlacedSpot) -> Unit) {
    Column(Modifier.padding(bottom = 16.dp)) {
        val fires = state.fires
        when {
            state.checkedAt == null -> SheetTitle(s.neverLoaded, if (state.loading) s.updating else s.noNetwork.takeIf { state.failed })
            state.nothingPassed -> SheetTitle(s.noPass(state.hours))
            fires.isEmpty() -> SheetTitle("${s.noFires}, ${s.lastHours(state.hours).lowercase(s.language.locale)}", s.noFiresNote)
            else -> SheetTitle(s.possibleFires(fires.size), s.lastHours(state.hours) + ". " + s.unconfirmed)
        }
        LazyColumn(Modifier.heightIn(max = 460.dp)) {
            items(fires, key = { it.spot.id }) { SpotRow(it, s, state.now, null) { onSelect(it) } }
        }
    }
}

@Composable
fun NearMeSheet(
    state: RadarState,
    s: Strings,
    onLocate: () -> Unit,
    onDenied: () -> Unit,
    onSelect: (PlacedSpot) -> Unit,
) {
    val context = LocalContext.current
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { answer ->
        if (answer.values.any { it }) onLocate() else onDenied()
    }
    fun allowed() = listOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
        .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    LaunchedEffect(Unit) { if (allowed()) onLocate() }

    @Composable
    fun Message(text: String, button: String?, onClick: () -> Unit = {}) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(text, style = MaterialTheme.typography.bodyLarge, color = Ink.soft)
            if (button != null) Button(onClick, Modifier.padding(top = 16.dp).heightIn(min = 50.dp)) { Text(button) }
        }
    }

    Column(Modifier.padding(bottom = 24.dp)) {
        when {
            state.locating == Locating.SEARCHING -> Row(
                Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(Modifier.size(24.dp), color = Ink.blue, strokeWidth = 3.dp)
                Spacer(Modifier.width(14.dp))
                Text(s.locating, style = MaterialTheme.typography.bodyLarge)
            }
            state.locating == Locating.NOT_FOUND -> {
                SheetTitle(s.nearMe)
                Message(s.locationNotFound, s.tryAgain, onLocate)
            }
            state.locating == Locating.DENIED && !allowed() -> {
                SheetTitle(s.nearMe)
                Message(s.locationDenied, s.openSettings) {
                    context.startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                    )
                }
            }
            state.me == null -> {
                SheetTitle(s.nearMe)
                Message(s.allowLocation, s.allowLocationButton) {
                    if (allowed()) onLocate() else ask.launch(
                        arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION),
                    )
                }
            }
            state.insideAlgeria == false -> {
                SheetTitle(s.nearMe)
                Message(s.outsideAlgeria, null)
            }
            state.checkedAt == null -> SheetTitle(s.neverLoaded, if (state.failed) s.noNetwork else null)
            !state.passed(24) -> SheetTitle(s.noPass(24))
            else -> {
                val near = state.firesNear(50.0)
                val age = s.lastHours(24) + ". " + s.satelliteDataUntil(state.newestData?.let { clock(context, it, s) } ?: "–")
                SheetTitle(
                    if (near.isEmpty()) s.nothingNear else s.within50(near.size),
                    if (near.isEmpty()) "$age. ${s.noFiresNote}" else "$age. ${s.unconfirmed}",
                )
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    items(near, key = { it.first.spot.id }) { (spot, km) -> SpotRow(spot, s, state.now, km) { onSelect(spot) } }
                }
            }
        }
    }
}

@Composable
fun EmergencySheet(s: Strings) {
    val context = LocalContext.current
    var failed by remember { mutableStateOf<String?>(null) }
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(s.emergency, style = MaterialTheme.typography.titleLarge)
        Text(s.emergencyNote, style = MaterialTheme.typography.bodyLarge, color = Ink.soft)
        for ((name, note, number) in listOf(
            Triple(s.civilProtection, s.civilProtectionFor, "1021"),
            Triple(s.police, null, "1548"),
            Triple(s.gendarmerie, null, "1055"),
        )) {
            val main = number == "1021"
            Button(
                onClick = {
                    failed = try {
                        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
                        null
                    } catch (_: ActivityNotFoundException) {
                        number
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (main) Ink.call else Ink.raised,
                    contentColor = Color.White,
                ),
                modifier = Modifier.fillMaxWidth().heightIn(min = if (main) 76.dp else 60.dp),
            ) {
                Icon(Icons.Default.Call, null)
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium)
                }
                Text(number, style = MaterialTheme.typography.titleLarge.copy(fontSize = 25.sp))
            }
        }
        failed?.let { Text(s.callFailed(it), color = Ink.oldest, style = MaterialTheme.typography.bodyLarge) }
    }
}

@Composable
fun AboutSheet(state: RadarState, s: Strings) {
    val context = LocalContext.current
    Column(
        Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(s.aboutTitle, style = MaterialTheme.typography.titleLarge)
        s.aboutText.forEach { Text(it, style = MaterialTheme.typography.bodyLarge, color = Ink.soft) }
        if (state.satellites.isNotEmpty()) {
            HorizontalDivider(color = Ink.line)
            for (sat in state.satellites) {
                Text(
                    sat.newest?.let { "${sat.name}: ${clock(context, it, s)}" } ?: s.noDataFrom(sat.name),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        HorizontalDivider(color = Ink.line)
        Text(
            "NASA FIRMS / LANCE · © OpenStreetMap contributors · © CARTO · GeoNames · Natural Earth",
            style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
            color = Ink.soft,
        )
    }
}

@Composable
fun SearchSheet(places: Places, s: Strings, onPick: (LatLng, Double) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val wilayas = remember(query) { places.searchWilayas(query) }
    val communes = remember(query) { places.searchCommunes(query) }

    @Composable
    fun Place(name: String, note: String, onClick: () -> Unit) {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(horizontal = 20.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(note, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
        }
    }

    @Composable
    fun Header(text: String) = Text(
        text, Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 4.dp),
        style = MaterialTheme.typography.labelLarge, color = Ink.blue,
    )

    Column {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.searchHint) },
            leadingIcon = { Icon(Icons.Default.Search, null) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
        )
        LazyColumn(Modifier.fillMaxWidth().height(440.dp)) {
            if (wilayas.isEmpty() && communes.isEmpty()) {
                item { Text(s.nothingFound, Modifier.padding(20.dp), color = Ink.soft) }
            }
            if (wilayas.isNotEmpty()) {
                item { Header(s.wilayas) }
                items(wilayas, key = { "w${it.code}" }) { w ->
                    Place(s.wilaya(w), w.code.toString()) { onPick(w.at, if (w.at.lat < 33) 7.5 else 9.0) }
                }
            }
            if (communes.isNotEmpty()) {
                item { Header(s.communes) }
                items(communes) { c ->
                    Place(if (s.language == Language.ARABIC) c.nameAr else c.nameFr, s.wilaya(c.wilaya)) { onPick(c.at, 11.0) }
                }
            }
        }
    }
}

/** The card for the point that was tapped. Every line is something a satellite measured. */
@Composable
fun SpotCard(spot: PlacedSpot, s: Strings, now: Long, modifier: Modifier = Modifier, onClose: () -> Unit) {
    val context = LocalContext.current
    val fire = spot.spot.kind == SpotKind.POSSIBLE_FIRE
    val p = spot.spot.at

    @Composable
    fun Fact(label: String, value: String) = Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
        Text(value, Modifier.weight(1.6f), style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.End)
    }

    fun open(intent: Intent) {
        try { context.startActivity(intent) } catch (_: ActivityNotFoundException) { }
    }

    Column(modifier.clip(RoundedCornerShape(18.dp)).background(Ink.panel).padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(13.dp).clip(CircleShape).background(if (fire) ageColor(spot, now) else Ink.usual))
            Spacer(Modifier.width(10.dp))
            Text(if (fire) s.possibleFire else s.usualHeat, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
            CloseButton(s.close, onClose)
        }
        Text(s.place(spot.near), style = MaterialTheme.typography.bodyLarge)
        Text(
            if (fire) s.unconfirmed else s.usualHeatNote,
            Modifier.padding(top = 2.dp, bottom = 8.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = Ink.soft,
        )
        Fact(s.seen, "${s.ago(spot.spot.lastSeen, now)} (${clock(context, spot.spot.lastSeen, s)})")
        if (spot.spot.firstSeen != spot.spot.lastSeen) Fact(s.firstSeen, clock(context, spot.spot.firstSeen, s))
        Fact(s.satellites, "${spot.spot.satellites.joinToString(", ")} · ${s.detections(spot.spot.detections)}")
        Fact(s.heat, "%.1f MW".format(Locale.ROOT, spot.spot.maxPower))
        if (fire) {
            Fact(s.certainty, s.certainty(spot.spot.certainty))
            val point = "%.5f,%.5f".format(Locale.ROOT, p.lat, p.lng)
            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    { open(Intent(Intent.ACTION_VIEW, Uri.parse("geo:$point?q=$point"))) },
                    Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(s.openInMaps) }
                OutlinedButton(
                    {
                        val text = s.shareText(s.place(spot.near), clock(context, spot.spot.lastSeen, s)) +
                            "\nhttps://www.google.com/maps/search/?api=1&query=$point"
                        open(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
                    },
                    Modifier.weight(1f).heightIn(min = 48.dp),
                ) { Text(s.share) }
            }
        }
    }
}
