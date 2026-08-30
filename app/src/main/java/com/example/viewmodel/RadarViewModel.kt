package com.example.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.MockDataProvider
import com.example.geo.AlgeriaMapData
import com.example.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class ActiveSheet {
    NONE,
    EVENT_PREVIEW,
    EVENT_DETAILS,
    NOW_FEED,
    NOTIFICATIONS,
    PROFILE,
    REPORT_FLOW,
    FILTERS_SHEET,
    AROUND_ME,
    LEGEND
}

data class CameraPosition(
    val centerLat: Double = AlgeriaMapData.DEFAULT_CENTER_LAT,
    val centerLng: Double = AlgeriaMapData.DEFAULT_CENTER_LNG,
    val zoom: Float = AlgeriaMapData.DEFAULT_ZOOM,
    val animated: Boolean = true
)

data class ReportFlowState(
    val step: Int = 1, // 1: Category, 2: Location, 3: Description, 4: Evidence, 5: Submitted
    val selectedType: EventType = EventType.FIRE,
    val selectedWilayaCode: Int = 16, // Alger default
    val customCommune: String = "الدار البيضاء (Dar El Beïda)",
    val latitude: Double = 36.72,
    val longitude: Double = 3.21,
    val description: String = "",
    val attachedImageUri: String? = null,
    val isUploading: Boolean = false,
    val isSubmittedSuccess: Boolean = false
)

data class RadarUiState(
    val language: AppLanguage = AppLanguage.ARABIC,
    val allEvents: List<RadarEvent> = emptyList(),
    val filteredEvents: List<RadarEvent> = emptyList(),
    val notifications: List<CivicNotification> = emptyList(),
    val userProfile: UserProfile = MockDataProvider.userProfile,
    val selectedCategories: Set<EventType> = emptySet(), // Empty means all
    val selectedStatus: EventStatus? = null,
    val selectedSeverity: Severity? = null,
    val selectedTimeFilter: TimeFilter = TimeFilter.ALL_TIME,
    val selectedWilayaCode: Int? = null,
    val searchQuery: String = "",
    val activeSheet: ActiveSheet = ActiveSheet.NONE,
    val selectedEvent: RadarEvent? = null,
    val cameraPosition: CameraPosition = CameraPosition(),
    val reportFlowState: ReportFlowState = ReportFlowState(),
    val isLegendVisible: Boolean = false,
    val isLiveSatelliteSyncing: Boolean = false,
    val liveSatelliteHotspotsCount: Int = 0,
    val lastSatelliteSyncTime: String? = null,
    val aroundMeRadiusKm: Int = 15,
    val aroundMeEvents: List<RadarEvent> = emptyList(),
    val totalReportsCountToday: Int = 2481,
    val activeEventsCount: Int = 184,
    val verifiedCount: Int = 91,
    val isDemoModeBannerDismissed: Boolean = false
)

class RadarViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(RadarUiState())
    val uiState: StateFlow<RadarUiState> = _uiState.asStateFlow()

    init {
        val events = MockDataProvider.initialEvents
        val notifs = MockDataProvider.initialNotifications
        _uiState.update {
            it.copy(
                allEvents = events,
                filteredEvents = events,
                notifications = notifs,
                activeEventsCount = events.count { e -> e.status != EventStatus.RESOLVED }
            )
        }

        // Asynchronously fetch live NASA FIRMS, EONET satellite and open weather fire alerts
        syncLiveSatelliteHotspots()
    }

    /**
     * Synchronizes real-time satellite active fire hotspots from NASA FIRMS (VIIRS/MODIS), NASA EONET, and Open-Meteo.
     */
    fun syncLiveSatelliteHotspots() {
        if (_uiState.value.isLiveSatelliteSyncing) return

        _uiState.update { it.copy(isLiveSatelliteSyncing = true) }

        viewModelScope.launch {
            try {
                // Fetch real-time active fire detections from NASA FIRMS Retrofit API service
                val firmsEvents = com.example.data.api.NasaFirmsRepository.fetchRealtimeFirmsFires()
                val liveCombined = firmsEvents

                if (liveCombined.isNotEmpty()) {
                    val currentAll = _uiState.value.allEvents.filterNot { 
                        it.id.startsWith("firms_") || it.id.startsWith("nasa_") || it.id.startsWith("live_risk_") 
                    }
                    val merged = liveCombined + currentAll

                    _uiState.update { current ->
                        current.copy(
                            allEvents = merged,
                            isLiveSatelliteSyncing = false,
                            liveSatelliteHotspotsCount = liveCombined.size,
                            lastSatelliteSyncTime = "الآن عبر NASA FIRMS (VIIRS/MODIS)",
                            activeEventsCount = merged.count { e -> e.status != EventStatus.RESOLVED }
                        )
                    }
                    applyFilters()
                } else {
                    _uiState.update { it.copy(isLiveSatelliteSyncing = false) }
                }
            } catch (_: Exception) {
                _uiState.update { it.copy(isLiveSatelliteSyncing = false) }
            }
        }
    }

    fun setLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(language = lang) }
    }

    fun toggleCategoryFilter(type: EventType) {
        _uiState.update { current ->
            val updated = current.selectedCategories.toMutableSet()
            if (updated.contains(type)) {
                updated.remove(type)
            } else {
                updated.add(type)
            }
            current.copy(selectedCategories = updated)
        }
        applyFilters()
    }

    fun clearAllFilters() {
        _uiState.update {
            it.copy(
                selectedCategories = emptySet(),
                selectedStatus = null,
                selectedSeverity = null,
                selectedTimeFilter = TimeFilter.ALL_TIME,
                selectedWilayaCode = null,
                searchQuery = ""
            )
        }
        applyFilters()
    }

    fun setStatusFilter(status: EventStatus?) {
        _uiState.update { it.copy(selectedStatus = status) }
        applyFilters()
    }

    fun setSeverityFilter(severity: Severity?) {
        _uiState.update { it.copy(selectedSeverity = severity) }
        applyFilters()
    }

    fun setTimeFilter(time: TimeFilter) {
        _uiState.update { it.copy(selectedTimeFilter = time) }
        applyFilters()
    }

    fun setWilayaFilter(code: Int?) {
        _uiState.update { it.copy(selectedWilayaCode = code) }
        applyFilters()
    }

    fun setSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        applyFilters()

        // Check if query matches a Wilaya to auto fly
        if (query.trim().length >= 3) {
            val matchedWilaya = AlgeriaMapData.findWilayaByName(query)
            if (matchedWilaya != null) {
                flyToCoordinates(matchedWilaya.centerLat, matchedWilaya.centerLng, 8.5f)
            }
        }
    }

    private fun applyFilters() {
        val state = _uiState.value
        val filtered = state.allEvents.filter { event ->
            val matchesCategory = state.selectedCategories.isEmpty() || state.selectedCategories.contains(event.type)
            val matchesStatus = state.selectedStatus == null || event.status == state.selectedStatus
            val matchesSeverity = state.selectedSeverity == null || event.severity == state.selectedSeverity
            val matchesTime = state.selectedTimeFilter == TimeFilter.ALL_TIME || event.createdAtHoursAgo <= state.selectedTimeFilter.maxHours
            val matchesWilaya = state.selectedWilayaCode == null || event.wilayaCode == state.selectedWilayaCode
            val matchesSearch = if (state.searchQuery.isBlank()) {
                true
            } else {
                val q = state.searchQuery.trim().lowercase()
                event.titleAr.contains(q, ignoreCase = true) ||
                event.titleFr.contains(q, ignoreCase = true) ||
                event.titleEn.contains(q, ignoreCase = true) ||
                event.wilayaNameAr.contains(q, ignoreCase = true) ||
                event.wilayaNameFr.contains(q, ignoreCase = true) ||
                event.communeAr.contains(q, ignoreCase = true) ||
                event.communeFr.contains(q, ignoreCase = true) ||
                event.type.name.contains(q, ignoreCase = true)
            }

            matchesCategory && matchesStatus && matchesSeverity && matchesTime && matchesWilaya && matchesSearch
        }

        _uiState.update { it.copy(filteredEvents = filtered) }
    }

    fun selectEvent(event: RadarEvent?, openFullDetails: Boolean = false) {
        _uiState.update {
            it.copy(
                selectedEvent = event,
                activeSheet = if (event != null) {
                    if (openFullDetails) ActiveSheet.EVENT_DETAILS else ActiveSheet.EVENT_PREVIEW
                } else {
                    ActiveSheet.NONE
                }
            )
        }
        if (event != null) {
            flyToCoordinates(event.latitude, event.longitude, 10.5f)
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        _uiState.update { it.copy(activeSheet = sheet) }
        if (sheet == ActiveSheet.AROUND_ME) {
            computeAroundMe(36.75, 3.05) // Default Algiers Center
        }
    }

    fun closeSheet() {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.NONE,
                selectedEvent = if (it.activeSheet == ActiveSheet.EVENT_DETAILS || it.activeSheet == ActiveSheet.EVENT_PREVIEW) null else it.selectedEvent
            )
        }
    }

    fun flyToCoordinates(lat: Double, lng: Double, zoom: Float) {
        _uiState.update {
            it.copy(
                cameraPosition = CameraPosition(
                    centerLat = lat,
                    centerLng = lng,
                    zoom = zoom.coerceIn(AlgeriaMapData.MIN_ZOOM, AlgeriaMapData.MAX_ZOOM),
                    animated = true
                )
            )
        }
    }

    fun zoomIn() {
        val curr = _uiState.value.cameraPosition
        flyToCoordinates(curr.centerLat, curr.centerLng, curr.zoom + 1.2f)
    }

    fun zoomOut() {
        val curr = _uiState.value.cameraPosition
        flyToCoordinates(curr.centerLat, curr.centerLng, curr.zoom - 1.2f)
    }

    fun recenterAlgeria() {
        _uiState.update {
            it.copy(
                cameraPosition = CameraPosition(
                    centerLat = AlgeriaMapData.DEFAULT_CENTER_LAT,
                    centerLng = AlgeriaMapData.DEFAULT_CENTER_LNG,
                    zoom = AlgeriaMapData.DEFAULT_ZOOM,
                    animated = true
                ),
                selectedEvent = null,
                activeSheet = ActiveSheet.NONE
            )
        }
    }

    fun updateCameraPosition(lat: Double, lng: Double, zoom: Float) {
        _uiState.update {
            it.copy(
                cameraPosition = CameraPosition(
                    centerLat = lat.coerceIn(18.0, 38.0),
                    centerLng = lng.coerceIn(-9.0, 13.0),
                    zoom = zoom.coerceIn(AlgeriaMapData.MIN_ZOOM, AlgeriaMapData.MAX_ZOOM),
                    animated = false
                )
            )
        }
    }

    fun toggleLegend() {
        _uiState.update { it.copy(isLegendVisible = !it.isLegendVisible) }
    }

    fun dismissDemoBanner() {
        _uiState.update { it.copy(isDemoModeBannerDismissed = true) }
    }

    fun computeAroundMe(userLat: Double, userLng: Double) {
        val radiusDeg = _uiState.value.aroundMeRadiusKm * 0.009 // rough approximation
        val nearby = _uiState.value.allEvents.filter {
            val dLat = Math.abs(it.latitude - userLat)
            val dLng = Math.abs(it.longitude - userLng)
            dLat <= radiusDeg && dLng <= radiusDeg
        }.take(8)

        _uiState.update { it.copy(aroundMeEvents = nearby) }
    }

    // REPORT FLOW METHODS
    fun startReportFlow(prefillType: EventType? = null) {
        _uiState.update {
            it.copy(
                activeSheet = ActiveSheet.REPORT_FLOW,
                reportFlowState = ReportFlowState(
                    step = 1,
                    selectedType = prefillType ?: EventType.FIRE
                )
            )
        }
    }

    fun setReportStep(step: Int) {
        _uiState.update { it.copy(reportFlowState = it.reportFlowState.copy(step = step)) }
    }

    fun updateReportType(type: EventType) {
        _uiState.update { it.copy(reportFlowState = it.reportFlowState.copy(selectedType = type)) }
    }

    fun updateReportLocation(wilayaCode: Int, commune: String, lat: Double, lng: Double) {
        _uiState.update {
            it.copy(
                reportFlowState = it.reportFlowState.copy(
                    selectedWilayaCode = wilayaCode,
                    customCommune = commune,
                    latitude = lat,
                    longitude = lng
                )
            )
        }
    }

    fun updateReportDescription(desc: String) {
        _uiState.update { it.copy(reportFlowState = it.reportFlowState.copy(description = desc)) }
    }

    fun attachReportEvidence(imageUri: String?) {
        _uiState.update { it.copy(reportFlowState = it.reportFlowState.copy(attachedImageUri = imageUri)) }
    }

    fun submitReport() {
        val form = _uiState.value.reportFlowState
        _uiState.update { it.copy(reportFlowState = form.copy(isUploading = true)) }

        viewModelScope.launch {
            // Simulate brief network upload
            kotlinx.coroutines.delay(1200)

            val wilaya = AlgeriaMapData.findWilayaByCode(form.selectedWilayaCode)
            val newEvent = RadarEvent(
                id = "user_rep_${System.currentTimeMillis()}",
                type = form.selectedType,
                titleAr = "${form.selectedType.titleAr} - ${form.customCommune}",
                titleFr = "${form.selectedType.titleFr} - ${form.customCommune}",
                titleEn = "${form.selectedType.titleEn} - ${form.customCommune}",
                descriptionAr = if (form.description.isNotBlank()) form.description else "بلاغ مواطني جديد تم إرساله حديثًا عبر التطبيق وقيد التحقق الميداني.",
                descriptionFr = if (form.description.isNotBlank()) form.description else "Signalement citoyen soumis récemment, en cours de vérification.",
                descriptionEn = if (form.description.isNotBlank()) form.description else "Citizen report submitted via app, pending community validation.",
                latitude = form.latitude,
                longitude = form.longitude,
                wilayaCode = form.selectedWilayaCode,
                wilayaNameAr = wilaya?.nameAr ?: "الجزائر",
                wilayaNameFr = wilaya?.nameFr ?: "Alger",
                communeAr = form.customCommune,
                communeFr = form.customCommune,
                createdAtHoursAgo = 0.05,
                status = EventStatus.INVESTIGATING,
                confidence = 75,
                severity = Severity.MEDIUM,
                reportCount = 1,
                imageCount = if (form.attachedImageUri != null) 1 else 0,
                sourceCount = 1,
                reports = listOf(
                    CitizenReport(
                        id = "user_rep_item_${System.currentTimeMillis()}",
                        eventId = "user_rep_${System.currentTimeMillis()}",
                        username = "@dzobserver (أنت)",
                        isVerifiedContributor = true,
                        timestampTextAr = "الآن",
                        timestampTextFr = "À l'instant",
                        timestampTextEn = "Just now",
                        locationDescription = "${form.customCommune} (${wilaya?.nameAr})",
                        contentAr = if (form.description.isNotBlank()) form.description else "تم إرسال البلاغ بنجاح",
                        contentFr = if (form.description.isNotBlank()) form.description else "Signalement transmis avec succès",
                        contentEn = if (form.description.isNotBlank()) form.description else "Report submitted successfully",
                        statusAr = "قيد المراجعة المجتمعية 🟡",
                        statusFr = "En cours de vérification 🟡",
                        statusEn = "Pending verification 🟡"
                    )
                ),
                timeline = listOf(
                    EventTimelineItem(
                        id = "tl_init",
                        time = "الآن",
                        titleAr = "استلام البلاغ الأولي",
                        titleFr = "Réception du signalement",
                        titleEn = "Initial Report Received",
                        descriptionAr = "تم تسجيل البلاغ وإخطار المراقبين القريبين من الموقع.",
                        descriptionFr = "Signalement enregistré et notifié aux observateurs locaux.",
                        descriptionEn = "Report logged and broadcasted to local observers.",
                        icon = "📍",
                        isKeyMilestone = true
                    )
                )
            )

            val updatedEvents = listOf(newEvent) + _uiState.value.allEvents
            val updatedUser = _uiState.value.userProfile.copy(
                totalReports = _uiState.value.userProfile.totalReports + 1
            )

            _uiState.update {
                it.copy(
                    allEvents = updatedEvents,
                    filteredEvents = listOf(newEvent) + it.filteredEvents,
                    userProfile = updatedUser,
                    totalReportsCountToday = it.totalReportsCountToday + 1,
                    reportFlowState = form.copy(
                        isUploading = false,
                        isSubmittedSuccess = true,
                        step = 5
                    ),
                    selectedEvent = newEvent
                )
            }

            // Fly map to newly created report
            flyToCoordinates(form.latitude, form.longitude, 4.5f)
        }
    }
}
