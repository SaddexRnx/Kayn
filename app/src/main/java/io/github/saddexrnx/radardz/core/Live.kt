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

/** Forecast for today at the main town of a wilaya. */
data class WilayaWeather(
    val wilaya: Wilaya,
    val temperature: Double,
    val humidity: Int,
    val wind: Double,
    val maxTemperature: Double,
    val maxGust: Double,
    val rain: Double,
    val code: Int,
    /** Desert dust in µg/m³, null when the service didn't say. */
    val dust: Double?,
) {
    /** Simple written limits, shown in the app. These are not the official warnings of Météo Algérie. */
    val warnings: List<Warning> = buildList {
        fun limit(danger: Danger, value: Double, watch: Double, strong: Double) {
            if (value >= watch) add(Warning(danger, value >= strong))
        }
        // The "30-30-30" rule that fire services use: hot, dry and windy at once.
        if (temperature >= 30 && humidity <= 30 && wind >= 30) add(Warning(Danger.FIRE_WEATHER, true))
        limit(Danger.HEAT, maxTemperature, 40.0, 45.0)
        limit(Danger.WIND, maxGust, 70.0, 90.0)
        limit(Danger.RAIN, rain, 25.0, 50.0)
        if (code >= 95) add(Warning(Danger.STORM, code >= 96))
        if (code in 71..77 || code in 85..86) add(Warning(Danger.SNOW, code == 75 || code == 86))
        limit(Danger.DUST, dust ?: 0.0, 400.0, 1000.0)
    }
}

object Weather {
    /** The service answers in the order of the question, one entry for each wilaya. */
    fun parse(weather: String, air: String?, wilayas: List<Wilaya>): List<WilayaWeather> {
        // For a single place the service sends the object itself, not a list.
        fun array(text: String) = JSONArray(if (text.trimStart().startsWith("{")) "[$text]" else text)
        val list = array(weather)
        require(list.length() == wilayas.size) { "Expected ${wilayas.size} places, got ${list.length()}" }
        val dust = air?.let { runCatching { array(it) }.getOrNull() }?.takeIf { it.length() == wilayas.size }
        return wilayas.mapIndexed { i, w ->
            val now = list.getJSONObject(i).getJSONObject("current")
            val day = list.getJSONObject(i).getJSONObject("daily")
            fun today(name: String) = day.getJSONArray(name).optDouble(0, 0.0)
            WilayaWeather(
                wilaya = w,
                temperature = now.getDouble("temperature_2m"),
                humidity = now.optInt("relative_humidity_2m"),
                wind = now.optDouble("wind_speed_10m", 0.0),
                maxTemperature = today("temperature_2m_max"),
                maxGust = today("wind_gusts_10m_max"),
                rain = today("precipitation_sum"),
                code = day.getJSONArray("weather_code").optInt(0),
                dust = dust?.optJSONObject(i)?.optJSONObject("current")?.optDouble("dust")?.takeIf { !it.isNaN() },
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
    data class Sky(val weather: WilayaWeather, val warning: Warning, val day: Long) : Alert {
        override val key = "sky:${weather.wilaya.code}:${warning.danger}:$day"
    }
}

object Alerts {
    private const val DAY = 86_400_000L
    const val FIRE_KM = 50.0
    const val QUAKE_KM = 150.0

    /** What is worth a notification for someone who lives in [home]. */
    fun pick(
        home: Wilaya, spots: List<PlacedSpot>, quakes: List<PlacedQuake>, weather: List<WilayaWeather>, now: Long,
    ): List<Alert> = buildList {
        spots.filter { it.spot.kind == SpotKind.POSSIBLE_FIRE && now - it.spot.lastSeen <= DAY }
            .filter { it.near?.commune?.wilaya?.code == home.code || distanceKm(it.spot.at, home.at) <= FIRE_KM }
            .forEach { add(Alert.Fire(it, it.spot.lastSeen / DAY)) }
        quakes.filter { now - it.quake.time <= DAY }
            .filter { val q = it.quake; q.magnitude >= 5.5 || (q.magnitude >= 3.0 && distanceKm(q.at, home.at) <= QUAKE_KM) }
            .forEach { add(Alert.Tremor(it)) }
        weather.filter { it.wilaya.code == home.code }
            .forEach { w -> w.warnings.forEach { add(Alert.Sky(w, it, now / DAY)) } }
    }.distinctBy { it.key }
}

enum class ReportKind(val icon: String) {
    FIRE("🔥"), FLOOD("🌊"), WEATHER("🌧️"), ROAD("🚧"), ACCIDENT("🚗"), WATER("💧"),
    ELECTRICITY("⚡"), FUEL("⛽"), PRODUCT("🛒"), PRICE("💰"), INFRASTRUCTURE("🏚️"), OTHER("⚠️"),
}

/** A note the user wrote. It lives on this phone until they send it to someone. */
data class Report(val id: Long, val kind: ReportKind, val text: String, val at: LatLng, val time: Long) {
    companion object {
        fun write(list: List<Report>): String = JSONArray().apply {
            list.forEach {
                put(
                    JSONObject().put("id", it.id).put("kind", it.kind.name).put("text", it.text)
                        .put("lat", it.at.lat).put("lng", it.at.lng).put("time", it.time),
                )
            }
        }.toString()

        fun read(text: String): List<Report> = runCatching {
            val a = JSONArray(text)
            (0 until a.length()).map { a.getJSONObject(it) }.map {
                Report(
                    it.getLong("id"), ReportKind.valueOf(it.getString("kind")), it.getString("text"),
                    LatLng(it.getDouble("lat"), it.getDouble("lng")), it.getLong("time"),
                )
            }
        }.getOrDefault(emptyList())
    }
}
