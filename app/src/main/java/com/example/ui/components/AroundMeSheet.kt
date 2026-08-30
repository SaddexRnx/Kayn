package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.RadarEvent
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AroundMeSheet(
    nearbyEvents: List<RadarEvent>,
    radiusKm: Int,
    language: AppLanguage,
    onSelectEvent: (RadarEvent) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RadarSurfaceElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = RadarTextMuted) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .padding(bottom = 28.dp)
        ) {
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(RadarGreen.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            Icons.Default.MyLocation,
                            contentDescription = null,
                            tint = RadarGreen,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "رادار محيطي (حول موقعي)"
                                AppLanguage.FRENCH -> "Autour de moi"
                                AppLanguage.ENGLISH -> "Around My Location"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "الأحداث والأنشطة في نطاق $radiusKm كم"
                                AppLanguage.FRENCH -> "Événements dans un rayon de $radiusKm km"
                                AppLanguage.ENGLISH -> "Incidents within $radiusKm km radius"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarGreen
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = RadarTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (nearbyEvents.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🛡️", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "لا توجد حوادث أو بلاغات طارئة في محيطك المباشر حالياً."
                                AppLanguage.FRENCH -> "Aucun incident signalé dans votre zone immédiate."
                                AppLanguage.ENGLISH -> "All clear! No active incidents around your current location."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = RadarTextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(nearbyEvents) { event ->
                        Surface(
                            onClick = {
                                onSelectEvent(event)
                                onDismiss()
                            },
                            shape = RoundedCornerShape(14.dp),
                            color = RadarSurfaceCard,
                            border = BorderStroke(1.dp, event.type.color.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(12.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .background(event.type.color.copy(alpha = 0.2f))
                                ) {
                                    Text(event.type.icon, fontSize = 18.sp)
                                }

                                Spacer(modifier = Modifier.width(10.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = event.getTitle(language),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        color = RadarTextPrimary,
                                        maxLines = 1
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            Icons.Default.Place,
                                            contentDescription = null,
                                            tint = RadarCyan,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "${event.getCommune(language)} • ${event.reportCount} بلاغات",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = RadarTextSecondary
                                        )
                                    }
                                }

                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(event.status.color.copy(alpha = 0.2f))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                    Text(
                                        text = event.status.getLabel(language),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = event.status.color
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
