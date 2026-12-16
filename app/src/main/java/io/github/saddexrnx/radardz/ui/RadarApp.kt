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
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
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
import io.github.saddexrnx.radardz.PlacedSpot
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.RadarViewModel
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.data.TileStore
import kotlinx.coroutines.launch

private enum class Page { LATEST, NEAR, EMERGENCY, SEARCH, ABOUT }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadarApp(model: RadarViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val s = Strings.of(state.language)
    val context = LocalContext.current
    val tiles = remember { TileStore(context.applicationContext) }
    val camera = rememberMapCamera()
    val scope = rememberCoroutineScope()
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var selected by remember { mutableStateOf<PlacedSpot?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { model.autoUpdate() }
    LaunchedEffect(state.me) {
        if (page == Page.NEAR && state.insideAlgeria == true) state.me?.let { camera.flyTo(it, 9.0) }
    }
    BackHandler(selected != null) { selected = null }

    fun fly(to: LatLng, zoom: Double) = scope.launch { camera.flyTo(to, zoom) }
    fun show(spot: PlacedSpot) {
        page = null
        selected = spot
        fly(spot.spot.at, 9.0)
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
                    Tab(s.nearMe, Icons.Default.LocationOn, page == Page.NEAR) { page = Page.NEAR }
                    Tab(s.emergency, Icons.Default.Call, page == Page.EMERGENCY, urgent = true) { page = Page.EMERGENCY }
                }
            },
        ) { inner ->
            Box(Modifier.fillMaxSize().padding(inner)) {
                FireMap(
                    camera = camera,
                    tiles = tiles,
                    border = state.ground?.border,
                    fires = state.fires,
                    usual = state.usual,
                    selected = selected,
                    me = state.me,
                    now = state.now,
                    description = "${s.map}. ${headline(state, s)}",
                    onSelect = { selected = it },
                    modifier = Modifier.fillMaxSize(),
                )
                Column(Modifier.fillMaxWidth().statusBarsPadding().padding(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TopPanel(state, s, model.updateIsLight, { page = Page.SEARCH }, { page = Page.ABOUT }, model::setLanguage, model::update)
                    HourChips(state, s, model::setHours)
                }
                if (selected == null) {
                    Column(Modifier.align(Alignment.BottomEnd).padding(start = 10.dp, end = 10.dp, top = 10.dp, bottom = 30.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MapButton(s.zoomIn, Icons.Default.Add) { camera.zoomBy(2.0) }
                        MapButton(s.zoomOut, null) { camera.zoomBy(0.5) }
                        MapButton(s.wholeCountry, Icons.Default.Home) { scope.launch { camera.home() } }
                    }
                }
                Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        if (tiles.isCarto) "© OpenStreetMap contributors © CARTO · NASA FIRMS" else "© OpenStreetMap contributors · NASA FIRMS",
                        Modifier.align(Alignment.Start).background(Ink.night.copy(alpha = .75f)).padding(horizontal = 8.dp, vertical = 2.dp),
                        style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr),
                        color = Ink.soft,
                    )
                    selected?.let {
                        SpotCard(it, s, state.now, Modifier.padding(10.dp).widthIn(max = 560.dp)) { selected = null }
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
                    Page.ABOUT -> AboutSheet(state, s)
                    Page.SEARCH -> state.ground?.let { ground ->
                        SearchSheet(ground.places, s) { at, zoom ->
                            page = null
                            selected = null
                            fly(at, zoom)
                        }
                    }
                }
            }
        }
    }
}

/** The one line that matters. It never says "all clear", only what was or wasn't seen. */
private fun headline(state: RadarState, s: Strings): String = when {
    state.checkedAt == null -> if (state.loading) s.updating else if (state.failed) s.noNetwork else s.neverLoaded
    state.nothingPassed -> s.noPass(state.hours)
    state.fires.isEmpty() -> s.noFires
    else -> s.possibleFires(state.fires.size)
}

@Composable
private fun TopPanel(
    state: RadarState,
    s: Strings,
    light: Boolean,
    onSearch: () -> Unit,
    onAbout: () -> Unit,
    onLanguage: (Language) -> Unit,
    onUpdate: () -> Unit,
) {
    val context = LocalContext.current
    Surface(shape = RoundedCornerShape(18.dp), color = Ink.panel) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("RADAR DZ", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black))
                IconButton(onSearch) { Icon(Icons.Default.Search, s.search) }
                IconButton(onAbout) { Icon(Icons.Default.Info, s.about) }
                LanguageMenu(state.language, onLanguage)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(headline(state, s), style = MaterialTheme.typography.titleLarge)
                    state.newestData?.let {
                        Text(s.satelliteDataUntil(clock(context, it, s)), style = MaterialTheme.typography.bodyMedium, color = Ink.soft)
                    }
                    if (state.failed && state.checkedAt != null) {
                        Text(s.noNetwork, style = MaterialTheme.typography.bodyMedium, color = Ink.oldest)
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
                    Text(if (light) s.update else s.updateHeavy, color = Ink.blue, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun LanguageMenu(current: Language, onPick: (Language) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        TextButton({ open = true }) {
            Text(
                when (current) { Language.ARABIC -> "ع"; Language.FRENCH -> "FR"; Language.ENGLISH -> "EN" },
                Modifier.semantics { contentDescription = current.label },
                color = Ink.text,
                style = MaterialTheme.typography.labelLarge,
            )
        }
        DropdownMenu(open, { open = false }, containerColor = Ink.raised) {
            Language.entries.forEach {
                DropdownMenuItem({ Text(it.label, style = MaterialTheme.typography.bodyLarge) }, { open = false; onPick(it) })
            }
        }
    }
}

@Composable
private fun HourChips(state: RadarState, s: Strings, onPick: (Int) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        for (h in listOf(6, 12, 24)) {
            FilterChip(
                selected = state.hours == h,
                onClick = { onPick(h) },
                label = { Text(s.lastHours(h), style = MaterialTheme.typography.labelLarge) },
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = Ink.panel,
                    labelColor = Ink.soft,
                    selectedContainerColor = Ink.text,
                    selectedLabelColor = Ink.night,
                ),
                modifier = Modifier.heightIn(min = 40.dp),
            )
        }
    }
}

@Composable
private fun MapButton(label: String, icon: ImageVector?, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(Ink.panel)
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
