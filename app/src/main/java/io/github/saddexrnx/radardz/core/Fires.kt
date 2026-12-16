package io.github.saddexrnx.radardz.core

import java.io.BufferedReader
import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

enum class Certainty { LOW, NORMAL, HIGH }

/** One hot pixel seen by a satellite. */
data class Detection(
    val at: LatLng,
    val time: Long,
    val satellite: String,
    val certainty: Certainty,
    /** Fire radiative power in megawatts: how much heat the satellite measured. */
    val power: Double,
)

/** A place that glows nearly every day: a gas flare, a cement works, a steel plant. */
data class HeatSite(val at: LatLng, val usualPower: Double)

enum class SpotKind { POSSIBLE_FIRE, USUAL_HEAT }

/** Detections close to each other, shown as one point. */
data class Spot(
    val kind: SpotKind,
    val at: LatLng,
    val firstSeen: Long,
    val lastSeen: Long,
    val detections: Int,
    val maxPower: Double,
    val satellites: List<String>,
    val certainty: Certainty,
) {
    val id: String get() = "%.4f,%.4f,%d".format(java.util.Locale.ROOT, at.lat, at.lng, lastSeen)
}

object Fires {
    private const val GROUP_KM = 1.5
    private const val SITE_KM = 2.5
    private const val OIL_FIELD_KM = 15.0
    private const val SAHARA_LAT = 33.5

    /**
     * Reads a NASA FIRMS file line by line and keeps only what [keep] accepts, so a file that covers
     * half of Africa never sits in memory. Rows without a readable place or time are skipped.
     */
    fun parse(reader: BufferedReader, keep: (LatLng) -> Boolean): List<Detection> {
        val header = reader.readLine()?.split(',')?.map { it.trim().lowercase() } ?: return emptyList()
        val lat = header.indexOf("latitude")
        val lng = header.indexOf("longitude")
        val date = header.indexOf("acq_date")
        val time = header.indexOf("acq_time")
        val sat = header.indexOf("satellite")
        val conf = header.indexOf("confidence")
        val frp = header.indexOf("frp")
        require(lat >= 0 && lng >= 0 && date >= 0 && time >= 0) { "Not a FIRMS file" }
        val out = ArrayList<Detection>()
        while (true) {
            val line = reader.readLine() ?: break
            val cells = line.split(',')
            if (cells.size < header.size) continue
            val at = LatLng(
                cells[lat].toDoubleOrNull() ?: continue,
                cells[lng].toDoubleOrNull() ?: continue,
            )
            if (!keep(at)) continue
            out += Detection(
                at = at,
                time = parseTime(cells[date], cells[time]) ?: continue,
                satellite = satelliteName(cells.getOrElse(sat) { "" }),
                certainty = parseCertainty(cells.getOrElse(conf) { "" }),
                power = cells.getOrElse(frp) { "" }.toDoubleOrNull() ?: 0.0,
            )
        }
        return out
    }

