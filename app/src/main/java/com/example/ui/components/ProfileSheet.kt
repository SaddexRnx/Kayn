package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Verified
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
import com.example.model.UserProfile
import com.example.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileSheet(
    profile: UserProfile,
    language: AppLanguage,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RadarSurfaceElevated,
        dragHandle = { BottomSheetDefaults.DragHandle(color = RadarTextMuted) },
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            // Header Close
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = RadarTextMuted)
                }
            }

            // Avatar & Verified Tag
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(RadarSurfaceCard)
                    .border(2.dp, RadarGreen, CircleShape)
            ) {
                Text("🇩🇿", fontSize = 34.sp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = profile.username,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = RadarTextPrimary
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    Icons.Default.Verified,
                    contentDescription = "Verified",
                    tint = RadarGreen,
                    modifier = Modifier.size(20.dp)
                )
            }

            Text(
                text = profile.getTitle(language),
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = RadarCyan
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Trust Score Gauge
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RadarSurfaceCard,
                border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "مؤشر مصداقية الحساب (Trust Score)"
                                AppLanguage.FRENCH -> "Indice de fiabilité du compte"
                                AppLanguage.ENGLISH -> "Account Reliability Rating"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = RadarTextMuted
                        )
                        Text(
                            text = "${profile.reliabilityScore}/100",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Black),
                            color = RadarGreen
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    LinearProgressIndicator(
                        progress = { profile.reliabilityScore / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = RadarGreen,
                        trackColor = RadarSurfaceBorder
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "حسابك معتمد ويتم إدراج بلاغاتك الفورية بأولوية عالية في الخريطة."
                            AppLanguage.FRENCH -> "Vos signalements bénéficient d'une haute priorité de diffusion."
                            AppLanguage.ENGLISH -> "Your reports receive fast-track verification priority."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarTextSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Stats Triple Box
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RadarSurfaceCard,
                    border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "${profile.totalReports}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary
                        )
                        Text(
                            text = when (language) { AppLanguage.ARABIC -> "إجمالي البلاغات"; else -> "Total Reports" },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RadarSurfaceCard,
                    border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "${profile.validatedReports}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = RadarGreen
                        )
                        Text(
                            text = when (language) { AppLanguage.ARABIC -> "بلاغات مثبتة"; else -> "Validated" },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RadarSurfaceCard,
                    border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(12.dp)
                    ) {
                        Text(
                            text = "${profile.rejectedReports}",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = RadarRedCritical
                        )
                        Text(
                            text = when (language) { AppLanguage.ARABIC -> "مرفوضة"; else -> "Rejected" },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Badges & Privacy
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RadarSurfaceCard,
                border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Icon(
                        Icons.Default.Security,
                        contentDescription = null,
                        tint = RadarCyan,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "حماية الهوية والخصوصية المواطنية"
                                AppLanguage.FRENCH -> "Protection et anonymat civique"
                                AppLanguage.ENGLISH -> "Civic Anonymity Protection"
                            },
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary
                        )
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "لا يتم مشاركة رقم هاتفك أو اسمك الحقيقي علناً أبداً."
                                AppLanguage.FRENCH -> "Vos coordonnées privées ne sont jamais publiées."
                                AppLanguage.ENGLISH -> "Your phone and real name are never exposed publicly."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted
                        )
                    }
                }
            }
        }
    }
}
