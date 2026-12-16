package io.github.saddexrnx.radardz.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.RadarViewModel
import io.github.saddexrnx.radardz.data.Layer

private enum class Page { LATEST, REPORT, NEAR, EMERGENCY, SEARCH, ALERTS, SETTINGS, MAP }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarApp(model: RadarViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val s = Strings.of(state.language)
    val camera = remember { MapCamera() }
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var selected by remember { mutableStateOf<Pick?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { model.autoUpdate() }
    LaunchedEffect(state.me) {
        if (page == Page.NEAR && state.insideAlgeria == true) state.me?.let { camera.flyTo(it, 8.0, covered = 300.0) }
    }
    BackHandler(selected != null) { selected = null }

    fun show(pick: Pick) {
        page = null
        selected = pick
        camera.flyTo(pick.at, if (pick is Pick.Sky) 7.0 else 8.5, covered = 330.0)
    }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (state.language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Scaffold(
            containerColor = Ink.night,
            contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0),
            bottomBar = {
                NavigationBar(containerColor = Ink.panel) {
                    Tab(s.map, Icons.Default.Place, page == null) { page = null }
                    Tab(s.latest, Icons.AutoMirrored.Filled.List, page == Page.LATEST) { page = Page.LATEST }
                    Tab(s.t("Report", "Signaler", "بلّغ"), Icons.Default.Add, page == Page.REPORT) { page = Page.REPORT }
                    Tab(s.t("Near me", "Près de moi", "حولي"), Icons.Default.LocationOn, page == Page.NEAR) { page = Page.NEAR }
                    Tab(s.emergency, Icons.Default.Call, page == Page.EMERGENCY, urgent = true) { page = Page.EMERGENCY }
                }
            },
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                FireMap(
                    camera = camera,
                    state = state,
                    selected = selected,
                    description = "${s.map}. ${headline(state, s)}",
                    onSelect = { selected = it },
                    modifier = Modifier.fillMaxSize(),
                )
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopPanel(state, s, { page = it }, model::update)
                    LayerChips(state, s, model::setHours, model::toggle)
                }
                if (selected == null) {
                    Column(
                        Modifier.align(Alignment.BottomEnd).padding(start = 10.dp, end = 10.dp, bottom = 34.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MapButton(s.t("Map style and layers", "Style et couches", "نمط الخريطة والطبقات"), LayersIcon) { page = Page.MAP }
                        MapButton(s.zoomIn, Icons.Default.Add) { camera.zoomBy(1.0) }
                        MapButton(s.zoomOut, null) { camera.zoomBy(-1.0) }
                        MapButton(s.wholeCountry, Icons.Default.Home) { camera.home() }
                    }
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth()) {
                    Text(
                        "© OpenMapTiles © OpenStreetMap · NASA · EMSC · Open-Meteo",
                        Modifier.align(Alignment.Start).background(Ink.night.copy(alpha = .75f)).padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                        color = Ink.soft,
                    )
                    selected?.let { pick ->
                        PickCard(
                            pick, state, s, Modifier.align(Alignment.CenterHorizontally).padding(10.dp).widthIn(max = 560.dp),
                            onClose = { selected = null },
                            onDelete = { model.deleteReport(it); selected = null },
                        )
                    }
                }
            }
        }

        page?.let { open ->
            ModalBottomSheet(
                onDismissRequest = { page = null },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Ink.panel,
                contentColor = Ink.text,
            ) {
                when (open) {
                    Page.LATEST -> LatestSheet(state, s, ::show)
                    Page.NEAR -> NearMeSheet(state, s, model::locate, model::locationDenied, ::show)
                    Page.EMERGENCY -> EmergencySheet(s)
                    Page.ALERTS -> AlertsSheet(state, s, model::setHome, model::setAlerts, model::readNotices)
                    Page.SETTINGS -> SettingsSheet(state, s, model::setLanguage, model::setHome, model::setNasaKey)
                    Page.MAP -> MapSheet(state, s, model::setLook, model::toggle)
                    Page.REPORT -> {
                        val center = remember { camera.center }
                        ReportSheet(state, s, center, { model.addReport(it); page = null }, { page = Page.EMERGENCY })
                    }
                    Page.SEARCH -> state.ground?.let { ground ->
                        SearchSheet(ground.places, s) { at, zoom ->
                            page = null
                            selected = null
                            camera.flyTo(at, zoom - 1)
                        }
                    }
                }
            }
        }
    }
}

/** Three sheets on top of each other. */
private val LayersIcon: ImageVector = ImageVector.Builder("Layers", 24.dp, 24.dp, 24f, 24f).apply {
    path(fill = SolidColor(Color.White)) {
        moveTo(12f, 2.5f); lineTo(21f, 8.5f); lineTo(12f, 14.5f); lineTo(3f, 8.5f); close()
        moveTo(5f, 12f); lineTo(3f, 13.3f); lineTo(12f, 19.3f); lineTo(21f, 13.3f); lineTo(19f, 12f); lineTo(12f, 16.7f); close()
    }
}.build()

