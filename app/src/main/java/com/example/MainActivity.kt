package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.geo.AlgeriaMapData
import com.example.map.AlgeriaInteractiveMap
import com.example.model.AppLanguage
import com.example.model.RadarEvent
import com.example.ui.components.*
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RadarBackground
import com.example.viewmodel.ActiveSheet
import com.example.viewmodel.RadarViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                RadarDzApp()
            }
        }
    }
}

@Composable
fun RadarDzApp(
    viewModel: RadarViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    val layoutDirection = when (uiState.language) {
        AppLanguage.ARABIC -> LayoutDirection.Rtl
        AppLanguage.FRENCH, AppLanguage.ENGLISH -> LayoutDirection.Ltr
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        Scaffold(
            containerColor = RadarBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(RadarBackground)
            ) {
                // 1. Interactive Vector Canvas Map Layer (Algeria)
                AlgeriaInteractiveMap(
                    events = uiState.filteredEvents,
                    cameraPosition = uiState.cameraPosition,
                    selectedEvent = uiState.selectedEvent,
                    language = uiState.language,
                    isReportPinMode = (uiState.activeSheet == ActiveSheet.REPORT_FLOW && uiState.reportFlowState.step == 2),
                    reportPinLat = uiState.reportFlowState.latitude,
                    reportPinLng = uiState.reportFlowState.longitude,
                    onMapTransform = { lat, lng, zoom ->
                        viewModel.updateCameraPosition(lat, lng, zoom)
                    },
                    onSelectEvent = { event ->
                        viewModel.selectEvent(event, openFullDetails = false)
                    },
                    onClusterClick = { lat, lng, nextZoom ->
                        viewModel.flyToCoordinates(lat, lng, nextZoom)
                    },
                    onMapTapLocation = { lat, lng ->
                        if (uiState.activeSheet == ActiveSheet.REPORT_FLOW && uiState.reportFlowState.step == 2) {
                            val closestWilaya = AlgeriaMapData.allWilayas.minByOrNull {
                                Math.hypot(it.centerLat - lat, it.centerLng - lng)
                            }
                            val commune = closestWilaya?.defaultCommunes?.firstOrNull() ?: closestWilaya?.nameAr ?: "الجزائر"
                            viewModel.updateReportLocation(closestWilaya?.code ?: 16, commune, lat, lng)
                        } else if (uiState.selectedEvent != null) {
                            viewModel.selectEvent(null)
                        }
                    }
                )

                // 2. Floating Top Header & Filter Chips
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                ) {
                    TopBar(
                        language = uiState.language,
                        searchQuery = uiState.searchQuery,
                        unreadNotifsCount = uiState.notifications.size,
                        isDemoBannerDismissed = uiState.isDemoModeBannerDismissed,
                        onSearchChange = { viewModel.setSearchQuery(it) },
                        onOpenSheet = { sheet -> viewModel.openSheet(sheet) },
                        onLanguageChange = { lang -> viewModel.setLanguage(lang) },
                        onDismissDemoBanner = { viewModel.dismissDemoBanner() }
                    )

                    QuickCategoryFilterBar(
                        selectedCategories = uiState.selectedCategories,
                        language = uiState.language,
                        onToggleCategory = { viewModel.toggleCategoryFilter(it) },
                        onOpenAllFilters = { viewModel.openSheet(ActiveSheet.FILTERS_SHEET) }
                    )
                }

                // 3. Floating Map Controls (Zoom, Recenter, Location, Legend, NASA Live Satellite)
                MapControls(
                    currentZoom = uiState.cameraPosition.zoom,
                    isLegendVisible = uiState.isLegendVisible,
                    language = uiState.language,
                    totalEventsCount = uiState.filteredEvents.size,
                    totalReportsToday = uiState.totalReportsCountToday,
                    isSatelliteSyncing = uiState.isLiveSatelliteSyncing,
                    liveSatelliteCount = uiState.liveSatelliteHotspotsCount,
                    onSyncSatellite = { viewModel.syncLiveSatelliteHotspots() },
                    onZoomIn = { viewModel.zoomIn() },
                    onZoomOut = { viewModel.zoomOut() },
                    onRecenter = { viewModel.recenterAlgeria() },
                    onMyLocation = { viewModel.openSheet(ActiveSheet.AROUND_ME) },
                    onToggleLegend = { viewModel.toggleLegend() },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(bottom = 70.dp)
                )

                // 4. Floating Bottom Overlays (Event Preview Card OR Bottom Navigation)
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    // Selected Event Floating Preview Card
                    AnimatedVisibility(
                        visible = (uiState.selectedEvent != null && uiState.activeSheet == ActiveSheet.EVENT_PREVIEW),
                        enter = slideInVertically { it } + fadeIn(),
                        exit = slideOutVertically { it } + fadeOut()
                    ) {
                        uiState.selectedEvent?.let { event ->
                            EventPreviewCard(
                                event = event,
                                language = uiState.language,
                                onViewDetails = {
                                    viewModel.selectEvent(event, openFullDetails = true)
                                },
                                onClose = {
                                    viewModel.selectEvent(null)
                                }
                            )
                        }
                    }

                    // Floating Bottom Navigation Bar
                    BottomNavBar(
                        activeSheet = uiState.activeSheet,
                        language = uiState.language,
                        unreadAlertsCount = uiState.notifications.size,
                        onTabSelected = { sheet ->
                            if (sheet == ActiveSheet.NONE) {
                                viewModel.closeSheet()
                            } else {
                                viewModel.openSheet(sheet)
                            }
                        },
                        onStartReport = {
                            viewModel.startReportFlow()
                        }
                    )
                }

                // 5. Full Incident Details Sheet
                if (uiState.activeSheet == ActiveSheet.EVENT_DETAILS && uiState.selectedEvent != null) {
                    EventDetailSheet(
                        event = uiState.selectedEvent!!,
                        language = uiState.language,
                        onAddReportForEvent = { event ->
                            viewModel.startReportFlow(prefillType = event.type)
                        },
                        onDismiss = { viewModel.closeSheet() }
                    )
                }

                // 6. "What's Happening Now" Live Feed Sheet
                if (uiState.activeSheet == ActiveSheet.NOW_FEED) {
                    NowLiveFeedSheet(
                        events = uiState.allEvents,
                        language = uiState.language,
                        onSelectEvent = { event ->
                            viewModel.selectEvent(event, openFullDetails = false)
                        },
                        onDismiss = { viewModel.closeSheet() }
                    )
                }

                // 7. National Alerts & Notifications Sheet
                if (uiState.activeSheet == ActiveSheet.NOTIFICATIONS) {
                    NotificationsSheet(
                        notifications = uiState.notifications,
                        language = uiState.language,
                        onNotificationClick = { eventId ->
                            if (eventId != null) {
                                val evt = uiState.allEvents.find { it.id == eventId }
                                if (evt != null) {
                                    viewModel.selectEvent(evt, openFullDetails = true)
                                }
                            }
                        },
                        onDismiss = { viewModel.closeSheet() }
                    )
                }

                // 8. Observer Profile Sheet
                if (uiState.activeSheet == ActiveSheet.PROFILE) {
                    ProfileSheet(
                        profile = uiState.userProfile,
                        language = uiState.language,
                        onDismiss = { viewModel.closeSheet() }
                    )
                }

                // 9. Around Me Proximity Scanner Sheet
                if (uiState.activeSheet == ActiveSheet.AROUND_ME) {
                    AroundMeSheet(
                        nearbyEvents = uiState.aroundMeEvents,
                        radiusKm = uiState.aroundMeRadiusKm,
                        language = uiState.language,
                        onSelectEvent = { event ->
                            viewModel.selectEvent(event, openFullDetails = false)
                        },
                        onDismiss = { viewModel.closeSheet() }
                    )
                }

                // 10. Advanced Filters Bottom Sheet
                if (uiState.activeSheet == ActiveSheet.FILTERS_SHEET) {
                    FullFiltersBottomSheet(
                        selectedCategories = uiState.selectedCategories,
                        selectedStatus = uiState.selectedStatus,
                        selectedSeverity = uiState.selectedSeverity,
                        selectedTimeFilter = uiState.selectedTimeFilter,
                        selectedWilayaCode = uiState.selectedWilayaCode,
                        language = uiState.language,
                        onToggleCategory = { viewModel.toggleCategoryFilter(it) },
                        onSetStatus = { viewModel.setStatusFilter(it) },
                        onSetSeverity = { viewModel.setSeverityFilter(it) },
                        onSetTimeFilter = { viewModel.setTimeFilter(it) },
                        onSetWilaya = { viewModel.setWilayaFilter(it) },
                        onClearAll = { viewModel.clearAllFilters() },
                        onDismiss = { viewModel.closeSheet() }
                    )
                }

                // 11. 5-Step Incident Report Wizard Dialog
                if (uiState.activeSheet == ActiveSheet.REPORT_FLOW) {
                    ReportFlowDialog(
                        state = uiState.reportFlowState,
                        language = uiState.language,
                        onStepChange = { viewModel.setReportStep(it) },
                        onTypeSelect = { viewModel.updateReportType(it) },
                        onLocationUpdate = { code, com, lat, lng ->
                            viewModel.updateReportLocation(code, com, lat, lng)
                        },
                        onDescriptionChange = { viewModel.updateReportDescription(it) },
                        onAttachEvidence = { viewModel.attachReportEvidence(it) },
                        onSubmit = { viewModel.submitReport() },
                        onDismiss = { viewModel.closeSheet() }
                    )
                }
            }
        }
    }
}
