package io.github.saddexrnx.kayn

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.saddexrnx.kayn.core.Alerts
import io.github.saddexrnx.kayn.core.LatLng
import io.github.saddexrnx.kayn.core.PlacedQuake
import io.github.saddexrnx.kayn.core.PlacedSpot
import io.github.saddexrnx.kayn.core.Report
import io.github.saddexrnx.kayn.core.ReportKind
import io.github.saddexrnx.kayn.core.SatelliteStatus
import io.github.saddexrnx.kayn.core.Snapshot
import io.github.saddexrnx.kayn.core.SpotKind
import io.github.saddexrnx.kayn.core.UsefulKind
import io.github.saddexrnx.kayn.core.UsefulPlaces
import io.github.saddexrnx.kayn.core.Wilaya
import io.github.saddexrnx.kayn.core.WilayaWeather
import io.github.saddexrnx.kayn.core.distanceKm
import io.github.saddexrnx.kayn.data.AlertWorker
import io.github.saddexrnx.kayn.data.Contact
import io.github.saddexrnx.kayn.data.Ground
import io.github.saddexrnx.kayn.data.Layer
import io.github.saddexrnx.kayn.data.LiveFeed
import io.github.saddexrnx.kayn.data.Locator
import io.github.saddexrnx.kayn.data.MapLook
import io.github.saddexrnx.kayn.data.MedicalCard
import io.github.saddexrnx.kayn.data.NEAR_KM
import io.github.saddexrnx.kayn.data.Notice
import io.github.saddexrnx.kayn.data.Refusal
import io.github.saddexrnx.kayn.data.Refused
import io.github.saddexrnx.kayn.data.ReportFeed
import io.github.saddexrnx.kayn.data.Settings
import io.github.saddexrnx.kayn.data.Shade
import io.github.saddexrnx.kayn.ui.Language
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Reports are copied on the server every two minutes, so asking more often brings nothing new. */
const val REPORTS_EVERY = 120_000L

enum class Locating { IDLE, SEARCHING, FOUND, NOT_FOUND, DENIED }

data class KaynState(
    val language: Language,
    val look: MapLook,
    val shade: Shade,
    val layers: Set<Layer>,
    val home: Wilaya? = null,
    val alerts: Boolean = false,
    val notices: List<Notice> = emptyList(),
    val family: List<Contact> = emptyList(),
    val bigText: Boolean = false,
    val welcomed: Boolean = true,
    val card: MedicalCard = MedicalCard(),
    val ground: Ground? = null,
    val spots: List<PlacedSpot> = emptyList(),
    /** When NASA last answered the server. Null means not known yet, which is not the same as "no fires". */
    val firesAt: Long? = null,
    val satellites: List<SatelliteStatus> = emptyList(),
    val quakes: List<PlacedQuake>? = null,
    val weather: List<WilayaWeather>? = null,
    val loading: Boolean = false,
    /** The last try failed; what's on screen, if anything, is older. */
    val failed: Boolean = false,
    val reports: List<Report> = emptyList(),
    val mine: Set<String> = emptySet(),
    val answered: Map<String, String> = emptyMap(),
    /** When the server last answered, and when the app asks again. */
    val liveAt: Long? = null,
    val nextAt: Long = 0,
    val offline: Boolean = false,
    val sending: Boolean = false,
    /** Why the last report or answer didn't go through. */
    val refusal: Refusal? = null,
    val useful: UsefulPlaces? = null,
    /** The kind of place shown on the map right now. */
    val near: UsefulKind? = null,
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
    val nothingPassed: Boolean get() = firesAt != null && !passed(hours)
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

    /** Only when the forecast town is close enough for its wind to say something about [p]. */
    fun weatherNear(p: LatLng): WilayaWeather? = weatherAt(p)?.takeIf { distanceKm(it.wilaya.at, p) <= 80 }

    /** Fires, earthquakes and reports that matter to someone who lives in [home]. */
    fun firesIn(home: Wilaya) = spots.filter {
        it.spot.kind == SpotKind.POSSIBLE_FIRE && now - it.spot.lastSeen <= 24 * HOUR &&
            (it.near?.commune?.wilaya?.code == home.code || distanceKm(it.spot.at, home.at) <= Alerts.FIRE_KM)
    }
    fun quakesIn(home: Wilaya) = quakes.orEmpty().filter { distanceKm(it.quake.at, home.at) <= Alerts.QUAKE_KM }
    fun reportsIn(home: Wilaya) = reports.filter { ground?.places?.nearest(it.at)?.commune?.wilaya?.code == home.code }

    private companion object { const val HOUR = 3_600_000L }
}

