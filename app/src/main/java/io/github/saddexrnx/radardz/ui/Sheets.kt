package io.github.saddexrnx.radardz.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Places
import java.text.SimpleDateFormat
import java.util.Date

/** "16 Dec, 13:49" in the phone's own time zone and 12 or 24 hour habit. */
fun clock(context: Context, time: Long, s: Strings): String {
    val pattern = DateFormat.getBestDateTimePattern(
        s.language.locale,
        if (DateFormat.is24HourFormat(context)) "dMMMHHmm" else "dMMMhhmma",
    )
    return SimpleDateFormat(pattern, s.language.locale).format(Date(time))
}

@Composable
internal fun SheetTitle(text: String, note: String? = null) {
    Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) {
        Text(text, style = MaterialTheme.typography.titleLarge)
        if (note != null) Text(note, style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
    }
}

internal fun km(s: Strings) = if (s.language == Language.ARABIC) "كم" else "km"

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

