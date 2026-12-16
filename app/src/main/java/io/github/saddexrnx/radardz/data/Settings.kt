package io.github.saddexrnx.radardz.data

import android.content.Context
import io.github.saddexrnx.radardz.ui.Language
import java.util.Locale
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/** DARK is the simple map, which follows the light or dark look of the app. */
enum class MapLook { DARK, LIGHT, SPACE }
enum class Shade { AUTO, DARK, LIGHT }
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

    var shade: Shade
        get() = choice("shade", Shade.entries) ?: Shade.AUTO
        set(v) = put("shade", v.name)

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

    /** A random number, made here. It only lets the server count one phone once. */
    val device: String
        get() = prefs.getString("device", null) ?: UUID.randomUUID().toString().also { put("device", it) }

    /** Reports this phone wrote. */
    var mine: Set<String>
        get() = prefs.getString("mine", "").orEmpty().split(',').filter { it.isNotEmpty() }.toSet()
        set(v) = put("mine", v.toList().takeLast(200).joinToString(","))

    /** What this phone answered to which report: "yes", "over" or "wrong". */
    var answered: Map<String, String>
        get() = prefs.getString("answers", "").orEmpty().split(',').filter { ':' in it }.associate { it.substringBefore(':') to it.substringAfter(':') }
        set(v) = put("answers", v.toList().takeLast(300).joinToString(",") { "${it.first}:${it.second}" })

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
}
