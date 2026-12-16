package io.github.saddexrnx.radardz.data

import android.content.Context
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Quake
import io.github.saddexrnx.radardz.core.Quakes
import io.github.saddexrnx.radardz.core.Weather
import io.github.saddexrnx.radardz.core.Wilaya
import io.github.saddexrnx.radardz.core.WilayaWeather
import java.io.File
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/** An answer and when it was given. */
data class Dated<T>(val value: T, val at: Long)

/** Earthquakes (EMSC, or USGS when EMSC is down) and weather (Open-Meteo). Both are small and need no key. */
class LiveFeed(context: Context) {
    private val folder = File(context.filesDir, "live").apply { mkdirs() }
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    suspend fun quakes(): Dated<List<Quake>> = withContext(Dispatchers.IO) {
        val start = SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date(System.currentTimeMillis() - QUAKE_DAYS * FireFeed.DAY))
        val text = try {
            get("https://www.seismicportal.eu/fdsnws/event/1/query?format=json&minlat=18.5&maxlat=38.5&minlon=-9&maxlon=12.5&limit=500&start=$start")
                .also { Quakes.parse(it) }
        } catch (_: Exception) {
            get("https://earthquake.usgs.gov/fdsnws/event/1/query?format=geojson&minlatitude=18.5&maxlatitude=38.5&minlongitude=-9&maxlongitude=12.5&starttime=$start")
        }
        val list = Quakes.parse(text)
        save("quakes", text)
        Dated(list, System.currentTimeMillis())
    }

    suspend fun weather(wilayas: List<Wilaya>): Dated<List<WilayaWeather>> = withContext(Dispatchers.IO) {
        fun line(value: (LatLng) -> Double) = wilayas.joinToString(",") { "%.3f".format(Locale.ROOT, value(it.at)) }
        val where = "latitude=${line { it.lat }}&longitude=${line { it.lng }}&timezone=Africa%2FAlgiers"
        val weather = get(
            "https://api.open-meteo.com/v1/forecast?$where&forecast_days=1" +
                "&current=temperature_2m,relative_humidity_2m,wind_speed_10m" +
                "&daily=temperature_2m_max,wind_gusts_10m_max,precipitation_sum,weather_code",
        )
        // Dust is a second service. The weather is still useful without it.
        val air = runCatching { get("https://air-quality-api.open-meteo.com/v1/air-quality?$where&current=dust") }.getOrNull()
        val list = Weather.parse(weather, air, wilayas)
        if (wilayas.size > 1) {
            save("weather", weather)
            save("air", air.orEmpty())
        }
        Dated(list, System.currentTimeMillis())
    }

    suspend fun lastQuakes(): Dated<List<Quake>>? = withContext(Dispatchers.IO) {
        runCatching { File(folder, "quakes").let { Dated(Quakes.parse(it.readText()), it.lastModified()) } }.getOrNull()
    }

    /** Yesterday's weather is no use today, so an old copy counts as nothing. */
    suspend fun lastWeather(wilayas: List<Wilaya>): Dated<List<WilayaWeather>>? = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(folder, "weather")
            if (System.currentTimeMillis() - file.lastModified() > FireFeed.DAY / 2) return@runCatching null
            Dated(Weather.parse(file.readText(), File(folder, "air").readText(), wilayas), file.lastModified())
        }.getOrNull()
    }

    private fun get(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", FireFeed.USER_AGENT).build()
        client.newCall(request).execute().use {
            if (it.code == 204) return "" // FDSN services say "nothing found" this way
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            return it.body?.string().orEmpty()
        }
    }

    private fun save(name: String, text: String) = File(folder, name).writeText(text)

    companion object { const val QUAKE_DAYS = 7 }
}
