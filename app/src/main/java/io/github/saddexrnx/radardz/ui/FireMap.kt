package io.github.saddexrnx.radardz.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.PathParser
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.google.gson.JsonObject
import io.github.saddexrnx.radardz.RadarState
import io.github.saddexrnx.radardz.core.Danger
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.PlacedQuake
import io.github.saddexrnx.radardz.core.PlacedSpot
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.ReportKind
import io.github.saddexrnx.radardz.core.SpotKind
import io.github.saddexrnx.radardz.core.Useful
import io.github.saddexrnx.radardz.core.UsefulKind
import io.github.saddexrnx.radardz.core.WilayaWeather
import io.github.saddexrnx.radardz.core.below
import io.github.saddexrnx.radardz.data.Layer
import io.github.saddexrnx.radardz.data.MapLook
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapLibreMapOptions
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression.get
import org.maplibre.android.style.expressions.Expression.has
import org.maplibre.android.style.expressions.Expression.interpolate
import org.maplibre.android.style.expressions.Expression.linear
import org.maplibre.android.style.expressions.Expression.not
import org.maplibre.android.style.expressions.Expression.stop
import org.maplibre.android.style.expressions.Expression.toColor
import org.maplibre.android.style.expressions.Expression.zoom
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.PropertyFactory.*
import org.maplibre.android.style.layers.RasterLayer
import org.maplibre.android.style.layers.SymbolLayer
import org.maplibre.android.style.layers.TransitionOptions
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.android.style.sources.RasterSource
import org.maplibre.android.style.sources.TileSet
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import org.maplibre.geojson.Polygon

/** Something on the map that can be tapped. */
sealed interface Pick {
    val at: LatLng

    data class Heat(val spot: PlacedSpot) : Pick { override val at get() = spot.spot.at }
    data class Tremor(val quake: PlacedQuake) : Pick { override val at get() = quake.quake.at }
    data class Sky(val weather: WilayaWeather) : Pick { override val at get() = weather.wilaya.at }
    data class Mine(val report: Report) : Pick { override val at get() = report.at }
    data class Spot(val place: Useful) : Pick { override val at get() = place.at }
}

/** Moves the map. Calls made before the map is ready are kept for later. */
class MapCamera {
    internal var map: MapLibreMap? = null
        set(value) { field = value; if (value != null) waiting?.let { waiting = null; it(value) } }
    private var waiting: ((MapLibreMap) -> Unit)? = null
    /** Parts of the map that lie under panels, in dp. */
    var top = 160.0
    var bottom = 0.0
    private var width = 0.0
    private var height = 0.0

    internal fun resize(width: Double, height: Double) {
        val first = this.width == 0.0
        this.width = width
        this.height = height
        if (first) home(animated = false)
    }

    private fun with(action: (MapLibreMap) -> Unit) { map?.let(action) ?: run { waiting = action } }

    fun zoomBy(steps: Double) = with { it.animateCamera(CameraUpdateFactory.zoomBy(steps), 250) }

    /** [covered] is the height of the card that will lie over the bottom of the map. */
    fun flyTo(at: LatLng, zoom: Double, covered: Double = bottom) = with { go(it, at, zoom, (covered - top) / 2, true) }

    /** The whole country, in the part of the map that the panels leave free. */
    fun home(animated: Boolean = true) = with {
        val fit = min((width - 24) / 21.2, (height - top - bottom - 12) / 22.2)
        go(it, HOME, ln(fit * 360.0 / 512.0) / ln(2.0), (bottom - top) / 2, animated)
    }

    /** Called when the panel gets its real height. Only moves the map if the user hasn't yet. */
    internal fun cover(bottom: Double) {
        if (kotlin.math.abs(bottom - this.bottom) < 4) return
        this.bottom = bottom
        if (!touched) home(animated = false)
    }
    internal var touched = false

    private fun go(map: MapLibreMap, at: LatLng, zoom: Double, down: Double, animated: Boolean) {
        // This map engine counts zoom levels one lower than the maths in core/Geo.kt.
        val center = below(at, zoom + 1, down)
        val update = CameraUpdateFactory.newCameraPosition(
            CameraPosition.Builder().target(center.forMap()).zoom(zoom).build(),
        )
        if (animated) map.animateCamera(update, 700) else map.moveCamera(update)
    }

    /** The middle of the part that can be seen. */
    val center: LatLng
        get() = map?.cameraPosition?.target?.let { c ->
            below(LatLng(c.latitude, c.longitude), map!!.cameraPosition.zoom + 1, -(bottom - top) / 2)
        } ?: HOME

    val zoom: Double get() = map?.cameraPosition?.zoom ?: 0.0

