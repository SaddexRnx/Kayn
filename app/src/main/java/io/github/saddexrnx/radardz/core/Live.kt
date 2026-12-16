package io.github.saddexrnx.radardz.core

import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs
import org.json.JSONArray
import org.json.JSONObject

data class Quake(val id: String, val at: LatLng, val magnitude: Double, val depthKm: Double, val time: Long)

/** A point or an earthquake with the place name people know. */
data class PlacedSpot(val spot: Spot, val near: Nearest?)
data class PlacedQuake(val quake: Quake, val near: Nearest?)

object Quakes {
    /** Reads the answers of EMSC and of USGS: both are GeoJSON, with small differences. */
    fun parse(text: String): List<Quake> {
        if (text.isBlank()) return emptyList()
        val features = JSONObject(text).getJSONArray("features")
        return (0 until features.length()).mapNotNull { i ->
            val f = features.getJSONObject(i)
            val p = f.getJSONObject("properties")
            val c = f.getJSONObject("geometry").getJSONArray("coordinates")
            val magnitude = p.optDouble("mag")
            val time = (p.opt("time") as? Number)?.toLong() ?: time(p.optString("time"))
            if (magnitude.isNaN() || time == null) return@mapNotNull null
            Quake(
                id = f.optString("id").ifEmpty { p.optString("unid") },
                at = LatLng(c.getDouble(1), c.getDouble(0)),
                magnitude = magnitude,
                depthKm = abs(if (c.length() > 2) c.optDouble(2, 0.0) else p.optDouble("depth", 0.0)),
                time = time,
            )
        }.sortedByDescending { it.time }
    }

    private fun time(iso: String): Long? = runCatching {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.ROOT)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(iso.take(19))?.time
    }.getOrNull()
}

enum class Danger(val icon: String) {
    HEAT("🌡️"), WIND("💨"), RAIN("🌧️"), STORM("⛈️"), SNOW("❄️"), DUST("🏜️"), FIRE_WEATHER("🔥")
}

data class Warning(val danger: Danger, val strong: Boolean)

/** One day of the forecast. */
data class Day(
    val date: String,
    val max: Double,
    val min: Double,
    val driest: Int,
    val gust: Double,
    val rain: Double,
    val code: Int,
) {
    /** Simple written limits, shown in the app. These are not the official warnings of Météo Algérie. */
    val warnings: List<Warning> = buildList {
        fun limit(danger: Danger, value: Double, watch: Double, strong: Double) {
            if (value >= watch) add(Warning(danger, value >= strong))
        }
        // The "30-30-30" rule that fire services use: hot, dry and windy at once.
        if (max >= 30 && driest <= 30 && gust >= 50) add(Warning(Danger.FIRE_WEATHER, true))
        limit(Danger.HEAT, max, 40.0, 45.0)
        limit(Danger.WIND, gust, 70.0, 90.0)
        limit(Danger.RAIN, rain, 25.0, 50.0)
        if (code >= 95) add(Warning(Danger.STORM, code >= 96))
        if (code in 71..77 || code in 85..86) add(Warning(Danger.SNOW, code == 75 || code == 86))
    }

    /** 1 (low) to 5 (extreme), from heat, dryness and wind. A wet day is always low. */
    val fireRisk: Int = if (rain >= 1) 1 else {
        fun steps(value: Double, vararg limits: Int) = limits.count { value >= it }
        val score = steps(max, 25, 30, 35, 40) + steps(100.0 - driest, 60, 70, 80) + steps(gust, 40, 60)
        when (score) { in 0..2 -> 1; in 3..4 -> 2; in 5..6 -> 3; 7 -> 4; else -> 5 }
    }
}

/** Now and the next days at the main town of a wilaya. [days] starts with today. */
data class WilayaWeather(
    val wilaya: Wilaya,
    val temperature: Double,
    val humidity: Int,
    val wind: Double,
    /** Where the wind comes from, in degrees. */
    val windFrom: Double?,
    val days: List<Day>,
    /** Desert dust in µg/m³, null when the service didn't say. */
    val dust: Double?,
) {
    val today: Day get() = days.first()
    val tomorrow: Day? get() = days.getOrNull(1)
    val warnings: List<Warning> = days.first().warnings +
        listOfNotNull(dust?.takeIf { it >= 400 }?.let { Warning(Danger.DUST, it >= 1000) })

    /** South of the Atlas there is too little to burn for a forest fire forecast to mean anything. */
    val hasForest: Boolean get() = wilaya.at.lat > 34.6
}

