package io.github.saddexrnx.radardz.data

import android.content.Context
import android.net.ConnectivityManager
import io.github.saddexrnx.radardz.BuildConfig
import io.github.saddexrnx.radardz.core.Detection
import io.github.saddexrnx.radardz.core.Fires
import io.github.saddexrnx.radardz.core.LatLng
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.Cache
import okhttp3.OkHttpClient
import okhttp3.Request

/** What one satellite file gave us. [newest] is null when the satellite sent nothing. */
data class SatelliteStatus(val name: String, val newest: Long?, val failed: Boolean)

data class FireData(
    val detections: List<Detection>,
    /** When this phone last got an answer from NASA. */
    val checkedAt: Long,
    val satellites: List<SatelliteStatus>,
)

/** NASA answered, but not to this key. */
class KeyRefused : IOException("NASA refused the key")

/**
 * NASA FIRMS, the source of the satellite detections. With a free MAP_KEY it asks only for Algeria
 * (a few kilobytes). Without one it reads the public files, which cover half of Africa (about 10 MB).
 */
class FireFeed(private val context: Context, private val settings: Settings) {
    private class Source(val name: String, val api: String, val file: String)

    private val sources = listOf(
        Source("NOAA-21", "VIIRS_NOAA21_NRT", "noaa-21-viirs-c2/csv/J2_VIIRS_C2"),
        Source("NOAA-20", "VIIRS_NOAA20_NRT", "noaa-20-viirs-c2/csv/J1_VIIRS_C2"),
        Source("Suomi NPP", "VIIRS_SNPP_NRT", "suomi-npp-viirs-c2/csv/SUOMI_VIIRS_C2"),
    )
    private val key get() = settings.nasaKey
    private val saved = File(context.filesDir, "fires.csv")
    private val prefs = context.getSharedPreferences("feed", Context.MODE_PRIVATE)

    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .cache(Cache(File(context.cacheDir, "firms"), 40L * 1024 * 1024))
        .build()

    val isLight: Boolean get() = key.isNotEmpty()

    /** True on mobile data or any connection the system counts as limited. */
    fun isMetered(): Boolean =
        (context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager).isActiveNetworkMetered

    suspend fun load(keep: (LatLng) -> Boolean): FireData = withContext(Dispatchers.IO) {
        val results = coroutineScope {
            sources.map { source -> async { runCatching { read(source, keep) } } }.awaitAll()
        }
        results.firstNotNullOfOrNull { it.exceptionOrNull() as? KeyRefused }?.let { throw it }
        if (results.all { it.isFailure }) {
            throw IOException("No satellite file could be read", results.first().exceptionOrNull())
        }
        val since = System.currentTimeMillis() - DAY
        val data = FireData(
            detections = results.flatMap { it.getOrNull().orEmpty() }.filter { it.time >= since },
            checkedAt = System.currentTimeMillis(),
            satellites = sources.zip(results) { s, r ->
                SatelliteStatus(s.name, r.getOrNull()?.maxOfOrNull { it.time }, r.isFailure)
            },
        )
        save(data)
        data
    }

    private fun read(source: Source, keep: (LatLng) -> Boolean): List<Detection> {
        val url = if (isLight) {
            "$HOST/api/area/csv/$key/${source.api}/-8.7,18.9,12.0,37.2/2"
        } else {
            "$HOST/data/active_fire/${source.file}_Northern_and_Central_Africa_24h.csv"
        }
        val request = Request.Builder().url(url).header("User-Agent", USER_AGENT).build()
        client.newCall(request).execute().use { response ->
            if (isLight && response.code in listOf(400, 401, 403)) throw KeyRefused()
            if (!response.isSuccessful) throw IOException("${source.name}: HTTP ${response.code}")
            val body = response.body ?: throw IOException("${source.name}: empty answer")
            return try {
                Fires.parse(body.charStream().buffered(), keep)
            } catch (e: IllegalArgumentException) {
                // A wrong key gets a line of text in place of the table.
                throw if (isLight) KeyRefused() else IOException("${source.name}: not a FIRMS file", e)
            }
        }
    }

    private fun save(data: FireData) {
        val draft = File(context.filesDir, "fires.tmp")
        draft.writeText(Fires.write(data.detections))
        draft.renameTo(saved)
        prefs.edit()
            .putLong("checkedAt", data.checkedAt)
            .putString(
                "satellites",
                data.satellites.joinToString("\n") { "${it.name}\t${it.newest ?: ""}\t${it.failed}" },
            )
            .apply()
    }

    /** The last answer, so the app opens with something useful when there is no network. */
    suspend fun last(): FireData? = withContext(Dispatchers.IO) {
        val checkedAt = prefs.getLong("checkedAt", 0)
        if (checkedAt == 0L || !saved.exists()) return@withContext null
        runCatching {
            FireData(
                detections = saved.bufferedReader().use { r -> Fires.parse(r) { true } },
                checkedAt = checkedAt,
                satellites = prefs.getString("satellites", "").orEmpty().lines().filter { it.isNotBlank() }.map {
                    val (name, newest, failed) = it.split('\t')
                    SatelliteStatus(name, newest.toLongOrNull(), failed.toBoolean())
                },
            )
        }.getOrNull()
    }

    companion object {
        private const val HOST = "https://firms.modaps.eosdis.nasa.gov"
        const val DAY = 24L * 60 * 60 * 1000
        const val USER_AGENT = "RadarDZ/${BuildConfig.VERSION_NAME} (Android; github.com/SaddexRnx)"
    }
}