internal fun problem(state: RadarState, s: Strings) = if (state.keyRefused) {
    s.t("NASA refused the key. Check it in the settings.", "La NASA a refusé la clé. Vérifiez-la dans les réglages.", "رفضت ناسا المفتاح. تحقّق منه في الإعدادات.")
} else s.noNetwork

/** The one line that matters. It never says "all clear", only what was or wasn't seen. */
private fun headline(state: RadarState, s: Strings): String = when {
    state.checkedAt == null -> if (state.loading) s.updating else if (state.failed) problem(state, s) else s.neverLoaded
    state.nothingPassed -> s.noPass(state.hours)
    state.fires.isEmpty() -> s.noFires
    else -> s.possibleFires(state.fires.size)
}

@Composable
private fun TopPanel(state: RadarState, s: Strings, onPage: (Page) -> Unit, onUpdate: () -> Unit) {
    val context = LocalContext.current
    Surface(shape = RoundedCornerShape(18.dp), color = Ink.panel) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("RADAR DZ", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                IconButton({ onPage(Page.SEARCH) }) { Icon(Icons.Default.Search, s.search) }
                IconButton({ onPage(Page.ALERTS) }) {
                    Icon(Icons.Default.Notifications, s.alerts, tint = if (state.alerts) Ink.blue else Ink.text)
                }
                IconButton({ onPage(Page.SETTINGS) }) { Icon(Icons.Default.Settings, s.t("Settings", "Réglages", "الإعدادات")) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(headline(state, s), style = MaterialTheme.typography.titleLarge)
                    state.newestData?.let {
                        Text(s.satelliteDataUntil(clock(context, it, s)), style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
                    }
                    if (state.failed && state.checkedAt != null) {
                        Text(problem(state, s), style = MaterialTheme.typography.bodyMedium, color = Ink.oldest)
                    }
                }
                if (state.loading) {
                    CircularProgressIndicator(
                        Modifier.padding(12.dp).size(24.dp).semantics { contentDescription = s.updating },
                        color = Ink.blue,
                        strokeWidth = 3.dp,
                    )
                } else if (!state.waitingForTap) {
                    IconButton(onUpdate) { Icon(Icons.Default.Refresh, s.update) }
                }
            }
            if (state.waitingForTap && !state.loading) {
                TextButton(onUpdate, Modifier.heightIn(min = 48.dp)) {
                    Icon(Icons.Default.Refresh, null, tint = Ink.blue)
                    Spacer(Modifier.width(8.dp))
                    Text(if (state.hasNasaKey) s.update else s.updateHeavy, color = Ink.blue, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/** The time span, then one switch for each kind of news with how many there are. */
@Composable
private fun LayerChips(state: RadarState, s: Strings, onHours: (Int) -> Unit, onToggle: (Layer) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box {
            Choice("${s.lastHours(state.hours)} ▾", false) { open = true }
            DropdownMenu(open, { open = false }, containerColor = Ink.raised) {
                for (h in listOf(6, 12, 24)) {
                    DropdownMenuItem({ Text(s.lastHours(h), style = MaterialTheme.typography.bodyLarge) }, { open = false; onHours(h) })
                }
            }
        }
        for (layer in Layer.entries) {
            val count = when (layer) {
                Layer.FIRES -> state.fires.size.takeIf { state.checkedAt != null && !state.nothingPassed }
                Layer.QUAKES -> state.quakes?.size
                Layer.WEATHER -> state.warned.size.takeIf { it > 0 }
                Layer.HEAT -> null
                Layer.REPORTS -> if (state.reports.isEmpty()) continue else state.reports.size
            }
            Choice(layerName(layer, s) + (count?.let { " $it" } ?: ""), layer in state.layers) { onToggle(layer) }
        }
    }
}

@Composable
private fun MapButton(label: String, icon: ImageVector?, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Ink.raised)
            .clickable(onClickLabel = label, onClick = onClick).semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        if (icon != null) Icon(icon, null, tint = Ink.text)
        else Box(Modifier.size(width = 16.dp, height = 2.5.dp).background(Ink.text))
    }
}

@Composable
internal fun CloseButton(label: String, onClick: () -> Unit) =
    IconButton(onClick) { Icon(Icons.Default.Close, label) }

@Composable
private fun androidx.compose.foundation.layout.RowScope.Tab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    urgent: Boolean = false,
    onClick: () -> Unit,
) = NavigationBarItem(
    selected = selected,
    onClick = onClick,
    icon = { Icon(icon, null) },
    label = { Text(label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 1) },
    colors = NavigationBarItemDefaults.colors(
        indicatorColor = if (urgent) Ink.call else Ink.raised,
        selectedIconColor = Ink.text,
        selectedTextColor = Ink.text,
        unselectedIconColor = if (urgent) Ink.fresh else Ink.soft,
        unselectedTextColor = if (urgent) Ink.fresh else Ink.soft,
    ),
)