    /** "2026-12-15" and "54" mean 00:54 UTC that day. */
    fun parseTime(date: String, time: String): Long? {
        val d = date.trim().split('-').mapNotNull { it.toIntOrNull() }
        val t = time.trim().toIntOrNull() ?: return null
        if (d.size != 3 || d[1] !in 1..12 || d[2] !in 1..31 || t / 100 !in 0..23 || t % 100 !in 0..59) return null
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(d[0], d[1] - 1, d[2], t / 100, t % 100, 0)
        }.timeInMillis
    }

    private fun parseCertainty(value: String): Certainty {
        val v = value.trim().lowercase()
        v.toIntOrNull()?.let {
            return when { it < 30 -> Certainty.LOW; it >= 80 -> Certainty.HIGH; else -> Certainty.NORMAL }
        }
        return when (v) { "l", "low" -> Certainty.LOW; "h", "high" -> Certainty.HIGH; else -> Certainty.NORMAL }
    }

    private fun satelliteName(code: String): String = when (code.trim()) {
        "N" -> "Suomi NPP"
        "N20", "1" -> "NOAA-20"
        "N21", "2" -> "NOAA-21"
        "A", "Aqua" -> "Aqua"
        "T", "Terra" -> "Terra"
        else -> code.trim()
    }

    /**
     * Heat next to a site that burns every day is normal there, unless it is far stronger than usual:
     * then it stays a possible fire, because a real one can start beside a refinery too. Deep in the
     * Sahara the search is wider, since the wells of one oil field are spread over many kilometres.
     */
    fun kindOf(d: Detection, sites: List<HeatSite>): SpotKind {
        val reach = if (d.at.lat < SAHARA_LAT) OIL_FIELD_KM else SITE_KM
        val near = sites.filter { distanceKm(it.at, d.at) <= reach }
        if (near.isEmpty()) return SpotKind.POSSIBLE_FIRE
        val usual = near.maxOf { it.usualPower }
        return if (d.power > maxOf(25.0, usual * 3)) SpotKind.POSSIBLE_FIRE else SpotKind.USUAL_HEAT
    }

    fun group(detections: List<Detection>, sites: List<HeatSite>): List<Spot> =
        detections.distinct().groupBy { kindOf(it, sites) }
            .flatMap { (kind, list) -> cluster(list).map { toSpot(kind, it) } }
            .sortedByDescending { it.lastSeen }

    private fun cluster(list: List<Detection>): List<List<Detection>> {
        val cell = 0.02
        fun key(p: LatLng) = floor(p.lat / cell).toInt() to floor(p.lng / cell).toInt()
        val grid = list.indices.groupBy { key(list[it].at) }
        val seen = BooleanArray(list.size)
        val result = ArrayList<List<Detection>>()
        for (start in list.indices) {
            if (seen[start]) continue
            seen[start] = true
            val queue = ArrayDeque(listOf(start))
            val group = ArrayList<Detection>()
            while (queue.isNotEmpty()) {
                val i = queue.removeFirst()
                group += list[i]
                val (r, c) = key(list[i].at)
                for (dr in -1..1) for (dc in -1..1) {
                    for (j in grid[(r + dr) to (c + dc)].orEmpty()) {
                        if (!seen[j] && distanceKm(list[i].at, list[j].at) <= GROUP_KM) {
                            seen[j] = true
                            queue += j
                        }
                    }
                }
            }
            result += group
        }
        return result
    }

    private fun toSpot(kind: SpotKind, d: List<Detection>) = Spot(
        kind = kind,
        at = LatLng(d.sumOf { it.at.lat } / d.size, d.sumOf { it.at.lng } / d.size),
        firstSeen = d.minOf { it.time },
        lastSeen = d.maxOf { it.time },
        detections = d.size,
        maxPower = d.maxOf { it.power },
        satellites = d.map { it.satellite }.distinct().sorted(),
        certainty = d.maxOf { it.certainty },
    )

    fun parseSites(text: String): List<HeatSite> =
        text.lineSequence().filter { it.isNotBlank() }.map { line ->
            val (lat, lng, power) = line.split('\t')
            HeatSite(LatLng(lat.toDouble(), lng.toDouble()), power.toDouble())
        }.toList()

    /** The small copy kept on the phone uses the same columns as NASA's files. */
    fun write(detections: List<Detection>): String = buildString {
        append("latitude,longitude,acq_date,acq_time,satellite,confidence,frp\n")
        val c = Calendar.getInstance(TimeZone.getTimeZone("UTC"))
        for (d in detections) {
            c.timeInMillis = d.time
            append(
                "%.5f,%.5f,%04d-%02d-%02d,%02d%02d,%s,%s,%.2f\n".format(
                    java.util.Locale.ROOT, d.at.lat, d.at.lng,
                    c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1, c.get(Calendar.DAY_OF_MONTH),
                    c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE),
                    d.satellite, d.certainty.name.lowercase(), d.power,
                ),
            )
        }
    }
}
