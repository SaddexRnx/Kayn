package io.github.saddexrnx.kayn.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetScaffold
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetScaffoldState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import io.github.saddexrnx.kayn.Locating
import io.github.saddexrnx.kayn.REPORTS_EVERY
import io.github.saddexrnx.kayn.KaynViewModel
import io.github.saddexrnx.kayn.core.LatLng
import io.github.saddexrnx.kayn.core.SpotKind
import io.github.saddexrnx.kayn.core.UsefulKind
import io.github.saddexrnx.kayn.data.Layer
import io.github.saddexrnx.kayn.data.MapLook
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** What covers the map. Null means the map itself. */
enum class Page { WILAYA, REPORT, ALERTS, EMERGENCY, SEARCH, SETTINGS }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KaynApp(model: KaynViewModel) {
    val state by model.state.collectAsStateWithLifecycle()
    val s = Strings.of(state.language)
    val camera = remember { MapCamera() }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val sheet = rememberBottomSheetScaffoldState()
    var page by rememberSaveable { mutableStateOf<Page?>(null) }
    var selected by remember { mutableStateOf<Pick?>(null) }
    var layers by rememberSaveable { mutableStateOf(false) }
    var focus by rememberSaveable { mutableStateOf<Layer?>(null) }
    var peek by remember { mutableStateOf(300.dp) }
    val draft = rememberReportDraft()
    var help by rememberSaveable { mutableStateOf<HelpPage?>(null) }
    var placing by rememberSaveable { mutableStateOf(false) }
    val locate = rememberLocate(model)
    if (!state.welcomed) {
        androidx.compose.foundation.layout.Box(Modifier.fillMaxSize().background(Ink.ground)) { WelcomePage(s, model::locate, model::welcome) }
        return
    }

