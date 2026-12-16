package io.github.saddexrnx.radardz.data

import android.content.Context
import io.github.saddexrnx.radardz.BuildConfig
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.ui.Language
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject

enum class MapLook { DARK, LIGHT, SPACE }
enum class Layer { FIRES, QUAKES, WEATHER, HEAT, REPORTS }

/** One line of the alert history. */
data class Notice(val icon: String, val title: String, val text: String, val time: Long)

/** What the user chose. Everything stays on the phone. */
class Settings(context: Context) {
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    var language: Language
        get() = choice("language", Language.entries) ?: when (Locale.getDefault().language) {
            "ar" -> Language.ARABIC
            "fr" -> Language.FRENCH
            else -> Language.ENGLISH
        }
        set(v) = put("language", v.name)

    var look: MapLook
        get() = choice("look", MapLook.entries) ?: MapLook.DARK
        set(v) = put("look", v.name)

    var layers: Set<Layer>
        get() = prefs.getString("layers", null)?.split(',')
            ?.mapNotNull { name -> Layer.entries.find { it.name == name } }?.toSet() ?: Layer.entries.toSet()
        set(v) = put("layers", v.joinToString(",") { it.name })

    /** Code of the wilaya the user lives in, 0 when not chosen. */
    var home: Int
        get() = prefs.getInt("home", 0)
        set(v) = prefs.edit().putInt("home", v).apply()

    var alerts: Boolean
        get() = prefs.getBoolean("alerts", false)
        set(v) = prefs.edit().putBoolean("alerts", v).apply()

    var ownNasaKey: String
        get() = prefs.getString("nasaKey", "").orEmpty()
        set(v) = put("nasaKey", v.trim())
    val nasaKey: String get() = ownNasaKey.ifEmpty { BuildConfig.FIRMS_MAP_KEY }

    var reports: List<Report>
        get() = Report.read(prefs.getString("reports", "[]").orEmpty())
        set(v) = put("reports", Report.write(v))

    var alerted: List<String>
        get() = prefs.getString("alerted", "").orEmpty().lines().filter { it.isNotEmpty() }
        set(v) = put("alerted", v.takeLast(300).joinToString("\n"))

    var notices: List<Notice>
        get() = runCatching {
            val a = JSONArray(prefs.getString("notices", "[]"))
            (0 until a.length()).map { a.getJSONObject(it) }
                .map { Notice(it.getString("i"), it.getString("a"), it.getString("b"), it.getLong("t")) }
        }.getOrDefault(emptyList())
        set(v) = put("notices", JSONArray().apply {
            v.take(50).forEach { put(JSONObject().put("i", it.icon).put("a", it.title).put("b", it.text).put("t", it.time)) }
        }.toString())

    private fun put(name: String, value: String) = prefs.edit().putString(name, value).apply()
    private fun <E : Enum<E>> choice(name: String, all: List<E>): E? =
        prefs.getString(name, null)?.let { v -> all.find { it.name == v } }

    companion object { val KEY = Regex("[0-9a-fA-F]{32}") }
}