object Weather {
    /** The service answers in the order of the question, one entry for each wilaya. [today] is the date in Algiers. */
    fun parse(list: JSONArray, air: JSONArray?, wilayas: List<Wilaya>, today: String): List<WilayaWeather> {
        require(list.length() == wilayas.size) { "Expected ${wilayas.size} places, got ${list.length()}" }
        val dust = air?.takeIf { it.length() == wilayas.size }
        return wilayas.mapIndexedNotNull { i, w ->
            val now = list.getJSONObject(i).getJSONObject("current")
            val daily = list.getJSONObject(i).getJSONObject("daily")
            val dates = daily.getJSONArray("time")
            fun value(name: String, n: Int) = daily.optJSONArray(name)?.optDouble(n, 0.0) ?: 0.0
            // An old answer still holds good days. Those that are over are left out.
            val days = (0 until dates.length()).filter { dates.getString(it) >= today }.map {
                Day(
                    dates.getString(it), value("temperature_2m_max", it), value("temperature_2m_min", it),
                    value("relative_humidity_2m_min", it).toInt(), value("wind_gusts_10m_max", it),
                    value("precipitation_sum", it), value("weather_code", it).toInt(),
                )
            }
            if (days.isEmpty()) return@mapIndexedNotNull null
            WilayaWeather(
                wilaya = w,
                temperature = now.getDouble("temperature_2m"),
                humidity = now.optInt("relative_humidity_2m"),
                wind = now.optDouble("wind_speed_10m", 0.0),
                windFrom = now.optDouble("wind_direction_10m").takeIf { !it.isNaN() },
                days = days,
                dust = dust?.optJSONObject(i)?.optJSONObject("current")?.optDouble("dust")?.takeIf { !it.isNaN() },
            )
        }
    }
}

/** What one satellite gave. [newest] is null when it sent nothing. */
data class SatelliteStatus(val name: String, val newest: Long?)

/** Everything the server knows. A part that is null has never been loaded, which isn't the same as "none". */
data class Snapshot(
    val detections: List<Detection>,
    /** When NASA last answered the server, null when it never did. */
    val firesAt: Long?,
    val satellites: List<SatelliteStatus>,
    val quakes: List<Quake>?,
    val weather: List<WilayaWeather>?,
    /** Only those that people confirmed. */
    val confirmed: List<Report> = emptyList(),
) {
    companion object {
        private const val DAY = 86_400_000L

        fun parse(text: String, wilayas: List<Wilaya>, now: Long, keep: (LatLng) -> Boolean): Snapshot {
            val doc = JSONObject(text)
            val fires = doc.optJSONObject("fires") ?: JSONObject()
            val names = fires.keys().asSequence().toList()
            val found = names.map { name ->
                runCatching { Fires.parse(fires.getJSONObject(name).getString("data").reader().buffered(), keep) }.getOrDefault(emptyList())
            }
            fun <T> part(name: String, read: (JSONObject) -> T): T? =
                doc.optJSONObject(name)?.let { p -> runCatching { read(p) }.getOrNull() }
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT)
                .apply { timeZone = TimeZone.getTimeZone("Africa/Algiers") }.format(java.util.Date(now))
            return Snapshot(
                detections = found.flatten().filter { it.time >= now - DAY },
                firesAt = names.maxOfOrNull { fires.getJSONObject(it).optLong("at") },
                satellites = names.zip(found) { name, list -> SatelliteStatus(name, list.maxOfOrNull { it.time }) },
                quakes = part("quakes") { p -> Quakes.parse(p.getJSONObject("data").toString()).filter { it.time >= now - 7 * DAY } },
                weather = part("weather") { p ->
                    Weather.parse(p.getJSONArray("data"), doc.optJSONObject("air")?.optJSONArray("data"), wilayas, today)
                }?.takeIf { it.isNotEmpty() },
                confirmed = doc.optJSONArray("reports")?.let { r -> runCatching { Report.read(r.toString()) }.getOrNull() }.orEmpty(),
            )
        }
    }
}

sealed interface Alert {
    /** The same event never alerts twice. */
    val key: String

    data class Fire(val spot: PlacedSpot, val day: Long) : Alert {
        override val key = "fire:%.2f,%.2f:%d".format(Locale.ROOT, spot.spot.at.lat, spot.spot.at.lng, day)
    }
    data class Tremor(val quake: PlacedQuake) : Alert { override val key = "quake:${quake.quake.id}" }
    data class People(val report: Report) : Alert { override val key = "report:${report.id}" }
    /** A cold evening: people light heaters, and some of them kill with carbon monoxide. */
    data class Cold(val weather: WilayaWeather, val min: Double, val spell: Long) : Alert { override val key = "cold:$spell" }
    data class Sky(val weather: WilayaWeather, val warning: Warning, val date: String, val tomorrow: Boolean) : Alert {
        override val key = "sky:${weather.wilaya.code}:${warning.danger}:$date"
    }
}