    LifecycleEventEffect(Lifecycle.Event.ON_START) { model.autoUpdate() }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                model.autoUpdate()
                model.updateReports()
                delay(REPORTS_EVERY)
            }
        }
    }
    LaunchedEffect(page, selected) { model.forgetRefusal() }
    StatusBarIcons(light = !Ink.dark && state.look != MapLook.SPACE || page != null && !Ink.dark)

    // Where "nearest" is measured from: the user, or the middle of the map when asked or when the position isn't known.
    var here by remember { mutableStateOf<LatLng?>(null) }
    var middle by remember { mutableStateOf(camera.center) }
    val me = state.me?.takeIf { state.insideAlgeria == true }
    val from = here ?: me ?: middle

    fun lower() { scope.launch { sheet.bottomSheetState.partialExpand() } }
    fun show(pick: Pick) {
        page = null
        selected = pick
        lower()
        val covered = when (pick) {
            is Pick.Heat -> if (pick.spot.spot.kind == SpotKind.POSSIBLE_FIRE) 470.0 else 300.0
            is Pick.Sky -> 420.0
            is Pick.Spot -> 430.0
            else -> 320.0
        }
        camera.flyTo(pick.at, when (pick) { is Pick.Sky -> 6.5; is Pick.Spot -> 14.5; else -> 8.5 }, covered)
    }
    fun near(kind: UsefulKind?) {
        page = null
        selected = null
        focus = null
        here = null
        // With the whole country in view, the middle is just desert: the user's wilaya says more.
        middle = state.home?.at?.takeIf { camera.zoom < 6.5 } ?: camera.center
        model.showNear(kind)
        if (kind != null && state.me == null) locate()
        lower()
    }
    // Zooms so that the five nearest places fit, once the list and the position are known.
    LaunchedEffect(state.near, state.useful, here, me) {
        val kind = state.near ?: return@LaunchedEffect
        val km = state.useful?.nearest(kind, from, 5)?.lastOrNull()?.second ?: return@LaunchedEffect
        camera.flyTo(from, when { km < 1.5 -> 13.0; km < 4 -> 11.8; km < 10 -> 10.5; km < 30 -> 9.0; km < 80 -> 7.6; else -> 5.8 })
    }
    // The panel steps aside once its new height is known, so this waits for the next frame.
    LaunchedEffect(selected, placing) { if (selected != null || placing) sheet.bottomSheetState.partialExpand() }
    LaunchedEffect(sheet.bottomSheetState.currentValue) { if (sheet.bottomSheetState.currentValue != SheetValue.Expanded) focus = null }
    LaunchedEffect(state.me) { state.me?.let { if (page == null && state.insideAlgeria == true) camera.flyTo(it, 8.0) } }

    CompositionLocalProvider(
        LocalLayoutDirection provides if (state.language.rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
        Box(Modifier.fillMaxSize().background(Ink.ground)) {
            Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = BAR)) {
            BottomSheetScaffold(
                scaffoldState = sheet,
                sheetPeekHeight = if (selected != null || placing) 0.dp else peek,
                sheetShape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                sheetContainerColor = Ink.panel,
                sheetContentColor = Ink.text,
                sheetShadowElevation = 18.dp,
                sheetDragHandle = null,
                containerColor = Ink.ground,
                sheetContent = {
                    val kind = state.near
                    if (kind != null) NearSheet(
                        kind, from, here == null && me != null, state, s,
                        onPeek = { peek = it; camera.cover(it.value.toDouble()) },
                        onLocate = { here = null; locate() },
                        onHere = { here = camera.center },
                        onSelect = ::show,
                        onClose = { near(null) },
                    ) else HomeSheet(
                        state, s, focus,
                        onFocus = { l ->
                            focus = if (focus == l) null else l
                            scope.launch { if (focus == null) sheet.bottomSheetState.partialExpand() else sheet.bottomSheetState.expand() }
                        },
                        onPeek = { height ->
                            peek = height
                            camera.cover(height.value.toDouble())
                        },
                        onUpdate = model::update,
                        onHours = model::setHours,
                        onSelect = ::show,
                    )
                },
            ) {
                Box(Modifier.fillMaxSize()) {
                FireMap(
                    camera = camera,
                    state = state,
                    selected = selected,
                    description = "${s.map}. ${headline(state, s)}",
                    onSelect = { if (!placing) { if (it == null) selected = null else show(it) } },
                    modifier = Modifier.fillMaxSize(),
                )
                Text(
                    "© OpenMapTiles © OpenStreetMap",
                    Modifier.align(Alignment.BottomStart).padding(start = 14.dp, bottom = (if (selected != null || placing) 8.dp else peek) + 8.dp)
                        .background(Ink.palette.halo.copy(alpha = .7f), CircleShape).padding(horizontal = 8.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall.copy(textDirection = TextDirection.Ltr, fontSize = 10.sp), color = Ink.soft,
                )
                }
            }
            }

            if (placing) {
                PlacePicker(
                    state, s, camera,
                    onDone = { draft.at = it; draft.here = false; placing = false; page = Page.REPORT },
                    onCancel = { placing = false; page = Page.REPORT },
                )
            } else {
                if (sheet.bottomSheetState.targetValue != SheetValue.Expanded) {
                    LiveLine(state, s, Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 116.dp))
                    NearChips(state, s, Modifier.statusBarsPadding().padding(top = 66.dp), ::near)
                }
                Row(
                    Modifier.statusBarsPadding().padding(horizontal = 16.dp, vertical = 12.dp).widthIn(max = 620.dp),
                    Arrangement.spacedBy(10.dp),
                ) {
                    Press(
                        { page = Page.SEARCH }, Modifier.weight(1f).shadow(10.dp, CircleShape).height(50.dp),
                        CircleShape, Ink.panel, align = Alignment.CenterStart,
                    ) {
                        Row(Modifier.padding(horizontal = 18.dp), Arrangement.spacedBy(12.dp), Alignment.CenterVertically) {
                            Mark(24.dp)
                            Text(
                                s.t("Search a town or wilaya", "Chercher une commune", "ابحث عن بلدية أو ولاية"), Modifier.weight(1f),
                                color = Ink.soft, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                            )
                            SignIcon(Sign.SEARCH, 21.dp, Ink.soft)
                        }
                    }
                    RoundButton(Sign.LAYERS, s.t("Map style and filters", "Apparence et filtres", "شكل الخريطة وما يظهر عليها")) { layers = true }
                    RoundButton(Sign.GEAR, s.t("Settings", "Réglages", "الإعدادات")) { page = Page.SETTINGS }
                }
                AnimatedVisibility(
                    selected == null && sheet.bottomSheetState.targetValue != SheetValue.Expanded,
                    Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 16.dp, bottom = BAR + peek + 14.dp),
                    enter = fadeIn(), exit = fadeOut(tween(90)),
                ) {
                    RoundButton(Sign.LOCATE, s.t("My position", "Ma position", "موقعي"), onClick = {
                        val me = state.me
                        if (me != null && state.insideAlgeria == true) camera.flyTo(me, 8.0)
                        locate()
                    })
                }
            }

            BackHandler(state.near != null && selected == null && page == null && !placing) { near(null) }
            AnimatedContent(
                selected,
                Modifier.align(Alignment.BottomCenter),
                transitionSpec = {
                    (slideInVertically(tween(260)) { it } + fadeIn(tween(160))) togetherWith (slideOutVertically(tween(200)) { it } + fadeOut(tween(200)))
                },
                contentAlignment = Alignment.BottomCenter,
                label = "details",
            ) { pick ->
                if (pick != null) {
                    BackHandler { selected = null }
                    Details(
                        pick, state, s,
                        onClose = { selected = null },
                        onSee = { draft.start(it); selected = null; page = Page.REPORT },
                        onAnswer = { r, vote -> model.answer(r, vote) { if (vote != "yes") selected = null } },
                        onDelete = { r -> model.remove(r) { selected = null } },
                        onSafe = { selected = null; help = HelpPage.FAMILY; page = Page.EMERGENCY },
                        onLocate = locate,
                    )
                }
            }

            AnimatedContent(
                page,
                transitionSpec = {
                    (fadeIn(tween(200)) + slideInVertically(tween(260)) { it / 18 }) togetherWith fadeOut(tween(140))
                },
                label = "page",
            ) { open ->
                if (open != null) {
                    BackHandler { page = null }
                    // Touches must not fall through to the map underneath.
                    Box(Modifier.fillMaxSize().background(Ink.ground).pointerInput(Unit) { detectTapGestures { } }.statusBarsPadding().navigationBarsPadding()) {
                        when (open) {
                            Page.WILAYA -> WilayaPage(state, s, model::setHome, { page = Page.SETTINGS }, ::show)
                            Page.ALERTS -> AlertsPage(state, s, model::setHome, model::setAlerts, model::readNotices)
                            Page.EMERGENCY -> EmergencyPage(state, s, help, { help = it }, locate, ::near, model::setFamily, model::setCard)
                            Page.SETTINGS -> SettingsPage(state, s, { page = null }, model::setLanguage, model::setShade, model::setBigText, { page = Page.ALERTS }, model::locate, model::forgetMe)
                            Page.SEARCH -> SearchPage(state, s, { page = null }) { at, zoom ->
                                page = null
                                selected = null
                                lower()
                                camera.flyTo(at, zoom)
                            }
                            Page.REPORT -> ReportPage(
                                state, s, draft,
                                onClose = { page = null },
                                onPlace = { page = null; placing = true },
                                onLocate = locate,
                                onEmergency = { page = Page.EMERGENCY },
                                onSend = { kind, text, at -> model.send(kind, text, at) { draft.clear(); show(Pick.Mine(it)) } },
                            )
                        }
                    }
                }
            }

            if (!placing && selected == null && page != Page.REPORT && page != Page.SEARCH && page != Page.SETTINGS) {
                TabBar(Modifier.align(Alignment.BottomCenter), page, s) { page = it; help = null }
            }
        }

        if (layers) {
            ModalBottomSheet(
                onDismissRequest = { layers = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
                containerColor = Ink.panel,
                contentColor = Ink.text,
                dragHandle = { Grabber() },
            ) { MapSheet(
                    state, s,
                    { look ->
                        model.setLook(look)
                        if (look == MapLook.SPACE) camera.home() // the photo is made to be seen from far away
                    },
                    model::toggle,
                ) }
        }
        BackHandler(page == null && selected == null && sheet.bottomSheetState.currentValue == SheetValue.Expanded) { focus = null; lower() }
        BackHandler(placing) { placing = false; page = Page.REPORT }
    }
    LaunchedEffect(peek, density) { camera.cover(peek.value.toDouble()) }
}

