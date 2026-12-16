package io.github.saddexrnx.radardz

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.saddexrnx.radardz.core.Fires
import io.github.saddexrnx.radardz.core.HeatSite
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.Nearest
import io.github.saddexrnx.radardz.core.Outline
import io.github.saddexrnx.radardz.core.Places
import io.github.saddexrnx.radardz.core.Spot
import io.github.saddexrnx.radardz.core.SpotKind
import io.github.saddexrnx.radardz.core.distanceKm
import io.github.saddexrnx.radardz.data.FireData
import io.github.saddexrnx.radardz.data.FireFeed
import io.github.saddexrnx.radardz.data.Locator
import io.github.saddexrnx.radardz.data.SatelliteStatus
import io.github.saddexrnx.radardz.ui.Language
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A point with the place name people know. */
data class PlacedSpot(val spot: Spot, val near: Nearest?)

/** What is on the phone's side of the story: the files inside the app. */
class Ground(val border: Outline, val places: Places, val sites: List<HeatSite>)

enum class Locating { IDLE, SEARCHING, FOUND, NOT_FOUND, DENIED }

data class RadarState(
    val language: Language,
    val ground: Ground? = null,
    val spots: List<PlacedSpot> = emptyList(),
    val checkedAt: Long? = null,
    val satellites: List<SatelliteStatus> = emptyList(),
    val loading: Boolean = false,
    /** The last try failed; what's on screen, if anything, is older. */
    val failed: Boolean = false,
    /** Waiting for the user, because an update would use a lot of mobile data. */
    val waitingForTap: Boolean = false,
    val hours: Int = 24,
    val now: Long = System.currentTimeMillis(),
    val me: LatLng? = null,
    val locating: Locating = Locating.IDLE,
) {
    private val recent get() = spots.filter { now - it.spot.lastSeen <= hours * 3_600_000L }
    val fires: List<PlacedSpot> get() = recent.filter { it.spot.kind == SpotKind.POSSIBLE_FIRE }
    val usual: List<PlacedSpot> get() = recent.filter { it.spot.kind == SpotKind.USUAL_HEAT }
    val newestData: Long? get() = satellites.mapNotNull { it.newest }.maxOrNull()

    /** No satellite has flown over in the chosen hours, so "no fires" would be a guess. */
    val nothingPassed: Boolean get() = checkedAt != null && !passed(hours)
    fun passed(hours: Int): Boolean = newestData.let { it != null && now - it <= hours * 3_600_000L }
    val insideAlgeria: Boolean? get() = me?.let { p -> ground?.border?.contains(p) }

    /** Always the last 24 hours, whatever the map shows. */
    fun firesNear(km: Double): List<Pair<PlacedSpot, Double>> {
        val from = me ?: return emptyList()
        return spots
            .filter { it.spot.kind == SpotKind.POSSIBLE_FIRE && now - it.spot.lastSeen <= 24 * 3_600_000L }
            .map { it to distanceKm(from, it.spot.at) }
            .filter { it.second <= km }
            .sortedBy { it.second }
    }
}

class RadarViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val feed = FireFeed(app)
    private val locator = Locator(app)
    private var job: Job? = null

    private val _state = MutableStateFlow(RadarState(language = savedLanguage()))
    val state = _state.asStateFlow()
    val updateIsLight get() = feed.isLight

    init {
        viewModelScope.launch {
            val ground = withContext(Dispatchers.IO) {
                fun text(name: String) = app.assets.open(name).bufferedReader().use { it.readText() }
                Ground(
                    Outline.parse(text("border.tsv")),
                    Places.parse(text("wilayas.tsv"), text("communes.tsv")),
                    Fires.parseSites(text("heat_sites.tsv")),
                )
            }
            _state.update { it.copy(ground = ground) }
            feed.last()?.let { show(it, ground) }
            autoUpdate()
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                _state.update { it.copy(now = System.currentTimeMillis()) }
            }
        }
    }

    /** When the app comes to the front: refresh if the data is old and it won't cost much. */
    fun autoUpdate() {
        val s = _state.value
        if (s.ground == null) return
        _state.update { it.copy(now = System.currentTimeMillis()) }
        val age = System.currentTimeMillis() - (s.checkedAt ?: 0)
        if (age < 30 * 60_000) return
        if (!feed.isLight && feed.isMetered()) _state.update { it.copy(waitingForTap = true) } else update()
    }

    fun update() {
        val ground = _state.value.ground ?: return
        if (job?.isActive == true) return
        _state.update { it.copy(loading = true, waitingForTap = false) }
        job = viewModelScope.launch {
            runCatching { feed.load(ground.border::contains) }
                .onSuccess { show(it, ground) }
                .onFailure { _state.update { s -> s.copy(failed = true) } }
            _state.update { it.copy(loading = false, now = System.currentTimeMillis()) }
        }
    }

    private suspend fun show(data: FireData, ground: Ground) {
        val spots = withContext(Dispatchers.Default) {
            Fires.group(data.detections, ground.sites).map { PlacedSpot(it, ground.places.nearest(it.at)) }
        }
        _state.update {
            it.copy(spots = spots, checkedAt = data.checkedAt, satellites = data.satellites, failed = false)
        }
    }

    fun setHours(hours: Int) = _state.update { it.copy(hours = hours) }

    fun setLanguage(language: Language) {
        prefs.edit().putString("language", language.name).apply()
        _state.update { it.copy(language = language) }
    }

    fun locationDenied() = _state.update { it.copy(locating = Locating.DENIED) }

    fun locate() {
        if (_state.value.locating == Locating.SEARCHING) return
        _state.update { it.copy(locating = Locating.SEARCHING) }
        viewModelScope.launch {
            val found = locator.current()
            _state.update {
                if (found == null) it.copy(locating = Locating.NOT_FOUND) else it.copy(me = found, locating = Locating.FOUND)
            }
        }
    }

    private fun savedLanguage(): Language {
        prefs.getString("language", null)?.let { name -> Language.entries.find { it.name == name }?.let { return it } }
        return when (Locale.getDefault().language) {
            "ar" -> Language.ARABIC
            "fr" -> Language.FRENCH
            else -> Language.ENGLISH
        }
    }
}