    /** The exact middle of the map, where the pin stands when a place is chosen. */
    val target: LatLng get() = map?.cameraPosition?.target?.let { LatLng(it.latitude, it.longitude) } ?: HOME

    private companion object { val HOME = LatLng(28.35, 1.65) }
}

private fun LatLng.forMap() = org.maplibre.android.geometry.LatLng(lat, lng)
private fun LatLng.point() = Point.fromLngLat(lng, lat)
private fun Color.hex() = "#%06X".format(0xFFFFFF and toArgb())

@Composable
fun FireMap(
    camera: MapCamera,
    state: RadarState,
    selected: Pick?,
    description: String,
    onSelect: (Pick?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val shown by rememberUpdatedState(state)
    val select by rememberUpdatedState(onSelect)
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }

    val view = remember {
        MapLibre.getInstance(context)
        val options = MapLibreMapOptions.createFromAttributes(context)
            .logoEnabled(false).attributionEnabled(false).compassEnabled(false)
            .rotateGesturesEnabled(false).tiltGesturesEnabled(false)
            .minZoomPreference(2.5).maxZoomPreference(17.0)
            .foregroundLoadColor(Ink.ground.toArgb())
        MapView(context, options).apply {
            onCreate(null)
            getMapAsync { ready ->
                ready.setLatLngBoundsForCameraTarget(LatLngBounds.from(41.0, 16.0, 13.0, -13.0))
                ready.addOnCameraMoveStartedListener { why ->
                    if (why == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) camera.touched = true
                }
                ready.addOnMapClickListener { at -> select(find(ready, at, shown, 24 * density)); true }
                camera.map = ready
                map = ready
            }
        }
    }
    DisposableEffect(lifecycle, view) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> view.onStart()
                Lifecycle.Event.ON_RESUME -> view.onResume()
                Lifecycle.Event.ON_PAUSE -> view.onPause()
                Lifecycle.Event.ON_STOP -> view.onStop()
                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) view.onPause()
            if (lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) view.onStop()
            camera.map = null
            view.onDestroy()
        }
    }

    AndroidView(
        { view },
        modifier
            .semantics { contentDescription = description }
            .onSizeChanged { camera.resize(it.width / density.toDouble(), it.height / density.toDouble()) },
    )

    val dark = Ink.dark
    LaunchedEffect(map, state.look, state.language, dark) {
        style = null
        map?.setStyle(Style.Builder().fromJson(styleJson(context, state.look, state.language, dark))) { ready ->
            if (state.look == MapLook.SPACE) addSpacePhoto(ready)
            addIcons(ready, density)
            addLayers(ready)
            style = ready
        }
    }
    LaunchedEffect(style, state.ground) { style?.set("border", listOfNotNull(state.ground?.let { border(it.border.points) })) }
    LaunchedEffect(style, state.fires, state.usual, state.now, state.layers) {
        style?.set("fires", if (Layer.FIRES in state.layers) state.fires.mapIndexed { i, f -> fire(f, i, state.now) } else emptyList())
        style?.set("usual", if (Layer.HEAT in state.layers) state.usual.mapIndexed { i, f -> feature(f.spot.at, i) } else emptyList())
    }
    LaunchedEffect(style, state.quakes, state.layers) {
        style?.set("quakes", if (Layer.QUAKES in state.layers) state.quakes.orEmpty().mapIndexed(::quake) else emptyList())
    }
    LaunchedEffect(style, state.weather, state.layers) {
        style?.set("weather", if (Layer.WEATHER in state.layers) state.weather.orEmpty().mapIndexed(::sky) else emptyList())
    }
    LaunchedEffect(style, state.reports, state.layers) {
        style?.set(
            "reports",
            if (Layer.REPORTS in state.layers) {
                state.reports.mapIndexed { i, r -> feature(r.at, i) { addProperty("icon", "report-${r.kind.name}") } }
            } else emptyList(),
        )
    }
    LaunchedEffect(style, state.near, state.useful) {
        val kind = state.near
        val points = withContext(Dispatchers.Default) {
            if (kind == null) emptyList()
            else state.useful?.of(kind).orEmpty().mapIndexed { i, p -> feature(p.at, i) { addProperty("icon", "near-${kind.name}") } }
        }
        style?.set("useful", points)
    }
    LaunchedEffect(style, selected, state.weather) { style?.set("plume", listOfNotNull(plume(selected, state))) }
    LaunchedEffect(style) {
        // Fires breathe slowly. People who switched animations off get a still map.
        val still = Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        val glow = style?.getLayerAs<CircleLayer>("fire-glow")
        if (glow == null || still) return@LaunchedEffect
        glow.circleOpacityTransition = TransitionOptions(1300, 0)
        glow.circleRadiusTransition = TransitionOptions(1300, 0)
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var wide = false
            while (style?.isFullyLoaded == true) {
                wide = !wide
                glow.setProperties(circleOpacity(if (wide) .16f else .34f), circleRadius(get(if (wide) "wide" else "glow")))
                delay(1400)
            }
        }
    }
    LaunchedEffect(style, selected) { style?.set("selected", listOfNotNull(selected?.let { feature(it.at, 0) })) }
    LaunchedEffect(style, state.me) { style?.set("me", listOfNotNull(state.me?.let { feature(it, 0) })) }
}

