package io.github.saddexrnx.radardz.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Useful
import io.github.saddexrnx.radardz.core.UsefulKind
import io.github.saddexrnx.radardz.core.distanceKm

/** One button for each kind of place, over the map. */
@Composable
fun NearChips(state: RadarState, s: Strings, modifier: Modifier = Modifier, onPick: (UsefulKind?) -> Unit) = Row(
    modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
    Arrangement.spacedBy(8.dp),
) {
    UsefulKind.entries.forEach { k ->
        val on = state.near == k
        Press(
            { onPick(if (on) null else k) }, Modifier.shadow(5.dp, CircleShape).height(40.dp), CircleShape,
            if (on) Ink.text else Ink.panel, if (on) Ink.panel else Ink.text, selected = on,
        ) {
            Row(Modifier.padding(horizontal = 14.dp), Arrangement.spacedBy(8.dp), Alignment.CenterVertically) {
                SignIcon(if (on) Sign.CLOSE else k.sign, 18.dp, if (on) Ink.panel else k.tone().on, strong = true)
                Text(s.useful(k, many = true), style = MaterialTheme.typography.labelMedium, maxLines = 1)
            }
        }
    }
}

/** The nearest places of one kind. [from] is the user's position, or the middle of the map. */
@Composable
fun NearSheet(
    kind: UsefulKind, from: LatLng, mine: Boolean, state: RadarState, s: Strings,
    onPeek: (Dp) -> Unit, onLocate: () -> Unit, onHere: () -> Unit, onSelect: (Pick) -> Unit, onClose: () -> Unit,
) {
    val density = LocalDensity.current
    val list = remember(kind, from, state.useful) { state.useful?.nearest(kind, from, 40) }
    LazyColumn(Modifier.fillMaxWidth().fillMaxHeight(.9f).padding(horizontal = 20.dp)) {
        item("head") {
            Column(Modifier.onSizeChanged { with(density) { onPeek(it.height.toDp() + 168.dp) } }) {
                Grabber()
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(Modifier.weight(1f), Arrangement.spacedBy(3.dp)) {
                        Text(s.useful(kind, many = true), style = MaterialTheme.typography.headlineMedium)
                        Note(
                            if (mine) s.t("Nearest to you first", "Les plus proches de vous d'abord", "الأقرب إليك أولًا")
                            else s.t("Nearest to the middle of the map first", "Les plus proches du centre de la carte d'abord", "الأقرب إلى وسط الخريطة أولًا"),
                        )
                        locationProblem(state, s)?.let { Note(it, color = Ink.gold.on) }
                    }
                    RoundButton(Sign.CLOSE, s.close, Ink.card, floating = false, size = 46.dp, onClick = onClose)
                }
                Row(Modifier.padding(top = 12.dp, bottom = 4.dp), Arrangement.spacedBy(8.dp)) {
                    Choice(s.t("Near me", "Près de moi", "بالقرب مني"), mine, onClick = onLocate)
                    Choice(s.t("Where the map is", "Là où est la carte", "حيث توجد الخريطة"), !mine, onClick = onHere)
                }
            }
        }
        items(list.orEmpty()) { (p, km) ->
            NewsRow(p.kind.sign, p.kind.tone(), s.name(p), listOfNotNull(s.place(state.ground?.places?.nearest(p.at)), s.always.takeIf { p.always }).joinToString(" · "), end = s.distance(km)) {
                onSelect(Pick.Spot(p))
            }
        }
        item("end") {
            Note(s.mapMayBeOld, Modifier.padding(vertical = 18.dp))
        }
    }
}

@Composable
fun ColumnScope.PlaceDetails(p: Useful, state: RadarState, s: Strings) {
    val context = LocalContext.current
    val place = s.place(state.ground?.places?.nearest(p.at))
    val km = state.me?.takeIf { state.insideAlgeria == true }?.let { distanceKm(it, p.at) }
    if (km != null || p.always) {
        Gap(16.dp)
        Facts {
            if (km != null) Fact(s.distance(km), s.t("from you, in a straight line", "de vous, à vol d'oiseau", "عنك في خط مستقيم"))
            if (p.always) Fact("24/24", s.always)
        }
    }
    Note(if (p.kind == UsefulKind.PHARMACY && !p.always) s.hoursUnknown else s.mapMayBeOld, Modifier.padding(top = 14.dp))
    Gap(18.dp)
    MainButton(s.t("Show me the way", "Itinéraire", "دلّني على الطريق"), Sign.ROUTE, Modifier.fillMaxWidth()) { context.route(p.at) }
    Row(Modifier.padding(top = 10.dp), Arrangement.spacedBy(10.dp)) {
        // Places without a known number of their own get the national one, never a guess.
        val number = p.phone.ifEmpty {
            when (p.kind) { UsefulKind.RESCUE -> "1021"; UsefulKind.POLICE -> "1548"; UsefulKind.GENDARMERIE -> "1055"; else -> "" }
        }
        if (number.isNotEmpty()) QuietButton(s.t("Call", "Appeler", "اتصال") + if (number.length < 5) " $number" else "", Sign.PHONE, Modifier.weight(1f)) { context.dial(number) }
        QuietButton(s.share, Sign.SHARE, Modifier.weight(1f)) { context.shareText(listOf(s.name(p), place, p.phone, p.at.link()).filter { it.isNotBlank() }.joinToString("\n")) }
    }
}
