package io.github.saddexrnx.radardz.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.saddexrnx.radardz.PlacedSpot
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.MapView
import io.github.saddexrnx.radardz.core.Outline
import io.github.saddexrnx.radardz.core.SpotKind
import io.github.saddexrnx.radardz.data.TileStore
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** Where the map is looking. All movement goes through [MapView], which the tests cover. */
@Stable
class MapCamera(center: LatLng = HOME, zoom: Double = -1.0) {
    var view by mutableStateOf(MapView(center, zoom, 0.0, 0.0))
        private set

    private var covered = 0.0

    /** [covered] is the height of the panel that lies over the top of the map. */
    fun resize(width: Int, height: Int, unit: Double, covered: Double) {
        this.covered = covered
        val first = view.zoom < 0
        view = view.copy(width = width.toDouble(), height = height.toDouble(), unit = unit)
        if (first) view = homeView()
    }

    /** The whole country, in the part of the map that the top panel leaves free. */
    private fun homeView(): MapView {
        val fit = min(view.width / 22.0, (view.height - covered) / 22.0) / view.unit
        val zoom = (ln(fit * 360.0 / 256.0) / ln(2.0)).coerceIn(MapView.MIN_ZOOM, 7.0)
        return view.copy(center = HOME, zoom = zoom).pan(0.0, covered / 2)
    }

    fun pan(by: Offset) { view = view.pan(by.x.toDouble(), by.y.toDouble()) }

    fun zoomBy(factor: Double, at: Offset? = null) {
        view = if (at == null) view.zoomBy(factor) else view.zoomBy(factor, at.x.toDouble(), at.y.toDouble())
    }

    suspend fun flyTo(target: LatLng, zoom: Double) {
        val from = view
        Animatable(0f).animateTo(1f, tween(650)) {
            val t = value.toDouble()
            view = view.copy(
                center = LatLng(
                    from.center.lat + (target.lat - from.center.lat) * t,
                    from.center.lng + (target.lng - from.center.lng) * t,
                ),
                zoom = from.zoom + (zoom - from.zoom) * t,
            )
        }
    }

    suspend fun home() = homeView().let { flyTo(it.center, it.zoom) }

    companion object {
        val HOME = LatLng(28.6, 1.7)
        val Saver: Saver<MapCamera, Any> = listSaver(
            save = { listOf(it.view.center.lat, it.view.center.lng, it.view.zoom) },
            restore = { MapCamera(LatLng(it[0], it[1]), it[2]) },
        )
    }
}

@Composable
fun rememberMapCamera() = rememberSaveable(saver = MapCamera.Saver) { MapCamera() }

/** Turns OpenStreetMap's light pictures into a dark map while keeping water blue. */
private val darken = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.40f, -0.93f, -0.10f, 0f, 170f,
            -0.27f, -0.27f, -0.10f, 0f, 176f,
            -0.27f, -0.93f, 0.56f, 0f, 188f,
            0f, 0f, 0f, 1f, 0f,
        ),
    ),
)

