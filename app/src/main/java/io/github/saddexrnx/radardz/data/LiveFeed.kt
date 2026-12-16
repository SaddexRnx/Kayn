package io.github.saddexrnx.radardz.data

import android.content.Context
import io.github.saddexrnx.radardz.BuildConfig
import io.github.saddexrnx.radardz.core.Snapshot
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * The Radar DZ server (the server folder of this repository). It asks NASA, the earthquake and the weather
 * services every 15 minutes and keeps one small answer, so a phone needs a single request and no key.
 */
class LiveFeed(context: Context, private val ground: Ground) {
    private val saved = File(context.filesDir, "live.json")
    private val prefs = context.getSharedPreferences("feed", Context.MODE_PRIVATE)
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(30, TimeUnit.SECONDS).build()

    /** When the server last answered this phone. */
    val checkedAt: Long get() = prefs.getLong("at", 0)

    suspend fun load(): Snapshot = withContext(Dispatchers.IO) {
        val request = Request.Builder().url(BuildConfig.SERVER + "/v1/live").header("User-Agent", AGENT)
        val tag = prefs.getString("tag", null)
        // "Only if it changed": an unchanged answer costs almost no data.
        if (tag != null && saved.exists()) request.header("If-None-Match", tag)
        val (text, newTag) = client.newCall(request.build()).execute().use { r ->
            when {
                r.code == 304 -> saved.readText() to tag
                r.isSuccessful -> r.body!!.string() to r.header("ETag")
                else -> throw IOException("HTTP ${r.code}")
            }
        }
        val snapshot = parse(text)
        if (newTag != tag || !saved.exists()) {
            val draft = File(saved.path + ".tmp")
            draft.writeText(text)
            if (!draft.renameTo(saved)) throw IOException("Couldn't save the data")
        }
        prefs.edit().putLong("at", System.currentTimeMillis()).putString("tag", newTag).apply()
        snapshot
    }

    /** The last answer, so the app opens with something useful when there is no network. */
    suspend fun last(): Snapshot? = withContext(Dispatchers.IO) {
        runCatching { parse(saved.readText()) }.getOrNull()
    }

    private fun parse(text: String) =
        Snapshot.parse(text, ground.places.wilayas.sortedBy { it.code }, System.currentTimeMillis(), ground.border::contains)

    private companion object {
        const val AGENT = "RadarDZ/${BuildConfig.VERSION_NAME} (Android; github.com/SaddexRnx)"
    }
}
