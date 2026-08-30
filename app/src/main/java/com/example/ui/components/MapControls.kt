package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.EventType
import com.example.ui.theme.*

@Composable
fun MapControls(
    currentZoom: Float,
    isLegendVisible: Boolean,
    language: AppLanguage,
    totalEventsCount: Int,
    totalReportsToday: Int,
    isSatelliteSyncing: Boolean = false,
    liveSatelliteCount: Int = 0,
    onSyncSatellite: () -> Unit = {},
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onRecenter: () -> Unit,
    onMyLocation: () -> Unit,
    onToggleLegend: () -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "sync_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "spin"
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.padding(end = 12.dp, bottom = 12.dp)
    ) {
        // Collapsible Map Legend Box
        AnimatedVisibility(visible = isLegendVisible) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RadarSurface.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, RadarSurfaceBorder),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .width(220.dp)
                    .padding(bottom = 4.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "دليل فئات الأحداث"
                                AppLanguage.FRENCH -> "Catégories d'incidents"
                                AppLanguage.ENGLISH -> "Event Categories"
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary
                        )
                        IconButton(
                            onClick = onToggleLegend,
                            modifier = Modifier.size(18.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = RadarTextMuted, modifier = Modifier.size(13.dp))
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 2.dp)
                    ) {
                        Text("🛰️", fontSize = 12.sp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "رصد أقمار NASA (EONET/FIRMS)"
                                AppLanguage.FRENCH -> "Satellites NASA (EONET/FIRMS)"
                                AppLanguage.ENGLISH -> "NASA Satellite Hotspots"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color(0xFFFF9800)
                        )
                    }

                    EventType.values().take(8).forEach { type ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 2.dp)
                        ) {
                            Text(type.icon, fontSize = 12.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = type.getLocalizedTitle(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = RadarTextSecondary
                            )
                        }
                    }
                }
            }
        }

        // Live Incident & Satellite Status Badge
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RadarSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
            modifier = Modifier.padding(bottom = 2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clickable { onSyncSatellite() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "🛰️ $liveSatelliteCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(0xFFFF9800)
                )
                Text(" • ", color = RadarTextMuted, fontSize = 10.sp)
                Text(
                    text = "$totalEventsCount",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = RadarTextPrimary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = when (language) { AppLanguage.ARABIC -> "حدث"; AppLanguage.FRENCH -> "actifs"; else -> "active" },
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarTextMuted
                )
            }
        }

        // Live NASA Satellite Sync Button
        FloatingActionButton(
            onClick = onSyncSatellite,
            containerColor = if (isSatelliteSyncing) Color(0xFF1E293B) else RadarSurfaceElevated,
            contentColor = Color(0xFFFF9800),
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(4.dp),
            modifier = Modifier.size(42.dp)
        ) {
            if (isSatelliteSyncing) {
                Icon(
                    Icons.Outlined.Sync,
                    contentDescription = "Syncing NASA Satellite",
                    modifier = Modifier
                        .size(20.dp)
                        .rotate(spinAngle)
                )
            } else {
                Text("🛰️", fontSize = 16.sp)
            }
        }

        // Recenter Algeria Button
        FloatingActionButton(
            onClick = onRecenter,
            containerColor = RadarSurfaceElevated,
            contentColor = RadarTextPrimary,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(4.dp),
            modifier = Modifier.size(42.dp)
        ) {
            Text("🇩🇿", fontSize = 17.sp)
        }

        // My Location Button
        FloatingActionButton(
            onClick = onMyLocation,
            containerColor = RadarSurfaceElevated,
            contentColor = RadarTextPrimary,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(4.dp),
            modifier = Modifier.size(42.dp)
        ) {
            Icon(Icons.Outlined.MyLocation, contentDescription = "My Location", modifier = Modifier.size(19.dp))
        }

        // Zoom Controls
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RadarSurfaceElevated,
            border = BorderStroke(1.dp, RadarSurfaceBorder),
            modifier = Modifier.width(42.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                IconButton(
                    onClick = onZoomIn,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Zoom In", tint = RadarTextPrimary, modifier = Modifier.size(18.dp))
                }

                HorizontalDivider(color = RadarSurfaceBorder, thickness = 0.8.dp)

                IconButton(
                    onClick = onZoomOut,
                    modifier = Modifier.size(42.dp)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = "Zoom Out", tint = RadarTextPrimary, modifier = Modifier.size(18.dp))
                }
            }
        }

        // Legend Toggle
        FloatingActionButton(
            onClick = onToggleLegend,
            containerColor = RadarSurfaceElevated,
            contentColor = if (isLegendVisible) Color.White else RadarTextSecondary,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(3.dp),
            modifier = Modifier.size(38.dp)
        ) {
            Icon(Icons.Outlined.Info, contentDescription = "Legend", modifier = Modifier.size(17.dp))
        }
    }
}