/** The nearest thing to the finger, fires first. A group of fires zooms in instead. */
private fun find(map: MapLibreMap, at: org.maplibre.android.geometry.LatLng, state: RadarState, reach: Float): Pick? {
    val p = map.projection.toScreenLocation(at)
    val box = RectF(p.x - reach, p.y - reach, p.x + reach, p.y + reach)
    for (layer in listOf("useful", "fires", "reports", "quakes", "weather", "usual")) {
        val ids = if (layer == "weather") arrayOf("weather", "weather-warning") else arrayOf(layer)
        val i = map.queryRenderedFeatures(box, *ids).minByOrNull {
            val g = it.geometry() as Point
            val s = map.projection.toScreenLocation(org.maplibre.android.geometry.LatLng(g.latitude(), g.longitude()))
            hypot(s.x - p.x, s.y - p.y)
        }?.getNumberProperty("i")?.toInt() ?: continue
        return when (layer) {
            "useful" -> state.near?.let { state.useful?.of(it)?.getOrNull(i) }?.let(Pick::Spot)
            "fires" -> state.fires.getOrNull(i)?.let(Pick::Heat)
            "usual" -> state.usual.getOrNull(i)?.let(Pick::Heat)
            "quakes" -> state.quakes?.getOrNull(i)?.let(Pick::Tremor)
            "weather" -> state.weather?.getOrNull(i)?.let(Pick::Sky)
            else -> state.reports.getOrNull(i)?.let(Pick::Mine)
        }
    }
    if (map.queryRenderedFeatures(box, "fire-groups", "useful-groups").isNotEmpty()) {
        map.animateCamera(CameraUpdateFactory.newLatLngZoom(at, map.cameraPosition.zoom + 2), 500)
    }
    return null
}

/** The map style lives in the app; only the language of the place names changes. */
private fun styleJson(context: Context, look: MapLook, language: Language, dark: Boolean): String {
    val file = when {
        look == MapLook.LIGHT -> "map_light.json"
        look == MapLook.SPACE || dark -> "map_dark.json"
        else -> "map_day.json"
    }
    val name = when (language) {
        Language.ARABIC -> """["coalesce",["get","name:ar"],["get","name"]]"""
        Language.FRENCH -> """["coalesce",["get","name:fr"],["get","name:latin"],["get","name"]]"""
        Language.ENGLISH -> """["coalesce",["get","name:en"],["get","name:latin"],["get","name"]]"""
    }
    return context.assets.open(file).bufferedReader().use { it.readText() }.replace("\"@name\"", name)
}

/** The day whose photo is complete. Today's is still being taken. */
fun spacePhotoDay(now: Long = System.currentTimeMillis()): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(now - 86_400_000L))

private fun addSpacePhoto(style: Style) {
    val tiles = TileSet(
        "2.1.0",
        "https://gibs.earthdata.nasa.gov/wmts/epsg3857/best/VIIRS_NOAA20_CorrectedReflectance_TrueColor/default/" +
            "${spacePhotoDay()}/GoogleMapsCompatible_Level9/{z}/{y}/{x}.jpg",
    ).apply { maxZoom = 9f }
    style.addSource(RasterSource("space", tiles, 256))
    style.addLayerBelow(RasterLayer("space", "space"), "boundary_state")
}

