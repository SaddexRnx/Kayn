package io.github.saddexrnx.radardz

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.saddexrnx.radardz.core.LatLng
import io.github.saddexrnx.radardz.core.PlacedQuake
import io.github.saddexrnx.radardz.core.PlacedSpot
import io.github.saddexrnx.radardz.core.Quake
import io.github.saddexrnx.radardz.core.Report
import io.github.saddexrnx.radardz.core.SpotKind
import io.github.saddexrnx.radardz.core.Wilaya
import io.github.saddexrnx.radardz.core.WilayaWeather
import io.github.saddexrnx.radardz.core.distanceKm
import io.github.saddexrnx.radardz.data.AlertWorker
import io.github.saddexrnx.radardz.data.Dated
import io.github.saddexrnx.radardz.data.FireData
import io.github.saddexrnx.radardz.data.FireFeed
import io.github.saddexrnx.radardz.data.Ground
import io.github.saddexrnx.radardz.data.KeyRefused
import io.github.saddexrnx.radardz.data.Layer
import io.github.saddexrnx.radardz.data.LiveFeed
import io.github.saddexrnx.radardz.data.Locator
import io.github.saddexrnx.radardz.data.MapLook
import io.github.saddexrnx.radardz.data.Notice
import io.github.saddexrnx.radardz.data.SatelliteStatus
import io.github.saddexrnx.radardz.data.Settings
import io.github.saddexrnx.radardz.ui.Language
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class Locating { IDLE, SEARCHING, FOUND, NOT_FOUND, DENIED }

data class RadarState(
    val language: Language,
    val look: MapLook,
    val layers: Set<Layer>,
    val home: Wilaya? = null,
    val alerts: Boolean = false,
    val notices: List<Notice> = emptyList(),
    val hasNasaKey: Boolean = false,
    val ownNasaKey: String = "",
    val ground: Ground? = null,
    val spots: List<PlacedSpot> = emptyList(),
    val checkedAt: Long? = null,
    val satellites: List<SatelliteStatus> = emptyList(),
    val loading: Boolean = false,
    /** The last try failed; what's on screen, if anything, is older. */
    val failed: Boolean = false,
    val keyRefused: Boolean = false,
    /** Waiting for the user, because an update would use a lot of mobile data. */
    val waitingForTap: Boolean = false,
    /** Null means not loaded yet, which is not the same as "none". */
    val quakes: List<PlacedQuake>? = null,
    val quakesAt: Long = 0,
    val weather: List<WilayaWeather>? = null,
    val weatherAt: Long = 0,
    val reports: List<Report> = emptyList(),
    val hours: Int = 24,
    val now: Long = System.currentTimeMillis(),
    val me: LatLng? = null,
    val locating: Locating = Locating.IDLE,
) {
    private val recent = spots.filter { now - it.spot.lastSeen <= hours * HOUR }
    val fires: List<PlacedSpot> = recent.filter { it.spot.kind == SpotKind.POSSIBLE_FIRE }
    val usual: List<PlacedSpot> = recent.filter { it.spot.kind == SpotKind.USUAL_HEAT }
    val warned: List<WilayaWeather> = weather.orEmpty().filter { it.warnings.isNotEmpty() }
        .sortedByDescending { w -> w.warnings.count { it.strong } * 10 + w.warnings.size }
    val newestData: Long? get() = satellites.mapNotNull { it.newest }.maxOrNull()

    /** No satellite has flown over in the chosen hours, so "no fires" would be a guess. */
    val nothingPassed: Boolean get() = checkedAt != null && !passed(hours)
    fun passed(hours: Int): Boolean = newestData.let { it != null && now - it <= hours * HOUR }
    val insideAlgeria: Boolean? get() = me?.let { p -> ground?.border?.contains(p) }

    /** Always the last 24 hours, whatever the map shows. */
    fun firesNear(km: Double): List<Pair<PlacedSpot, Double>> {
        val from = me ?: return emptyList()
        return spots
            .filter { it.spot.kind == SpotKind.POSSIBLE_FIRE && now - it.spot.lastSeen <= 24 * HOUR }
            .map { it to distanceKm(from, it.spot.at) }
            .filter { it.second <= km }
            .sortedBy { it.second }
    }

    fun quakesNear(km: Double): List<Pair<PlacedQuake, Double>> {
        val from = me ?: return emptyList()
        return quakes.orEmpty().map { it to distanceKm(from, it.quake.at) }.filter { it.second <= km }
    }

    fun weatherAt(p: LatLng): WilayaWeather? = weather?.minByOrNull { distanceKm(it.wilaya.at, p) }

    private companion object { const val HOUR = 3_600_000L }
}

class RadarViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)
    private val feed = FireFeed(app, settings)
    private val live = LiveFeed(app)
    private val locator = Locator(app)
    private var fireJob: Job? = null
    private var liveJob: Job? = null

    private val _state = MutableStateFlow(
        RadarState(
            language = settings.language, look = settings.look, layers = settings.layers, alerts = settings.alerts,
            notices = settings.notices, hasNasaKey = feed.isLight, ownNasaKey = settings.ownNasaKey, reports = settings.reports,
        ),
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val ground = withContext(Dispatchers.IO) { Ground.load(app) }
            _state.update { s -> s.copy(ground = ground, home = ground.places.wilayas.find { it.code == settings.home }) }
            feed.last()?.let { show(it, ground) }
            live.lastQuakes()?.let { show(it, ground) }
            live.lastWeather(ground.places.wilayas)?.let { w -> _state.update { it.copy(weather = w.value, weatherAt = w.at) } }
            autoUpdate()
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                _state.update { it.copy(now = System.currentTimeMillis()) }
            }
        }
    }

    /** When the app comes to the front: refresh what is old and won't cost much. */
    fun autoUpdate() {
        val ground = _state.value.ground ?: return
        val now = System.currentTimeMillis()
        _state.update { it.copy(now = now, notices = settings.notices) }
        val s = _state.value
        if (now - minOf(s.quakesAt, s.weatherAt) > STALE) updateLive(ground)
        if (now - (s.checkedAt ?: 0) < STALE) return
        if (!feed.isLight && feed.isMetered()) _state.update { it.copy(waitingForTap = true) } else updateFires(ground)
    }

    fun update() {
        val ground = _state.value.ground ?: return
        updateFires(ground)
        updateLive(ground)
    }

    private fun updateFires(ground: Ground) {
        if (fireJob?.isActive == true) return
        _state.update { it.copy(loading = true, waitingForTap = false) }
        fireJob = viewModelScope.launch {
            try {
                show(feed.load(ground.border::contains), ground)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(failed = true, keyRefused = e is KeyRefused) }
            }
            _state.update { it.copy(loading = false, now = System.currentTimeMillis()) }
        }
    }

    private fun updateLive(ground: Ground) {
        if (liveJob?.isActive == true) return
        liveJob = viewModelScope.launch {
            launch { runCatching { live.quakes() }.onSuccess { show(it, ground) } }
            launch {
                runCatching { live.weather(ground.places.wilayas) }
                    .onSuccess { w -> _state.update { it.copy(weather = w.value, weatherAt = w.at) } }
            }
        }
    }

    private suspend fun show(data: FireData, ground: Ground) {
        val spots = withContext(Dispatchers.Default) { ground.place(data.detections) }
        _state.update {
            it.copy(spots = spots, checkedAt = data.checkedAt, satellites = data.satellites, failed = false, keyRefused = false)
        }
    }

    private suspend fun show(data: Dated<List<Quake>>, ground: Ground) {
        val placed = withContext(Dispatchers.Default) { ground.placeQuakes(data.value) }
        _state.update { it.copy(quakes = placed, quakesAt = data.at) }
    }

    fun setHours(hours: Int) = _state.update { it.copy(hours = hours) }

    fun setLanguage(v: Language) { settings.language = v; _state.update { it.copy(language = v) } }

    fun setLook(v: MapLook) { settings.look = v; _state.update { it.copy(look = v) } }

    fun toggle(layer: Layer) {
        val next = _state.value.layers.let { if (layer in it) it - layer else it + layer }
        settings.layers = next
        _state.update { it.copy(layers = next) }
    }

    fun setHome(w: Wilaya) {
        settings.home = w.code
        _state.update { it.copy(home = w) }
        if (settings.alerts) AlertWorker.lookNow(getApplication())
    }

    fun setAlerts(on: Boolean) {
        settings.alerts = on
        _state.update { it.copy(alerts = on) }
        if (on) { AlertWorker.start(getApplication()); AlertWorker.lookNow(getApplication()) } else AlertWorker.stop(getApplication())
    }

    /** Alerts arrive from the background, so the list is read again when it's opened. */
    fun readNotices() = _state.update { it.copy(notices = settings.notices) }

    fun setNasaKey(key: String) {
        settings.ownNasaKey = key
        _state.update { it.copy(ownNasaKey = settings.ownNasaKey, hasNasaKey = feed.isLight) }
        update()
    }

    fun addReport(report: Report) = setReports(listOf(report) + _state.value.reports)
    fun deleteReport(report: Report) = setReports(_state.value.reports - report)
    private fun setReports(list: List<Report>) {
        settings.reports = list
        _state.update { it.copy(reports = list) }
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

    private companion object { const val STALE = 30 * 60_000L }
}
