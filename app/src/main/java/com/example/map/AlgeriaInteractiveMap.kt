package com.example.map

import android.graphics.Paint
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.geo.AlgeriaMapData
import com.example.geo.WilayaBoundariesData
import com.example.geo.WilayaBoundary
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.CameraPosition
import kotlinx.coroutines.launch
import kotlin.math.abs

@Composable
fun AlgeriaInteractiveMap(
    events: List<RadarEvent>,
    cameraPosition: CameraPosition,
    selectedEvent: RadarEvent?,
    language: AppLanguage,
    isReportPinMode: Boolean = false,
    reportPinLat: Double = 36.75,
    reportPinLng: Double = 3.05,
    onMapTransform: (lat: Double, lng: Double, zoom: Float) -> Unit,
    onSelectEvent: (RadarEvent) -> Unit,
    onClusterClick: (lat: Double, lng: Double, nextZoom: Float) -> Unit,
    onMapTapLocation: (lat: Double, lng: Double) -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val density = LocalDensity.current

    // Animated zoom & center coordinates
    val animZoom = remember { Animatable(cameraPosition.zoom) }
    val animCenterLat = remember { Animatable(cameraPosition.centerLat.toFloat()) }
    val animCenterLng = remember { Animatable(cameraPosition.centerLng.toFloat()) }

    // Listen to real-time tile cache updates to trigger crisp tile rendering
    val tileUpdateSignal by MapTileManager.tileUpdateSignal.collectAsState()

    // Gentle breathing beacon for selected incidents and NASA satellite hotspots
    val infiniteTransition = rememberInfiniteTransition(label = "civic_pulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_scale"
    )
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.7f,
        targetValue = 0.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pulse_alpha"
    )

    // Sync camera changes smoothly
    LaunchedEffect(cameraPosition) {
        if (cameraPosition.animated) {
            launch {
                animZoom.animateTo(
                    cameraPosition.zoom,
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)
                )
            }
            launch {
                animCenterLat.animateTo(
                    cameraPosition.centerLat.toFloat(),
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)
                )
            }
            launch {
                animCenterLng.animateTo(
                    cameraPosition.centerLng.toFloat(),
                    animationSpec = spring(dampingRatio = 0.85f, stiffness = 320f)
                )
            }
        } else {
            animZoom.snapTo(cameraPosition.zoom)
            animCenterLat.snapTo(cameraPosition.centerLat.toFloat())
            animCenterLng.snapTo(cameraPosition.centerLng.toFloat())
        }
    }

    var canvasSize by remember { mutableStateOf(Size.Zero) }

    val currentZoom = animZoom.value
    val currentCenterLat = animCenterLat.value.toDouble()
    val currentCenterLng = animCenterLng.value.toDouble()

    // Text paints for markers and labels
    val textPaintCluster = remember {
        Paint().apply {
            color = android.graphics.Color.WHITE
            textSize = with(density) { 12.dp.toPx() }
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
        }
    }
    val textPaintCity = remember {
        Paint().apply {
            color = android.graphics.Color.parseColor("#CBD5E1")
            textSize = with(density) { 11.dp.toPx() }
            isFakeBoldText = true
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
            setShadowLayer(3f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }
    val textPaintWilaya = remember {
        Paint().apply {
            color = android.graphics.Color.parseColor("#94A3B8")
            textSize = with(density) { 10.dp.toPx() }
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            setShadowLayer(2f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }
    val textPaintFirmsTag = remember {
        Paint().apply {
            color = android.graphics.Color.parseColor("#FFB74D")
            textSize = with(density) { 9.dp.toPx() }
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
            isAntiAlias = true
            setShadowLayer(2f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }
    val textPaintGraticule = remember {
        Paint().apply {
            color = android.graphics.Color.parseColor("#475569")
            textSize = with(density) { 9.5.dp.toPx() }
            textAlign = Paint.Align.LEFT
            isAntiAlias = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF090D14))
            .pointerInput(Unit) {
                detectTransformGestures { centroid, pan, zoomChange, _ ->
                    val newZoom = (currentZoom * zoomChange).coerceIn(
                        AlgeriaMapData.MIN_ZOOM,
                        AlgeriaMapData.MAX_ZOOM
                    )

                    // Standard Mercator geographic pan translation
                    val (latBefore, lngBefore) = AlgeriaMapData.screenToGeo(
                        centroid,
                        canvasSize,
                        currentZoom,
                        currentCenterLat,
                        currentCenterLng
                    )
                    val (latAfter, lngAfter) = AlgeriaMapData.screenToGeo(
                        centroid - pan,
                        canvasSize,
                        newZoom,
                        currentCenterLat,
                        currentCenterLng
                    )

                    val deltaLat = latBefore - latAfter
                    val deltaLng = lngBefore - lngAfter

                    val newLat = (currentCenterLat + deltaLat).coerceIn(18.0, 38.0)
                    val newLng = (currentCenterLng + deltaLng).coerceIn(-9.0, 13.0)

                    onMapTransform(newLat, newLng, newZoom)
                }
            }
            .pointerInput(events, currentZoom, currentCenterLat, currentCenterLng, canvasSize) {
                detectTapGestures { tapOffset ->
                    val (tapLat, tapLng) = AlgeriaMapData.screenToGeo(
                        tapOffset,
                        canvasSize,
                        currentZoom,
                        currentCenterLat,
                        currentCenterLng
                    )

                    if (isReportPinMode) {
                        onMapTapLocation(tapLat, tapLng)
                        return@detectTapGestures
                    }

                    val hitRadiusPx = 38.dp.toPx()

                    if (currentZoom < 6.8f) {
                        // Check clusters
                        val clusters = computeClusters(events, canvasSize, currentZoom, currentCenterLat, currentCenterLng)
                        for (cluster in clusters) {
                            val clusterPos = AlgeriaMapData.projectToScreen(
                                cluster.latitude,
                                cluster.longitude,
                                canvasSize,
                                currentZoom,
                                currentCenterLat,
                                currentCenterLng
                            )
                            val dist = (tapOffset - clusterPos).getDistance()
                            if (dist <= hitRadiusPx) {
                                onClusterClick(
                                    cluster.latitude,
                                    cluster.longitude,
                                    (currentZoom + 2.2f).coerceAtMost(AlgeriaMapData.MAX_ZOOM)
                                )
                                return@detectTapGestures
                            }
                        }
                    } else {
                        // Check individual event markers
                        var closestEvent: RadarEvent? = null
                        var minDist = hitRadiusPx

                        for (event in events) {
                            val eventPos = AlgeriaMapData.projectToScreen(
                                event.latitude,
                                event.longitude,
                                canvasSize,
                                currentZoom,
                                currentCenterLat,
                                currentCenterLng
                            )
                            val dist = (tapOffset - eventPos).getDistance()
                            if (dist <= minDist) {
                                minDist = dist
                                closestEvent = event
                            }
                        }

                        if (closestEvent != null) {
                            onSelectEvent(closestEvent)
                            return@detectTapGestures
                        }
                    }

                    // Tapped empty space on map
                    onMapTapLocation(tapLat, tapLng)
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            canvasSize = size
            val currentTileSignal = tileUpdateSignal // Trigger recomposition on tile updates

            // 1. Draw Real-World OpenStreetMap / CARTO Dark Matter raster tiles
            drawCartoDarkBasemapTiles(
                size = size,
                centerLat = currentCenterLat,
                centerLng = currentCenterLng,
                zoom = currentZoom
            )

            // 2. Vector Landmass & Relief Fallback / Overlay
            drawAlgeriaVectorLandmass(
                size = size,
                centerLat = currentCenterLat,
                centerLng = currentCenterLng,
                zoom = currentZoom
            )

            // 3. Draw Detailed Wilaya Boundaries (Polygons & Administrative Borders)
            drawWilayaBoundariesVector(
                size = size,
                centerLat = currentCenterLat,
                centerLng = currentCenterLng,
                zoom = currentZoom,
                events = events,
                textPaint = textPaintWilaya,
                language = language
            )

            // 4. Draw Geospatial Lat/Lng Graticules
            drawGeospatialGraticules(
                size = size,
                centerLat = currentCenterLat,
                centerLng = currentCenterLng,
                zoom = currentZoom,
                textPaint = textPaintGraticule
            )

            // 5. Draw National Transit Highways
            drawNationalHighways(
                size = size,
                centerLat = currentCenterLat,
                centerLng = currentCenterLng,
                zoom = currentZoom
            )

            // 6. Draw 58 Wilaya Capitals & Major Urban Centers
            drawWilayaCities(
                size = size,
                centerLat = currentCenterLat,
                centerLng = currentCenterLng,
                zoom = currentZoom,
                paint = textPaintCity,
                language = language
            )

            // 7. Draw Incident Clusters or Individual Markers (with NASA FIRMS Satellite highlights)
            if (currentZoom < 6.8f) {
                val clusters = computeClusters(events, size, currentZoom, currentCenterLat, currentCenterLng)
                drawClusters(
                    clusters = clusters,
                    size = size,
                    centerLat = currentCenterLat,
                    centerLng = currentCenterLng,
                    zoom = currentZoom,
                    textPaint = textPaintCluster
                )
            } else {
                drawIndividualEvents(
                    events = events,
                    selectedEvent = selectedEvent,
                    size = size,
                    centerLat = currentCenterLat,
                    centerLng = currentCenterLng,
                    zoom = currentZoom,
                    pulseScale = pulseScale,
                    pulseAlpha = pulseAlpha,
                    textPaint = textPaintCluster,
                    firmsPaint = textPaintFirmsTag
                )
            }

            // 8. Draw Report Pinpoint Marker (if active)
            if (isReportPinMode) {
                drawReportPin(
                    lat = reportPinLat,
                    lng = reportPinLng,
                    size = size,
                    centerLat = currentCenterLat,
                    centerLng = currentCenterLng,
                    zoom = currentZoom,
                    pulseScale = pulseScale,
                    pulseAlpha = pulseAlpha
                )
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Geospatial Drawing Implementations
// ---------------------------------------------------------------------------

private fun DrawScope.drawCartoDarkBasemapTiles(
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float
) {
    if (size.width == 0f || size.height == 0f) return

    val visibleTiles = MapTileManager.getVisibleTiles(
        centerLat = centerLat,
        centerLng = centerLng,
        zoom = zoom,
        screenWidth = size.width,
        screenHeight = size.height
    )

    for (tile in visibleTiles) {
        val bitmap = MapTileManager.getTile(tile.zoom, tile.x, tile.y)
        if (bitmap != null) {
            drawImage(
                image = bitmap.asImageBitmap(),
                dstOffset = IntOffset(tile.screenX.toInt(), tile.screenY.toInt()),
                dstSize = IntSize(tile.size.toInt() + 1, tile.size.toInt() + 1)
            )
        }
    }
}

private fun DrawScope.drawAlgeriaVectorLandmass(
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float
) {
    val coords = AlgeriaMapData.algeriaOutlineCoordinates
    if (coords.isEmpty()) return

    val path = Path()
    val firstScreen = AlgeriaMapData.projectToScreen(coords.first().first, coords.first().second, size, zoom, centerLat, centerLng)
    path.moveTo(firstScreen.x, firstScreen.y)

    for (i in 1 until coords.size) {
        val pt = AlgeriaMapData.projectToScreen(coords[i].first, coords[i].second, size, zoom, centerLat, centerLng)
        path.lineTo(pt.x, pt.y)
    }
    path.close()

    // Smooth subtle land glow
    drawPath(
        path = path,
        color = Color(0xFF131A24).copy(alpha = 0.35f)
    )

    // Administrative Border Outline (Obsidian Gold/Teal Tint)
    drawPath(
        path = path,
        color = Color(0xFF38BDF8).copy(alpha = 0.45f),
        style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
    )

    // Mediterranean Coastline Highlighting (First 18 points)
    val coastCoords = coords.take(18)
    if (coastCoords.size > 1) {
        val coastPath = Path()
        val cFirst = AlgeriaMapData.projectToScreen(coastCoords.first().first, coastCoords.first().second, size, zoom, centerLat, centerLng)
        coastPath.moveTo(cFirst.x, cFirst.y)
        for (i in 1 until coastCoords.size) {
            val cPt = AlgeriaMapData.projectToScreen(coastCoords[i].first, coastCoords[i].second, size, zoom, centerLat, centerLng)
            coastPath.lineTo(cPt.x, cPt.y)
        }
        drawPath(
            path = coastPath,
            color = Color(0xFF38BDF8).copy(alpha = 0.85f),
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

/**
 * Draws high-precision vector boundaries for Algerian Wilayas.
 */
private fun DrawScope.drawWilayaBoundariesVector(
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    events: List<RadarEvent>,
    textPaint: Paint,
    language: AppLanguage
) {
    if (zoom < 5.0f) return

    val boundaries = WilayaBoundariesData.allWilayaBoundaries
    val strokeAlpha = ((zoom - 5.0f) / 3.0f).coerceIn(0.15f, 0.65f)
    val fillAlpha = ((zoom - 5.5f) / 4.0f).coerceIn(0.02f, 0.08f)

    val activeFireWilayaCodes = events.filter { it.type == EventType.FIRE }.map { it.wilayaCode }.toSet()

    for (wilaya in boundaries) {
        if (wilaya.polygon.size < 3) continue

        val path = Path()
        val p0 = AlgeriaMapData.projectToScreen(wilaya.polygon[0].first, wilaya.polygon[0].second, size, zoom, centerLat, centerLng)
        path.moveTo(p0.x, p0.y)

        for (k in 1 until wilaya.polygon.size) {
            val pk = AlgeriaMapData.projectToScreen(wilaya.polygon[k].first, wilaya.polygon[k].second, size, zoom, centerLat, centerLng)
            path.lineTo(pk.x, pk.y)
        }
        path.close()

        val hasActiveFire = activeFireWilayaCodes.contains(wilaya.code)

        val boundaryColor = if (hasActiveFire) {
            Color(0xFFFF5722).copy(alpha = (strokeAlpha + 0.2f).coerceAtMost(0.85f))
        } else {
            wilaya.regionType.themeColor.copy(alpha = strokeAlpha)
        }

        // Subtle region tint fill
        drawPath(
            path = path,
            color = if (hasActiveFire) Color(0xFFFF5722).copy(alpha = 0.08f) else wilaya.regionType.themeColor.copy(alpha = fillAlpha)
        )

        // Vector border stroke
        drawPath(
            path = path,
            color = boundaryColor,
            style = Stroke(
                width = if (hasActiveFire) 1.6.dp.toPx() else 1.0.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )

        // At higher zoom levels, render Wilaya name placard in centroid
        if (zoom in 7.2f..13.5f) {
            val centerPos = AlgeriaMapData.projectToScreen(wilaya.centerLat, wilaya.centerLng, size, zoom, centerLat, centerLng)
            if (centerPos.x in 20f..(size.width - 20f) && centerPos.y in 20f..(size.height - 20f)) {
                drawContext.canvas.nativeCanvas.drawText(
                    "${wilaya.code}. ${wilaya.getName(language)}",
                    centerPos.x,
                    centerPos.y,
                    textPaint
                )
            }
        }
    }
}

private fun DrawScope.drawGeospatialGraticules(
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    textPaint: Paint
) {
    val latitudes = listOf(36.0, 32.0, 28.0, 24.0, 20.0)
    val longitudes = listOf(-6.0, -2.0, 2.0, 6.0, 10.0)

    for (lat in latitudes) {
        val pLeft = AlgeriaMapData.projectToScreen(lat, -8.5, size, zoom, centerLat, centerLng)
        val pRight = AlgeriaMapData.projectToScreen(lat, 12.0, size, zoom, centerLat, centerLng)

        drawLine(
            color = Color(0xFF1E293B).copy(alpha = 0.5f),
            start = Offset(0f, pLeft.y),
            end = Offset(size.width, pRight.y),
            strokeWidth = 0.8.dp.toPx()
        )

        if (pRight.y in 24f..(size.height - 24f)) {
            drawContext.canvas.nativeCanvas.drawText(
                "${lat.toInt()}°N",
                size.width - 32.dp.toPx(),
                pRight.y - 4.dp.toPx(),
                textPaint
            )
        }
    }

    for (lng in longitudes) {
        val pTop = AlgeriaMapData.projectToScreen(37.5, lng, size, zoom, centerLat, centerLng)
        val pBottom = AlgeriaMapData.projectToScreen(18.5, lng, size, zoom, centerLat, centerLng)

        drawLine(
            color = Color(0xFF1E293B).copy(alpha = 0.5f),
            start = Offset(pTop.x, 0f),
            end = Offset(pBottom.x, size.height),
            strokeWidth = 0.8.dp.toPx()
        )
    }
}

private fun DrawScope.drawNationalHighways(
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float
) {
    val alpha = (0.25f + (zoom - 5.0f) * 0.12f).coerceIn(0.2f, 0.7f)

    for ((index, route) in AlgeriaMapData.highwayRoutes.withIndex()) {
        if (route.size < 2) continue
        val path = Path()
        val p0 = AlgeriaMapData.projectToScreen(route[0].first, route[0].second, size, zoom, centerLat, centerLng)
        path.moveTo(p0.x, p0.y)

        for (k in 1 until route.size) {
            val pK = AlgeriaMapData.projectToScreen(route[k].first, route[k].second, size, zoom, centerLat, centerLng)
            path.lineTo(pK.x, pK.y)
        }

        val strokeColor = if (index == 0) Color(0xFF64748B) else Color(0xFF334155)
        val strokeWidth = if (index == 0) 1.8.dp.toPx() else 1.2.dp.toPx()

        drawPath(
            path = path,
            color = strokeColor.copy(alpha = alpha),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawWilayaCities(
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    paint: Paint,
    language: AppLanguage
) {
    val wilayas = AlgeriaMapData.allWilayas
    val shouldShowLabels = zoom >= 7.0f

    for (wilaya in wilayas) {
        val pos = AlgeriaMapData.projectToScreen(wilaya.centerLat, wilaya.centerLng, size, zoom, centerLat, centerLng)

        if (pos.x < -40 || pos.x > size.width + 40 || pos.y < -40 || pos.y > size.height + 40) {
            continue
        }

        val isMajorCity = wilaya.code in listOf(16, 31, 25, 6, 15, 19, 23, 11, 8, 30, 47, 13)

        // Glowing city dot
        val dotRadius = if (isMajorCity) 3.5.dp.toPx() else 2.0.dp.toPx()
        val dotColor = if (isMajorCity) Color(0xFF38BDF8) else Color(0xFF64748B)

        drawCircle(
            color = dotColor.copy(alpha = if (isMajorCity || zoom > 6.5f) 0.9f else 0.45f),
            radius = dotRadius,
            center = pos
        )

        // City name label
        if (shouldShowLabels || (isMajorCity && zoom >= 5.8f)) {
            val name = wilaya.getName(language)
            drawContext.canvas.nativeCanvas.drawText(
                name,
                pos.x + 6.dp.toPx(),
                pos.y + 4.dp.toPx(),
                paint
            )
        }
    }
}

private fun DrawScope.drawClusters(
    clusters: List<EventCluster>,
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    textPaint: Paint
) {
    for (cluster in clusters) {
        val pos = AlgeriaMapData.projectToScreen(cluster.latitude, cluster.longitude, size, zoom, centerLat, centerLng)

        // Category accent aura
        drawCircle(
            color = cluster.dominantType.color.copy(alpha = 0.25f),
            radius = 20.dp.toPx(),
            center = pos
        )

        // Dark charcoal surface badge
        drawCircle(
            color = RadarSurfaceElevated,
            radius = 16.dp.toPx(),
            center = pos
        )

        // Category colored border ring
        drawCircle(
            color = cluster.dominantType.color,
            radius = 16.dp.toPx(),
            center = pos,
            style = Stroke(width = 1.8.dp.toPx())
        )

        // Emoji & Count text (e.g. 🔥 23)
        val label = "${cluster.dominantType.icon} ${cluster.events.size}"
        drawContext.canvas.nativeCanvas.drawText(
            label,
            pos.x,
            pos.y + 4.dp.toPx(),
            textPaint
        )
    }
}

private fun DrawScope.drawIndividualEvents(
    events: List<RadarEvent>,
    selectedEvent: RadarEvent?,
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    pulseScale: Float,
    pulseAlpha: Float,
    textPaint: Paint,
    firmsPaint: Paint
) {
    for (event in events) {
        val pos = AlgeriaMapData.projectToScreen(event.latitude, event.longitude, size, zoom, centerLat, centerLng)

        val isSelected = (selectedEvent?.id == event.id)
        val isFirmsSatellite = event.id.startsWith("firms_")
        val isSatelliteHotspot = isFirmsSatellite || event.id.startsWith("nasa_") || event.id.startsWith("live_risk_")
        val isCritical = (event.severity == Severity.CRITICAL)

        if (isSelected) {
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = 24.dp.toPx() * pulseScale,
                center = pos
            )
            drawCircle(
                color = Color.White,
                radius = 18.dp.toPx(),
                center = pos,
                style = Stroke(width = 2.2.dp.toPx())
            )
        } else if (isFirmsSatellite) {
            // NASA FIRMS Satellite Thermal Anomaly Pulse Aura (Golden Red Radiance)
            drawCircle(
                color = Color(0xFFFF5722).copy(alpha = pulseAlpha * 0.55f),
                radius = 22.dp.toPx() * pulseScale,
                center = pos
            )
            drawCircle(
                color = Color(0xFFFF9800).copy(alpha = 0.35f),
                radius = 16.dp.toPx(),
                center = pos
            )
        } else if (isSatelliteHotspot || isCritical) {
            drawCircle(
                color = event.type.color.copy(alpha = pulseAlpha * 0.45f),
                radius = 18.dp.toPx() * pulseScale,
                center = pos
            )
        }

        // Base Marker Circle
        val markerRadius = if (isSelected) 16.dp.toPx() else 14.dp.toPx()
        drawCircle(
            color = RadarSurfaceElevated,
            radius = markerRadius,
            center = pos
        )
        drawCircle(
            color = if (isFirmsSatellite) Color(0xFFFF6D00) else if (isSatelliteHotspot) Color(0xFFFF9800) else event.type.color,
            radius = markerRadius,
            center = pos,
            style = Stroke(width = if (isFirmsSatellite) 2.4.dp.toPx() else 2.0.dp.toPx())
        )

        // Event icon centered inside
        val icon = if (isFirmsSatellite) "🛰️" else if (isSatelliteHotspot) "🛰️" else event.type.icon
        drawContext.canvas.nativeCanvas.drawText(
            icon,
            pos.x,
            pos.y + 4.dp.toPx(),
            textPaint
        )

        // NASA FIRMS badge tag at high zoom levels
        if (isFirmsSatellite && zoom >= 7.8f) {
            drawContext.canvas.nativeCanvas.drawText(
                "FIRMS",
                pos.x,
                pos.y + markerRadius + 11.dp.toPx(),
                firmsPaint
            )
        }
    }
}

private fun DrawScope.drawReportPin(
    lat: Double,
    lng: Double,
    size: Size,
    centerLat: Double,
    centerLng: Double,
    zoom: Float,
    pulseScale: Float,
    pulseAlpha: Float
) {
    val pos = AlgeriaMapData.projectToScreen(lat, lng, size, zoom, centerLat, centerLng)

    drawCircle(
        color = CivicAccentBlue.copy(alpha = pulseAlpha * 0.5f),
        radius = 24.dp.toPx() * pulseScale,
        center = pos
    )

    // Center Pin
    drawCircle(
        color = Color.White,
        radius = 10.dp.toPx(),
        center = pos
    )
    drawCircle(
        color = CivicAccentBlue,
        radius = 6.dp.toPx(),
        center = pos
    )
}

private fun computeClusters(
    events: List<RadarEvent>,
    canvasSize: Size,
    zoom: Float,
    centerLat: Double,
    centerLng: Double
): List<EventCluster> {
    val clusters = mutableListOf<EventCluster>()
    val clusterRadiusPx = 110f

    for (event in events) {
        val eventScreen = AlgeriaMapData.projectToScreen(event.latitude, event.longitude, canvasSize, zoom, centerLat, centerLng)

        var matched = false
        for (i in clusters.indices) {
            val c = clusters[i]
            val cScreen = AlgeriaMapData.projectToScreen(c.latitude, c.longitude, canvasSize, zoom, centerLat, centerLng)
            val dist = (eventScreen - cScreen).getDistance()

            if (dist < clusterRadiusPx) {
                val updatedEvents = c.events + event
                val avgLat = updatedEvents.map { it.latitude }.average()
                val avgLng = updatedEvents.map { it.longitude }.average()
                val dominant = updatedEvents.groupBy { it.type }.maxByOrNull { it.value.size }?.key ?: event.type

                clusters[i] = c.copy(
                    events = updatedEvents,
                    latitude = avgLat,
                    longitude = avgLng,
                    dominantType = dominant,
                    totalReports = updatedEvents.sumOf { it.reportCount }
                )
                matched = true
                break
            }
        }

        if (!matched) {
            clusters.add(
                EventCluster(
                    clusterId = "c_${event.id}",
                    latitude = event.latitude,
                    longitude = event.longitude,
                    dominantType = event.type,
                    events = listOf(event),
                    totalReports = event.reportCount
                )
            )
        }
    }
    return clusters
}
