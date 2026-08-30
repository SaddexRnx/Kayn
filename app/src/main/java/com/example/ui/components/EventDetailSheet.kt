package com.example.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ThumbUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventDetailSheet(
    event: RadarEvent,
    language: AppLanguage,
    onAddReportForEvent: (RadarEvent) -> Unit,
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
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
                .verticalScroll(rememberScrollState())
        ) {
            // Top Bar with Category, Status, Severity & Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Category Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(event.type.color.copy(alpha = 0.2f))
                            .border(1.dp, event.type.color.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(event.type.icon, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = event.type.getLocalizedTitle(language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = event.type.color
                            )
                        }
                    }

                    // Severity Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(event.severity.color.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = event.severity.getLabel(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = event.severity.color
                        )
                    }

                    // Status Badge
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(event.status.color.copy(alpha = 0.2f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = event.status.getLabel(language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = event.status.color
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = RadarTextMuted)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Main Title
            Text(
                text = event.getTitle(language),
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = RadarTextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Location coordinates & Commune
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Place,
                    contentDescription = null,
                    tint = RadarCyan,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${event.getCommune(language)} • ولاية ${event.getWilayaName(language)} (رمز ${event.wilayaCode})",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = RadarCyan
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "GPS: ${String.format("%.4f", event.latitude)}, ${String.format("%.4f", event.longitude)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarTextMuted
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Description Card
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RadarSurfaceCard,
                border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = event.getDescription(language),
                    style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                    color = RadarTextPrimary,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Key Metrics Row (Confidence, Reports count, Images, Sources)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MetricCard(
                    title = when (language) { AppLanguage.ARABIC -> "الموثوقية"; else -> "Confidence" },
                    value = "${event.confidence}%",
                    color = if (event.confidence > 80) RadarGreen else RadarAmber,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = when (language) { AppLanguage.ARABIC -> "البلاغات"; else -> "Reports" },
                    value = "${event.reportCount}",
                    color = RadarTextPrimary,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = when (language) { AppLanguage.ARABIC -> "الصور"; else -> "Photos" },
                    value = "${event.imageCount}",
                    color = RadarCyan,
                    modifier = Modifier.weight(1f)
                )
                MetricCard(
                    title = when (language) { AppLanguage.ARABIC -> "المصادر"; else -> "Sources" },
                    value = "${event.sourceCount}",
                    color = RadarAmber,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Photo Evidence Gallery
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "معرض الصور والأدلة الميدانية"
                    AppLanguage.FRENCH -> "Galerie et preuves photographiques"
                    AppLanguage.ENGLISH -> "Photo & Field Evidence Gallery"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = RadarTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(event.imageCount.coerceAtLeast(3)) { index ->
                    PhotoEvidenceItem(index = index + 1, eventType = event.type)
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Event Timeline
            if (event.timeline.isNotEmpty()) {
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "تسلسل تطور الحدث الميداني"
                        AppLanguage.FRENCH -> "Chronologie des événements"
                        AppLanguage.ENGLISH -> "Incident Timeline"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = RadarTextPrimary
                )
                Spacer(modifier = Modifier.height(10.dp))

                event.timeline.forEachIndexed { idx, item ->
                    TimelineItemRow(
                        item = item,
                        language = language,
                        isLast = (idx == event.timeline.size - 1)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))
            }

            // Citizen Reports Stream
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "شهادات وبلاغات المواطنين المباشرة"
                    AppLanguage.FRENCH -> "Témoignages et signalements citoyens"
                    AppLanguage.ENGLISH -> "Citizen Reports Stream"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = RadarTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (event.reports.isEmpty()) {
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "لا توجد بلاغات نصية إضافية حالياً."
                        AppLanguage.FRENCH -> "Aucun autre rapport textuel pour le moment."
                        AppLanguage.ENGLISH -> "No additional textual reports yet."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = RadarTextMuted
                )
            } else {
                event.reports.forEach { report ->
                    CitizenReportCard(
                        report = report,
                        language = language,
                        isSensitivePrivacy = event.isSensitivePrivacy
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Add Report / Update CTA Button
            Button(
                onClick = { onAddReportForEvent(event) },
                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AddCircle,
                        contentDescription = null,
                        tint = Color.Black,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "أضف بلاغاً أو شهادة ميدانية لهذا الحدث"
                            AppLanguage.FRENCH -> "Ajouter un signalement à cet incident"
                            AppLanguage.ENGLISH -> "Contribute Report / Update"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.Black
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    title: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RadarSurfaceCard,
        border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
        modifier = modifier
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                color = color
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = RadarTextMuted
            )
        }
    }
}

@Composable
private fun PhotoEvidenceItem(
    index: Int,
    eventType: EventType
) {
    Box(
        modifier = Modifier
            .size(130.dp, 95.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        eventType.color.copy(alpha = 0.25f),
                        RadarSurfaceCard
                    )
                )
            )
            .border(1.dp, RadarSurfaceBorder, RoundedCornerShape(12.dp))
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxSize()
        ) {
            Icon(
                Icons.Outlined.PhotoCamera,
                contentDescription = null,
                tint = eventType.color,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "DEMO EVIDENCE #$index",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = RadarTextSecondary
            )
            Text(
                text = "GPS Verified 🛡️",
                fontSize = 8.sp,
                color = RadarGreen
            )
        }
    }
}

@Composable
private fun TimelineItemRow(
    item: EventTimelineItem,
    language: AppLanguage,
    isLast: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        // Time & Line
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(48.dp)
        ) {
            Text(
                text = item.time,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = RadarCyan
            )
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (item.isKeyMilestone) RadarGreen.copy(alpha = 0.3f) else RadarSurfaceElevated)
                    .border(1.dp, if (item.isKeyMilestone) RadarGreen else RadarSurfaceBorder, CircleShape)
            ) {
                Text(item.icon, fontSize = 10.sp)
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(30.dp)
                        .background(RadarSurfaceBorder)
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Content
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp)
        ) {
            Text(
                text = item.getTitle(language),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = RadarTextPrimary
            )
            if (item.descriptionAr.isNotEmpty()) {
                Text(
                    text = item.getDescription(language),
                    style = MaterialTheme.typography.bodySmall,
                    color = RadarTextSecondary
                )
            }
        }
    }
}

@Composable
private fun CitizenReportCard(
    report: CitizenReport,
    language: AppLanguage,
    isSensitivePrivacy: Boolean
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RadarSurfaceCard,
        border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(RadarSurfaceElevated)
                            .border(1.dp, RadarGreen.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Text(if (report.isVerifiedContributor) "🛡️" else "👤", fontSize = 12.sp)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isSensitivePrivacy) {
                                when (language) {
                                    AppLanguage.ARABIC -> "مساهم معتمد (خصوصية محمية 🔒)"
                                    AppLanguage.FRENCH -> "Contributeur vérifié (Privé 🔒)"
                                    AppLanguage.ENGLISH -> "Verified contributor (Protected 🔒)"
                                }
                            } else {
                                report.username
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (report.isVerifiedContributor) RadarGreen else RadarTextPrimary
                        )
                        Text(
                            text = report.getTimestamp(language),
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted
                        )
                    }
                }

                // Upvotes
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(RadarSurfaceElevated)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Icon(
                        Icons.Outlined.ThumbUp,
                        contentDescription = null,
                        tint = RadarCyan,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "+${report.upvotes}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = RadarCyan
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = report.getContent(language),
                style = MaterialTheme.typography.bodySmall,
                color = RadarTextPrimary
            )
        }
    }
}
