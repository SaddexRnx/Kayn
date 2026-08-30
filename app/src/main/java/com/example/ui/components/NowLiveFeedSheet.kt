package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
fun NowLiveFeedSheet(
    events: List<RadarEvent>,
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
                .padding(bottom = 24.dp)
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
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(RadarOrangeAlert.copy(alpha = 0.2f))
                    ) {
                        Icon(
                            Icons.Default.FlashOn,
                            contentDescription = null,
                            tint = RadarOrangeAlert,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "ما يحدث الآن في الجزائر"
                                AppLanguage.FRENCH -> "En ce moment en Algérie"
                                AppLanguage.ENGLISH -> "What's Happening Now"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "الأحداث الأكثر نشاطاً وتفاعلاً خلال الـ 24 ساعة الأخيرة"
                                AppLanguage.FRENCH -> "Événements les plus actifs ces 24 dernières heures"
                                AppLanguage.ENGLISH -> "Most active events in the last 24 hours"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted
                        )
                    }
                }

                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = RadarTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Sorted active events list (sorted by report count and recency)
            val sortedEvents = events.sortedByDescending { it.reportCount }

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxHeight(0.75f)
            ) {
                items(sortedEvents) { event ->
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
                            // Emoji
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(event.type.color.copy(alpha = 0.2f))
                            ) {
                                Text(event.type.icon, fontSize = 18.sp)
                            }

                            Spacer(modifier = Modifier.width(12.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = event.type.getLocalizedTitle(language),
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = event.type.color
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(event.severity.color.copy(alpha = 0.2f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = event.severity.getLabel(language),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = event.severity.color
                                        )
                                    }
                                }

                                Text(
                                    text = event.getTitle(language),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = RadarTextPrimary,
                                    maxLines = 1
                                )

                                Spacer(modifier = Modifier.height(2.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        Icons.Default.Place,
                                        contentDescription = null,
                                        tint = RadarCyan,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${event.getCommune(language)} (${event.getWilayaName(language)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RadarTextSecondary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            // Reports Counter Badge
                            Column(horizontalAlignment = Alignment.End) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = RadarSurfaceElevated,
                                    border = BorderStroke(1.dp, RadarSurfaceBorderSubtle)
                                ) {
                                    Text(
                                        text = "${event.reportCount} 👥",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = RadarTextPrimary,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${event.confidence}%",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (event.confidence > 80) RadarGreen else RadarAmber
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