/** Badges for the map, drawn from the same signs as the rest of the app. */
private fun addIcons(style: Style, density: Float) {
    fun badge(sign: Sign, tone: Tone, filled: Boolean): Bitmap {
        val size = (32 * density).roundToInt()
        return Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { bitmap ->
            val canvas = Canvas(bitmap)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            fun square(inset: Float, color: Color) {
                paint.color = color.toArgb()
                val edge = inset * density
                canvas.drawRoundRect(edge, edge, size - edge, size - edge, (11 - inset) * density, (11 - inset) * density, paint)
            }
            square(0f, Ink.palette.halo)
            square(2f, if (filled) tone.on else tone.under)
            val path: Path = PathParser.createPathFromPathData(sign.path)
            path.transform(android.graphics.Matrix().apply { setScale(.75f * density, .75f * density); postTranslate(7 * density, 7 * density) })
            paint.color = (if (!filled) tone.on else if (Ink.dark) Ink.ground else Color.White).toArgb()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1.7f * density
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            canvas.drawPath(path, paint)
        }
    }
    Danger.entries.forEach {
        val tone = when (it) { Danger.RAIN, Danger.SNOW, Danger.STORM -> Ink.water; Danger.FIRE_WEATHER -> Ink.ember; else -> Ink.gold }
        style.addImage("watch-${it.name}", badge(it.sign, tone, false))
        style.addImage("strong-${it.name}", badge(it.sign, tone, true))
    }
    UsefulKind.entries.forEach { style.addImage("near-${it.name}", badge(it.sign, it.tone(), true)) }
    ReportKind.entries.forEach { style.addImage("report-${it.name}", badge(it.sign, it.tone(), true)) }
}

