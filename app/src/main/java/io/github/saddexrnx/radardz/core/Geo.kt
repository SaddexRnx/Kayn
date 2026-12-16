package io.github.saddexrnx.radardz.core

import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sinh
import kotlin.math.sqrt
import kotlin.math.tan

data class LatLng(val lat: Double, val lng: Double)

data class WorldPoint(val x: Double, val y: Double)

/** Web Mercator, the projection used by the map tiles. World size is 256 units at zoom 0. */
object Mercator {
    private const val MAX_LAT = 85.0511

    fun worldSize(zoom: Double): Double = 256.0 * 2.0.pow(zoom)

    fun toWorld(p: LatLng, zoom: Double): WorldPoint {
        val size = worldSize(zoom)
        val lat = Math.toRadians(p.lat.coerceIn(-MAX_LAT, MAX_LAT))
        return WorldPoint(
            x = (p.lng + 180.0) / 360.0 * size,
            y = (1.0 - ln(tan(lat) + 1.0 / cos(lat)) / PI) / 2.0 * size,
        )
    }

    fun toLatLng(w: WorldPoint, zoom: Double): LatLng {
        val size = worldSize(zoom)
        return LatLng(
            lat = Math.toDegrees(atan(sinh(PI * (1.0 - 2.0 * w.y / size)))),
            lng = w.x / size * 360.0 - 180.0,
        )
    }
}

/**
 * The part of the map on screen. [unit] is how many pixels one world unit takes, so labels stay
 * readable on dense displays. Every change returns a new view, which keeps the gestures testable.
 */
data class MapView(
    val center: LatLng,
    val zoom: Double,
    val width: Double,
    val height: Double,
    val unit: Double = 1.0,
) {
    fun toScreen(p: LatLng): WorldPoint {
        val c = Mercator.toWorld(center, zoom)
        val w = Mercator.toWorld(p, zoom)
        return WorldPoint((w.x - c.x) * unit + width / 2, (w.y - c.y) * unit + height / 2)
    }

    fun toLatLng(x: Double, y: Double): LatLng {
        val c = Mercator.toWorld(center, zoom)
        return Mercator.toLatLng(
            WorldPoint(c.x + (x - width / 2) / unit, c.y + (y - height / 2) / unit),
            zoom,
        )
    }

    /** The finger moved by (dx, dy): the ground under it moves the same way. */
    fun pan(dx: Double, dy: Double): MapView =
        copy(center = limit(toLatLng(width / 2 - dx, height / 2 - dy)))

    /** Zooms so that the place under (x, y) stays under (x, y). */
    fun zoomBy(factor: Double, x: Double = width / 2, y: Double = height / 2): MapView {
        val next = (zoom + ln(factor) / ln(2.0)).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val anchor = toLatLng(x, y)
        val moved = copy(zoom = next)
        val now = moved.toScreen(anchor)
        return moved.pan(x - now.x, y - now.y)
    }

    private fun limit(p: LatLng) = LatLng(p.lat.coerceIn(17.0, 39.0), p.lng.coerceIn(-11.0, 14.0))

    companion object {
        const val MIN_ZOOM = 3.5
        const val MAX_ZOOM = 17.0
    }
}

fun distanceKm(a: LatLng, b: LatLng): Double {
    val dLat = Math.toRadians(b.lat - a.lat)
    val dLng = Math.toRadians(b.lng - a.lng)
    val h = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(a.lat)) * cos(Math.toRadians(b.lat)) * sin(dLng / 2).pow(2)
    return 2 * 6371.0 * atan2(sqrt(h), sqrt(1 - h))
}

/** A closed outline, for example the border of Algeria. */
class Outline(val points: List<LatLng>) {
    private val south = points.minOf { it.lat }
    private val north = points.maxOf { it.lat }
    private val west = points.minOf { it.lng }
    private val east = points.maxOf { it.lng }

    fun contains(p: LatLng): Boolean {
        if (p.lat < south || p.lat > north || p.lng < west || p.lng > east) return false
        var inside = false
        var j = points.lastIndex
        for (i in points.indices) {
            val a = points[i]
            val b = points[j]
            if ((a.lat > p.lat) != (b.lat > p.lat) &&
                p.lng < (b.lng - a.lng) * (p.lat - a.lat) / (b.lat - a.lat) + a.lng
            ) {
                inside = !inside
            }
            j = i
        }
        return inside
    }

    companion object {
        fun parse(text: String): Outline = Outline(
            text.lineSequence().filter { it.isNotBlank() }.map { line ->
                val (lat, lng) = line.split('\t')
                LatLng(lat.toDouble(), lng.toDouble())
            }.toList(),
        )
    }
}
