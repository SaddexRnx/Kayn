package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.model.RadarEvent
import com.example.ui.theme.*

@Composable
fun EventPreviewCard(
    event: RadarEvent,
    language: AppLanguage,
    onViewDetails: (RadarEvent) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RadarSurface.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, RadarSurfaceBorder),
        shadowElevation = 16.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            // Header Row: Category Badge + Title + Close Button
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    // Category Icon Bubble
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(RadarSurfaceElevated)
                            .border(1.2.dp, event.type.color, CircleShape)
                    ) {
                        Text(event.type.icon, fontSize = 18.sp)
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = event.type.getLocalizedTitle(language),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = event.type.color
                            )

                            Spacer(modifier = Modifier.width(6.dp))

                            // Status Tag
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(RadarSurfaceElevated)
                                    .border(0.6.dp, RadarSurfaceBorder, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = event.status.getLabel(language),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = RadarTextSecondary
                                )
                            }
                        }

                        Text(
                            text = event.getTitle(language),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary,
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(26.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Close",
                        tint = RadarTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Location & Reports row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    Icons.Default.Place,
                    contentDescription = null,
                    tint = RadarTextMuted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${event.getCommune(language)} • ${event.getWilayaName(language)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RadarTextSecondary
                )

                Spacer(modifier = Modifier.weight(1f))

                Text(
                    text = "${event.reportCount} ${when (language) { AppLanguage.ARABIC -> "بلاغ"; AppLanguage.FRENCH -> "rapports"; else -> "reports" }}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = RadarTextPrimary
                )
                Text(" • ", color = RadarTextMuted)
                Text(
                    text = "${event.imageCount} ${when (language) { AppLanguage.ARABIC -> "صورة"; AppLanguage.FRENCH -> "photos"; else -> "photos" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = RadarTextMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Confidence Progress Bar
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "موثوقية البلاغات الميدانية"
                            AppLanguage.FRENCH -> "Indice de confiance"
                            AppLanguage.ENGLISH -> "Community Confidence"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = RadarTextMuted
                    )
                    Text(
                        text = "${event.confidence}%",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold, fontSize = 10.sp),
                        color = if (event.confidence > 80) CivicGreen else CivicAmber
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                LinearProgressIndicator(
                    progress = { event.confidence / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp)),
                    color = if (event.confidence > 80) CivicGreen else CivicAmber,
                    trackColor = RadarSurfaceBorder
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // CTA Button
            Button(
                onClick = { onViewDetails(event) },
                colors = ButtonDefaults.buttonColors(containerColor = RadarSurfaceElevated),
                border = BorderStroke(1.dp, RadarSurfaceBorder),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "عرض التفاصيل والأدلة الميدانية"
                            AppLanguage.FRENCH -> "Consulter l'événement & preuves"
                            AppLanguage.ENGLISH -> "View Event Details & Reports"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = RadarTextPrimary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        Icons.Default.ArrowForward,
                        contentDescription = null,
                        tint = RadarTextPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
