package io.github.saddexrnx.kayn.data

import android.content.Context
import io.github.saddexrnx.kayn.BuildConfig
import io.github.saddexrnx.kayn.core.LatLng
import io.github.saddexrnx.kayn.core.Report
import io.github.saddexrnx.kayn.core.ReportKind
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/** Why the server said no. */
enum class Refusal { SLOW, CONTACT, PLACE, GONE, DOWN, HERE, FAR, WORDS, BLOCKED }

/** Reports and answers are only taken from close by. */
const val NEAR_KM = 20.0
class Refused(val why: Refusal) : IOException(why.name)

/** The reports everybody can see. This phone is only known to the server by a random number. */
class ReportFeed(context: Context, private val settings: Settings) {
    private val saved = File(context.filesDir, "reports.json")
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS).readTimeout(20, TimeUnit.SECONDS).build()

    suspend fun load(): List<Report> = withContext(Dispatchers.IO) {
        val text = client.newCall(Request.Builder().url(BuildConfig.SERVER + "/v1/reports").build()).execute().use {
            if (!it.isSuccessful) throw IOException("HTTP ${it.code}")
            it.body!!.string()
        }
        Report.read(text).also { saved.writeText(text) }
    }

    suspend fun last(): List<Report> = withContext(Dispatchers.IO) {
        runCatching { Report.read(saved.readText()) }.getOrDefault(emptyList())
    }

    /** Returns the id, and whether the same thing had already been reported close by. */
    suspend fun add(kind: ReportKind, text: String, at: LatLng, from: LatLng): Pair<String, Boolean> =
        post("reports", JSONObject().put("kind", kind.name).put("text", text).put("lat", at.lat).put("lng", at.lng).put("fromLat", from.lat).put("fromLng", from.lng))
            .let { it.getString("id") to it.optBoolean("merged") }

    /** [from] is where the phone is. The server checks the distance and keeps nothing of it. */
    suspend fun vote(id: String, vote: String, from: LatLng?) {
        post("votes", JSONObject().put("id", id).put("vote", vote).apply { if (from != null) put("fromLat", from.lat).put("fromLng", from.lng) })
    }

    suspend fun remove(id: String) { post("remove", JSONObject().put("id", id)) }

    private suspend fun post(path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val json = body.put("device", settings.device).toString().toRequestBody("application/json".toMediaType())
        val answer = try {
            client.newCall(Request.Builder().url(BuildConfig.SERVER + "/v1/" + path).post(json).build()).execute()
                .use { JSONObject(it.body!!.string()) }
        } catch (_: Exception) {
            throw Refused(Refusal.DOWN)
        }
        when (answer.optString("error")) {
            "" -> answer
            "slow" -> throw Refused(Refusal.SLOW)
            "contact" -> throw Refused(Refusal.CONTACT)
            "place" -> throw Refused(Refusal.PLACE)
            "gone" -> throw Refused(Refusal.GONE)
            "here" -> throw Refused(Refusal.HERE)
            "far" -> throw Refused(Refusal.FAR)
            "words" -> throw Refused(Refusal.WORDS)
            "blocked" -> throw Refused(Refusal.BLOCKED)
            else -> throw Refused(Refusal.DOWN)
        }
    }
}