private val BAR = 78.dp

/** Dark icons on a light screen and the other way round. */
@Composable
private fun StatusBarIcons(light: Boolean) {
    val view = LocalView.current
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = !Ink.dark
        }
    }
}

@Composable
private fun TabBar(modifier: Modifier, page: Page?, s: Strings, onPage: (Page?) -> Unit) = Column(modifier.fillMaxWidth().background(Ink.panel)) {
    Line()
    Row(Modifier.navigationBarsPadding().height(BAR).align(Alignment.CenterHorizontally).widthIn(max = 560.dp), verticalAlignment = Alignment.CenterVertically) {
        Tab(Sign.MAP, s.map, page == null) { onPage(null) }
        Tab(Sign.HOME, s.t("My wilaya", "Ma wilaya", "ولايتي"), page == Page.WILAYA) { onPage(Page.WILAYA) }
        Box(Modifier.weight(1f), Alignment.Center) {
            Press(
                { onPage(Page.REPORT) }, Modifier.size(56.dp), RoundedCornerShape(20.dp), Ink.text, Ink.panel,
                label = s.t("New report", "Nouveau signalement", "بلاغ جديد"),
            ) { SignIcon(Sign.PLUS, 28.dp, strong = true) }
        }
        Tab(Sign.BELL, s.alerts, page == Page.ALERTS) { onPage(Page.ALERTS) }
        Tab(Sign.PHONE, s.emergency, page == Page.EMERGENCY) { onPage(Page.EMERGENCY) }
    }
}

