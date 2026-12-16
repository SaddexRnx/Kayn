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

/** The place [dy] units further down the screen than [p]. Keeps a point clear of the panels. */
fun below(p: LatLng, zoom: Double, dy: Double): LatLng {
    val w = Mercator.toWorld(p, zoom)
    return Mercator.toLatLng(WorldPoint(w.x, w.y + dy), zoom)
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