object Alerts {
    private const val DAY = 86_400_000L
    const val FIRE_KM = 50.0
    const val QUAKE_KM = 150.0

    const val COLD = 5.0

    /** Evenings from November to March, at most once in five days, so that people still read it. */
    private fun cold(w: WilayaWeather, now: Long): Alert.Cold? {
        val algiers = java.util.Calendar.getInstance(TimeZone.getTimeZone("Africa/Algiers")).apply { timeInMillis = now }
        val month = algiers.get(java.util.Calendar.MONTH) + 1
        if (month in 4..10 || algiers.get(java.util.Calendar.HOUR_OF_DAY) !in 17..22) return null
        // The coldest hours of the coming night belong to tomorrow's date.
        val min = (w.tomorrow ?: w.today).min
        return if (min <= COLD) Alert.Cold(w, min, now / DAY / 5) else null
    }

    /** What is worth a notification for someone who lives in [home]. */
    fun pick(
        home: Wilaya, spots: List<PlacedSpot>, quakes: List<PlacedQuake>, weather: List<WilayaWeather>, now: Long,
        reports: List<Report> = emptyList(),
    ): List<Alert> = buildList {
        // One report can be a mistake. Two more people saying the same is news.
        reports.filter { it.yes >= 2 }.forEach { add(Alert.People(it)) }
        spots.filter { it.spot.kind == SpotKind.POSSIBLE_FIRE && now - it.spot.lastSeen <= DAY }
            .filter { it.near?.commune?.wilaya?.code == home.code || distanceKm(it.spot.at, home.at) <= FIRE_KM }
            .forEach { add(Alert.Fire(it, it.spot.lastSeen / DAY)) }
        quakes.filter { now - it.quake.time <= DAY }
            .filter { val q = it.quake; q.magnitude >= 5.5 || (q.magnitude >= 3.0 && distanceKm(q.at, home.at) <= QUAKE_KM) }
            .forEach { add(Alert.Tremor(it)) }
        weather.filter { it.wilaya.code == home.code }
            .forEach { w ->
                cold(w, now)?.let(::add)
                w.warnings.forEach { add(Alert.Sky(w, it, w.today.date, tomorrow = false)) }
                w.tomorrow?.let { d -> d.warnings.filter { it.strong }.forEach { add(Alert.Sky(w, it, d.date, tomorrow = true)) } }
            }
    }.distinctBy { it.key }
}

enum class ReportKind(val icon: String) {
    FIRE("🔥"), FLOOD("🌊"), WEATHER("🌧️"), ROAD("🚧"), ACCIDENT("🚗"), WATER("💧"),
    ELECTRICITY("⚡"), FUEL("⛽"), PRODUCT("🛒"), PRICE("💰"), INFRASTRUCTURE("🏚️"), OTHER("⚠️"),
}

/** Something people reported. Everybody sees it; [yes] others said "me too". */
data class Report(
    val id: String,
    val kind: ReportKind,
    val text: String,
    val at: LatLng,
    val time: Long,
    /** The last time somebody confirmed it. */
    val last: Long = time,
    val yes: Int = 0,
) {
    companion object {
        /** Kinds that a newer server may know and this app doesn't are left out. */
        fun read(text: String): List<Report> {
            val a = JSONArray(text)
            return (0 until a.length()).map { a.getJSONObject(it) }.mapNotNull { r ->
                val kind = ReportKind.entries.find { it.name == r.getString("kind") } ?: return@mapNotNull null
                Report(
                    r.getString("id"), kind, r.optString("text"), LatLng(r.getDouble("lat"), r.getDouble("lng")),
                    r.getLong("at"), r.getLong("last"), r.optInt("yes"),
                )
            }
        }

        /**
         * The list from the server, with what this phone just did: the server's copy can be a few minutes
         * behind, and nobody should see their own report vanish or a deleted one come back.
         */
        fun merge(server: List<Report>, done: Map<String, Done>, now: Long): List<Report> {
            val recent = done.filterValues { now - it.at < 5 * 60_000 }
            val changed = recent.mapNotNull { (id, d) ->
                d.report?.let { mine -> server.find { it.id == id }?.takeIf { it.yes >= mine.yes } ?: mine }
            }
            return changed + server.filter { it.id !in recent }
        }
    }

    /** What this phone did to a report at [at]. No [report] means it's gone. */
    data class Done(val report: Report?, val at: Long)
}
