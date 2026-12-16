package io.github.saddexrnx.radardz.data

import android.content.Context
import io.github.saddexrnx.radardz.BuildConfig
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.ReportKind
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
enum class Refusal { SLOW, CONTACT, PLACE, GONE, DOWN }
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
    suspend fun add(kind: ReportKind, text: String, at: LatLng): Pair<String, Boolean> =
        post("reports", JSONObject().put("kind", kind.name).put("text", text).put("lat", at.lat).put("lng", at.lng))
            .let { it.getString("id") to it.optBoolean("merged") }

    suspend fun vote(id: String, vote: String) { post("votes", JSONObject().put("id", id).put("vote", vote)) }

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
            else -> throw Refused(Refusal.DOWN)
        }
    }
}