@Composable
fun FireMap(
    camera: MapCamera,
    tiles: TileStore,
    border: Outline?,
    fires: List<PlacedSpot>,
    usual: List<PlacedSpot>,
    selected: PlacedSpot?,
    me: LatLng?,
    now: Long,
    description: String,
    onSelect: (PlacedSpot?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val unit = (density.density * 0.72f).coerceAtLeast(1f).toDouble()
    val shownFires by rememberUpdatedState(fires)
    val shownUsual by rememberUpdatedState(usual)
    val select by rememberUpdatedState(onSelect)
    val path = remember { Path() }

    Canvas(
        modifier
            .semantics { contentDescription = description }
            .onSizeChanged { camera.resize(it.width, it.height, unit, 200.0 * density.density) }
            .pointerInput(Unit) {
                detectTransformGestures { at, pan, zoom, _ ->
                    camera.pan(pan)
                    if (zoom != 1f) camera.zoomBy(zoom.toDouble(), at)
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onDoubleTap = { camera.zoomBy(2.0, it) },
                    onTap = { tap ->
                        val reach = 26.dp.toPx()
                        fun closest(list: List<PlacedSpot>) = list
                            .map { it to (screen(camera.view, it.spot.at) - tap).getDistance() }
                            .filter { it.second <= reach }
                            .minByOrNull { it.second }?.first
                        select(closest(shownFires) ?: closest(shownUsual))
                    },
                )
            },
    ) {
        drawRect(Ink.night)
        if (camera.view.zoom < 0) return@Canvas
        tiles.version // draw again when a tile arrives
        drawTiles(camera.view, tiles)
        border?.let { drawBorder(camera.view, it, path) }
        usual.forEach { drawUsual(camera.view, it) }
        fires.asReversed().forEach { drawFire(camera.view, it, now) }
        selected?.let {
            drawCircle(Ink.text, 17.dp.toPx(), screen(camera.view, it.spot.at), style = Stroke(2.5.dp.toPx()))
        }
        me?.let {
            val p = screen(camera.view, it)
            drawCircle(Ink.blue.copy(alpha = .25f), 18.dp.toPx(), p)
            drawCircle(Ink.text, 8.dp.toPx(), p)
            drawCircle(Ink.blue, 6.dp.toPx(), p)
        }
    }
}

private fun screen(view: MapView, p: LatLng): Offset =
    view.toScreen(p).let { Offset(it.x.toFloat(), it.y.toFloat()) }

private fun DrawScope.drawTiles(view: MapView, tiles: TileStore) {
    val z = floor(view.zoom).toInt().coerceIn(2, tiles.maxZoom)
    val count = 1 shl z
    val side = 256.0 * 2.0.pow(view.zoom - z) * view.unit
    val origin = view.toScreen(LatLng(85.0511287798, -180.0))
    val left = floor(-origin.x / side).toInt()
    val right = floor((size.width - origin.x) / side).toInt()
    val top = floor(-origin.y / side).toInt().coerceAtLeast(0)
    val bottom = floor((size.height - origin.y) / side).toInt().coerceAtMost(count - 1)
    val filter = if (tiles.isCarto) null else darken
    for (x in left..right) for (y in top..bottom) {
        val column = x.mod(count)
        val x0 = (origin.x + x * side).roundToInt()
        val y0 = (origin.y + y * side).roundToInt()
        val x1 = (origin.x + (x + 1) * side).roundToInt()
        val y1 = (origin.y + (y + 1) * side).roundToInt()
        val place = IntOffset(x0, y0)
        val area = IntSize(x1 - x0, y1 - y0)
        val tile = tiles.get(z, column, y)
        if (tile != null) {
            drawImage(tile, dstOffset = place, dstSize = area, colorFilter = filter, filterQuality = FilterQuality.Low)
            continue
        }
        // While it loads, enlarge the piece of a wider tile that we already have.
        for (up in 1..4) {
            if (z - up < 0) break
            val wide = tiles.peek(z - up, column shr up, y shr up) ?: continue
            val part = wide.width shr up
            if (part == 0) break
            val mask = (1 shl up) - 1
            drawImage(
                wide,
                srcOffset = IntOffset((column and mask) * part, (y and mask) * part),
                srcSize = IntSize(part, part),
                dstOffset = place,
                dstSize = area,
                colorFilter = filter,
                filterQuality = FilterQuality.Low,
            )
            break
        }
    }
}

private fun DrawScope.drawBorder(view: MapView, border: Outline, path: Path) {
    path.rewind()
    border.points.forEachIndexed { i, p ->
        val s = screen(view, p)
        if (i == 0) path.moveTo(s.x, s.y) else path.lineTo(s.x, s.y)
    }
    path.close()
    drawPath(path, Ink.blue.copy(alpha = .75f), style = Stroke(1.5.dp.toPx(), join = StrokeJoin.Round))
}

private fun DrawScope.drawUsual(view: MapView, spot: PlacedSpot) {
    val p = screen(view, spot.spot.at)
    val r = (if (view.zoom < 6.5) 2.5.dp else 5.dp).toPx()
    drawCircle(Ink.night, r + 1.dp.toPx(), p)
    drawCircle(Ink.usual, r, p)
}

internal fun ageColor(spot: PlacedSpot, now: Long) = when ((now - spot.spot.lastSeen) / 3_600_000) {
    in Long.MIN_VALUE..5 -> Ink.fresh
    in 6..11 -> Ink.older
    else -> Ink.oldest
}

private fun DrawScope.drawFire(view: MapView, spot: PlacedSpot, now: Long) {
    check(spot.spot.kind == SpotKind.POSSIBLE_FIRE)
    val p = screen(view, spot.spot.at)
    val color = ageColor(spot, now)
    val r = (7 + min(7.0, sqrt(spot.spot.maxPower) * .7)).dp.toPx()
    drawCircle(color.copy(alpha = .28f), r * 1.8f, p)
    drawCircle(Ink.night, r + 1.5.dp.toPx(), p)
    drawCircle(color, r, p)
}