@Composable
private fun RowScope.Tab(sign: Sign, name: String, on: Boolean, onClick: () -> Unit) =
    Press(onClick, Modifier.weight(1f).height(62.dp), RoundedCornerShape(20.dp), content = if (on) Ink.text else Ink.soft, selected = on) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SignIcon(sign, 24.dp, strong = on)
            Text(
                name, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
    }

/** The map with a pin in the middle: the user moves the map under it. */
@Composable
private fun PlacePicker(state: io.github.saddexrnx.kayn.KaynState, s: Strings, camera: MapCamera, onDone: (LatLng) -> Unit, onCancel: () -> Unit) = Box(Modifier.fillMaxSize()) {
    // The map ends above the tab bar, so its middle is a little above the middle of the screen.
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = BAR), Alignment.Center) {
        Box(Modifier.size(12.dp).background(Color.White, CircleShape).padding(3.dp).background(Ink.ember.on, CircleShape))
        SignIcon(Sign.PIN, 52.dp, Ink.ember.on, strong = true, modifier = Modifier.padding(bottom = 0.dp).align(Alignment.Center).padding(bottom = 46.dp).size(52.dp))
    }
    Column(
        Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Ink.panel, RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .navigationBarsPadding().padding(20.dp),
        Arrangement.spacedBy(14.dp),
    ) {
        Text(s.t("Move the map under the pin", "Déplacez la carte sous le repère", "حرّك الخريطة تحت الدبوس"), style = MaterialTheme.typography.titleLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            QuietButton(s.t("Cancel", "Annuler", "إلغاء"), modifier = Modifier.weight(1f), onClick = onCancel)
            MainButton(s.t("It's here", "C'est ici", "هذا هو المكان"), Sign.CHECK, Modifier.weight(1.4f)) { onDone(camera.target) }
        }
    }
}

/** Asks for the position, with the system's permission question the first time. */
@Composable
private fun rememberLocate(model: KaynViewModel): () -> Unit {
    val context = androidx.compose.ui.platform.LocalContext.current
    val wanted = arrayOf(android.Manifest.permission.ACCESS_COARSE_LOCATION, android.Manifest.permission.ACCESS_FINE_LOCATION)
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions(),
    ) { answer -> if (answer.values.any { it }) model.locate() else model.locationDenied() }
    return {
        val allowed = wanted.any {
            androidx.core.content.ContextCompat.checkSelfPermission(context, it) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
        if (allowed) model.locate() else ask.launch(wanted)
    }
}

/** What to say about the position, or null when all is well. */
fun locationProblem(state: io.github.saddexrnx.kayn.KaynState, s: Strings): String? = when (state.locating) {
    Locating.NOT_FOUND -> s.locationNotFound
    Locating.DENIED -> s.locationDenied
    Locating.SEARCHING -> s.locating
    else -> if (state.insideAlgeria == false) s.outsideAlgeria else null
}