private fun addLayers(style: Style) {
    val bold = arrayOf("Noto Sans Bold")
    val halo = Ink.palette.halo.toArgb()
    val text = Ink.text.toArgb()
    val ember = Ink.ember.on.toArgb()
    val violet = Ink.violet.on.toArgb()
    val blue = Ink.water.on.toArgb()
    style.addSource(
        GeoJsonSource("fires", GeoJsonOptions().withCluster(true).withClusterMaxZoom(7).withClusterRadius(26)),
    )
    style.addSource(
        GeoJsonSource("useful", GeoJsonOptions().withCluster(true).withClusterMaxZoom(12).withClusterRadius(38)),
    )
    for (name in listOf("border", "usual", "quakes", "weather", "reports", "selected", "plume", "me")) style.addSource(GeoJsonSource(name))

    style.addLayer(
        LineLayer("border", "border").withProperties(
            lineColor(Ink.soft.toArgb()), lineWidth(1.6f), lineJoin("round"),
            // The outline is a simple one, so it steps aside when the map shows the exact border.
            lineOpacity(interpolate(linear(), zoom(), stop(6, .9f), stop(8, 0f))),
        ),
    )
    style.addLayer(FillLayer("plume", "plume").withProperties(fillColor(ember), fillOpacity(.2f)))
    style.addLayer(
        CircleLayer("usual", "usual").withProperties(
            circleColor(Ink.palette.usual.toArgb()), circleStrokeColor(halo), circleStrokeWidth(1f),
            circleRadius(interpolate(linear(), zoom(), stop(4, 2.2f), stop(8, 6f))),
        ),
    )
    style.addLayer(
        SymbolLayer("weather", "weather").withFilter(not(has("icon"))).withProperties(
            textField(get("t")), textFont(bold), textSize(13f), textColor(text), textHaloColor(halo), textHaloWidth(1.6f),
            // Above the town's name, and without pushing that name off the map.
            textOffset(arrayOf(0f, -1.3f)), textIgnorePlacement(true),
        ).apply { minZoom = 5f },
    )
    style.addLayer(
        SymbolLayer("weather-warning", "weather").withFilter(has("icon")).withProperties(
            iconImage(get("icon")), iconSize(.82f), iconAllowOverlap(true), iconIgnorePlacement(true), iconOffset(arrayOf(0f, -22f)),
        ),
    )
    style.addLayer(
        CircleLayer("quakes", "quakes").withProperties(
            circleRadius(get("r")), circleColor(violet), circleOpacity(.2f), circleStrokeColor(violet), circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        SymbolLayer("quake-text", "quakes").withProperties(
            textField(get("t")), textFont(bold), textSize(11f), textColor(text), textHaloColor(halo), textHaloWidth(1.4f),
        ),
    )
    style.addLayer(
        SymbolLayer("reports", "reports").withProperties(iconImage(get("icon")), iconAllowOverlap(true)),
    )
    style.addLayer(
        CircleLayer("fire-glow", "fires").withFilter(not(has("point_count"))).withProperties(
            circleRadius(get("glow")), circleColor(toColor(get("c"))), circleOpacity(.28f),
        ),
    )
    style.addLayer(
        CircleLayer("fires", "fires").withFilter(not(has("point_count"))).withProperties(
            circleRadius(get("r")), circleColor(toColor(get("c"))), circleStrokeColor(halo), circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        CircleLayer("fire-groups-glow", "fires").withFilter(has("point_count")).withProperties(
            circleRadius(23f), circleColor(ember), circleOpacity(.26f),
        ),
    )
    style.addLayer(
        CircleLayer("fire-groups", "fires").withFilter(has("point_count")).withProperties(
            circleRadius(14f), circleColor(ember), circleStrokeColor(halo), circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        SymbolLayer("fire-count", "fires").withFilter(has("point_count")).withProperties(
            textField("{point_count_abbreviated}"), textFont(bold), textSize(14f), textColor(Ink.onEmber.toArgb()), textAllowOverlap(true),
        ),
    )
    style.addLayer(
        CircleLayer("useful-groups", "useful").withFilter(has("point_count")).withProperties(
            circleRadius(15f), circleColor(text), circleStrokeColor(halo), circleStrokeWidth(2f),
        ),
    )
    style.addLayer(
        SymbolLayer("useful-count", "useful").withFilter(has("point_count")).withProperties(
            textField("{point_count_abbreviated}"), textFont(bold), textSize(12f), textColor(Ink.panel.toArgb()), textAllowOverlap(true),
        ),
    )
    style.addLayer(
        SymbolLayer("useful", "useful").withFilter(not(has("point_count"))).withProperties(iconImage(get("icon")), iconSize(.9f), iconAllowOverlap(true)),
    )
    style.addLayer(
        CircleLayer("selected", "selected").withProperties(
            circleRadius(20f), circleOpacity(0f), circleStrokeColor(text), circleStrokeWidth(2.5f),
        ),
    )
    style.addLayer(
        CircleLayer("me-glow", "me").withProperties(circleRadius(18f), circleColor(blue), circleOpacity(.25f)),
    )
    style.addLayer(
        CircleLayer("me", "me").withProperties(
            circleRadius(6.5f), circleColor(blue), circleStrokeColor(0xFFFFFFFF.toInt()), circleStrokeWidth(2.5f),
        ),
    )
}

/** Where the wind pushes the smoke of the chosen fire: about an hour of wind, 15° to each side. */
private fun plume(pick: Pick?, state: RadarState): Feature? {
    val fire = (pick as? Pick.Heat)?.takeIf { it.spot.spot.kind == SpotKind.POSSIBLE_FIRE } ?: return null
    val w = state.weatherNear(fire.at) ?: return null
    val from = w.windFrom ?: return null
    if (w.wind < 5) return null
    val km = w.wind.coerceIn(8.0, 40.0)
    val at = fire.at
    fun edge(turn: Double): Point {
        val a = Math.toRadians(from + 180 + turn)
        return Point.fromLngLat(at.lng + km * sin(a) / (111.3 * cos(Math.toRadians(at.lat))), at.lat + km * cos(a) / 111.3)
    }
    return Feature.fromGeometry(Polygon.fromLngLats(listOf(listOf(at.point()) + (-15..15 step 5).map { edge(it.toDouble()) } + at.point())))
}

private fun Style.set(source: String, features: List<Feature>) {
    if (isFullyLoaded) getSourceAs<GeoJsonSource>(source)?.setGeoJson(FeatureCollection.fromFeatures(features))
}

private fun border(points: List<LatLng>) =
    Feature.fromGeometry(LineString.fromLngLats((points + points.first()).map { it.point() }))

private fun feature(at: LatLng, index: Int, more: JsonObject.() -> Unit = {}): Feature =
    Feature.fromGeometry(at.point(), JsonObject().apply { addProperty("i", index); more() })

/** Bright while fresh, fading with the hours. */
internal fun ageColor(spot: PlacedSpot, now: Long) = when ((now - spot.spot.lastSeen) / 3_600_000) {
    in Long.MIN_VALUE..5 -> Ink.ember.on
    in 6..11 -> Ink.palette.older
    else -> Ink.gold.on
}

private fun fire(f: PlacedSpot, index: Int, now: Long) = feature(f.spot.at, index) {
    val r = 6.5 + min(6.5, sqrt(f.spot.maxPower) * .7)
    addProperty("r", r)
    addProperty("glow", r * 1.7)
    addProperty("wide", r * 2.5)
    addProperty("c", ageColor(f, now).hex())
}

private fun quake(index: Int, q: PlacedQuake) = feature(q.quake.at, index) {
    addProperty("r", (5 + q.quake.magnitude * 2.6).coerceIn(7.0, 24.0))
    addProperty("t", "%.1f".format(Locale.ROOT, q.quake.magnitude))
}

private fun sky(index: Int, w: WilayaWeather) = feature(w.wilaya.at, index) {
    addProperty("t", "${w.temperature.roundToInt()}°")
    (w.warnings.firstOrNull { it.strong } ?: w.warnings.firstOrNull())?.let {
        addProperty("icon", (if (it.strong) "strong-" else "watch-") + it.danger.name)
    }
}