class KaynViewModel(app: Application) : AndroidViewModel(app) {
    private val settings = Settings(app)
    private val locator = Locator(app)
    private val people = ReportFeed(app, settings)
    private val done = mutableMapOf<String, Report.Done>()
    private var feed: LiveFeed? = null
    private var job: Job? = null

    private val _state = MutableStateFlow(
        KaynState(
            language = settings.language, look = settings.look, shade = settings.shade, layers = settings.layers,
            alerts = settings.alerts, notices = settings.notices, family = settings.family, bigText = settings.bigText, welcomed = settings.welcomed, card = settings.card, mine = settings.mine, answered = settings.answered, loading = true,
        ),
    )
    val state = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val ground = withContext(Dispatchers.IO) { Ground.load(app) }
            _state.update { s -> s.copy(ground = ground, home = ground.places.wilayas.find { it.code == settings.home }) }
            val live = LiveFeed(app, ground)
            live.last()?.let { show(it, ground) }
            people.last().let { list -> _state.update { it.copy(reports = list) } }
            feed = live
            update()
        }
        viewModelScope.launch {
            while (true) {
                delay(60_000)
                _state.update { it.copy(now = System.currentTimeMillis()) }
            }
        }
    }

    /** When the app comes to the front: refresh what is old. */
    fun autoUpdate() {
        val now = System.currentTimeMillis()
        _state.update { it.copy(now = now, notices = settings.notices) }
        val feed = feed ?: return
        if (_state.value.failed || now - feed.checkedAt > STALE) update()
    }

    fun update() {
        val feed = feed ?: return
        val ground = _state.value.ground ?: return
        if (job?.isActive == true) return
        _state.update { it.copy(loading = true) }
        job = viewModelScope.launch {
            try {
                show(feed.load(), ground)
                _state.update { it.copy(failed = false) }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(failed = true) }
            }
            _state.update { it.copy(loading = false, now = System.currentTimeMillis()) }
        }
    }

    /** Called every two minutes while the app is on screen. */
    fun updateReports() {
        viewModelScope.launch {
            val list = try {
                people.load()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _state.update { it.copy(offline = true, liveAt = it.liveAt ?: feed?.checkedAt?.takeIf { at -> at > 0 }) }
                return@launch
            }
            val now = System.currentTimeMillis()
            _state.update { it.copy(reports = Report.merge(list, done, now), liveAt = now, nextAt = now + REPORTS_EVERY, offline = false) }
        }
    }

    /** Publishes a report, then calls [then] with it, or leaves the reason in the state. */
    /** Where the phone is, when it is known and in Algeria. */
    private val here: LatLng? get() = _state.value.me?.takeIf { _state.value.insideAlgeria == true }

    fun send(kind: ReportKind, text: String, at: LatLng, then: (Report) -> Unit) = online {
        val from = here ?: throw Refused(Refusal.HERE)
        if (distanceKm(from, at) > NEAR_KM) throw Refused(Refusal.FAR)
        val (id, merged) = people.add(kind, text, at, from)
        val now = System.currentTimeMillis()
        val known = _state.value.reports.find { it.id == id }
        // The same thing was already reported close by: this counts as "me too" there, once.
        val counts = merged && id !in settings.mine && settings.answered[id] != "yes"
        if (counts) settings.answered += id to "yes"
        if (!merged) settings.mine += id
        val report = known?.copy(yes = known.yes + if (counts) 1 else 0, last = now) ?: Report(id, kind, text, at, now)
        keep(id, report)
        then(report)
    }

    /** "yes" (me too), "over" or "wrong". */
    fun answer(report: Report, vote: String, then: () -> Unit) = online {
        // The author may close the own report from anywhere. Everybody else answers from close by.
        val mine = report.id in settings.mine
        val from = here
        if (!mine && from == null) throw Refused(Refusal.HERE)
        if (!mine && from != null && distanceKm(from, report.at) > if (vote == "wrong") 50.0 else NEAR_KM) throw Refused(Refusal.FAR)
        people.vote(report.id, vote, from)
        val before = settings.answered[report.id]
        settings.answered += report.id to vote
        val yes = report.yes + (if (vote == "yes") 1 else 0) - (if (before == "yes") 1 else 0)
        // The author alone can close a report that nobody else confirmed.
        val closed = vote == "over" && report.id in settings.mine && report.yes == 0
        keep(report.id, if (closed) null else report.copy(yes = yes.coerceAtLeast(0), last = if (vote == "yes") System.currentTimeMillis() else report.last))
        then()
    }

    fun remove(report: Report, then: () -> Unit) = online {
        people.remove(report.id)
        keep(report.id, null)
        then()
    }

    private fun keep(id: String, report: Report?) {
        done[id] = Report.Done(report, System.currentTimeMillis())
        _state.update { s ->
            s.copy(
                reports = if (report == null) s.reports.filter { it.id != id }
                else if (s.reports.any { it.id == id }) s.reports.map { if (it.id == id) report else it } else listOf(report) + s.reports,
                mine = settings.mine, answered = settings.answered,
            )
        }
    }

    fun forgetRefusal() = _state.update { it.copy(refusal = null) }

    private fun online(work: suspend () -> Unit) {
        if (_state.value.sending) return
        _state.update { it.copy(sending = true, refusal = null) }
        viewModelScope.launch {
            try {
                work()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(refusal = (e as? Refused)?.why ?: Refusal.DOWN) }
            }
            _state.update { it.copy(sending = false) }
        }
    }

    private suspend fun show(data: Snapshot, ground: Ground) {
        val (spots, quakes) = withContext(Dispatchers.Default) {
            ground.place(data.detections) to data.quakes?.let(ground::placeQuakes)
        }
        _state.update {
            it.copy(
                spots = spots, firesAt = data.firesAt, satellites = data.satellites,
                quakes = quakes ?: it.quakes, weather = data.weather ?: it.weather,
            )
        }
    }

    /** Shows one kind of useful place on the map, or none. The list is only read when it's first needed. */
    fun showNear(kind: UsefulKind?) {
        _state.update { it.copy(near = kind) }
        if (kind == null || _state.value.useful != null) return
        viewModelScope.launch {
            val places = withContext(Dispatchers.IO) {
                UsefulPlaces.parse(getApplication<Application>().assets.open("useful.tsv").bufferedReader().use { it.readText() })
            }
            _state.update { it.copy(useful = places) }
        }
    }

    fun setHours(hours: Int) = _state.update { it.copy(hours = hours) }

    fun setLanguage(v: Language) { settings.language = v; _state.update { it.copy(language = v) } }

    fun setLook(v: MapLook) { settings.look = v; _state.update { it.copy(look = v) } }

    fun setShade(v: Shade) { settings.shade = v; _state.update { it.copy(shade = v) } }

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

    fun setBigText(v: Boolean) { settings.bigText = v; _state.update { it.copy(bigText = v) } }

    fun welcome() { settings.welcomed = true; _state.update { it.copy(welcomed = true) } }

    /** "Delete my data": what this phone keeps about the user, alerts included. */
    fun forgetMe() {
        AlertWorker.stop(getApplication())
        settings.forget()
        _state.update { it.copy(family = emptyList(), card = MedicalCard(), mine = emptySet(), answered = emptyMap(), notices = emptyList(), home = null, alerts = false) }
    }

    fun setFamily(v: List<Contact>) { settings.family = v; _state.update { it.copy(family = settings.family) } }

    fun setCard(v: MedicalCard) { settings.card = v; _state.update { it.copy(card = v) } }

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

    private companion object { const val STALE = 14 * 60_000L }
}
