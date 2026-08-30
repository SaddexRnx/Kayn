package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Feed
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.ui.theme.*
import com.example.viewmodel.ActiveSheet

@Composable
fun BottomNavBar(
    activeSheet: ActiveSheet,
    language: AppLanguage,
    unreadAlertsCount: Int,
    onTabSelected: (ActiveSheet) -> Unit,
    onStartReport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = RadarSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, RadarSurfaceBorder),
        shadowElevation = 14.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp, horizontal = 4.dp)
        ) {
            // Tab 1: Map (Main geospatial radar)
            NavTabItem(
                label = when (language) { AppLanguage.ARABIC -> "الخريطة"; AppLanguage.FRENCH -> "Carte"; else -> "Map" },
                icon = Icons.Outlined.Map,
                isSelected = (activeSheet == ActiveSheet.NONE || activeSheet == ActiveSheet.EVENT_PREVIEW),
                onClick = { onTabSelected(ActiveSheet.NONE) }
            )

            // Tab 2: Activity Feed
            NavTabItem(
                label = when (language) { AppLanguage.ARABIC -> "الأحداث"; AppLanguage.FRENCH -> "Flux"; else -> "Feed" },
                icon = Icons.Outlined.Feed,
                isSelected = (activeSheet == ActiveSheet.NOW_FEED),
                onClick = { onTabSelected(ActiveSheet.NOW_FEED) }
            )

            // Central Civic Action: REPORT INCIDENT (+)
            Surface(
                onClick = onStartReport,
                shape = CircleShape,
                color = RadarTextPrimary,
                shadowElevation = 4.dp,
                modifier = Modifier
                    .size(44.dp)
                    .offset(y = (-2).dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        Icons.Default.Add,
                        contentDescription = "Report",
                        tint = RadarBackground,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // Tab 4: Alerts
            NavTabItem(
                label = when (language) { AppLanguage.ARABIC -> "التنبيهات"; AppLanguage.FRENCH -> "Alertes"; else -> "Alerts" },
                icon = Icons.Outlined.Notifications,
                isSelected = (activeSheet == ActiveSheet.NOTIFICATIONS),
                badgeCount = unreadAlertsCount,
                onClick = { onTabSelected(ActiveSheet.NOTIFICATIONS) }
            )

            // Tab 5: Profile
            NavTabItem(
                label = when (language) { AppLanguage.ARABIC -> "الملف"; AppLanguage.FRENCH -> "Profil"; else -> "Profile" },
                icon = Icons.Outlined.Person,
                isSelected = (activeSheet == ActiveSheet.PROFILE),
                onClick = { onTabSelected(ActiveSheet.PROFILE) }
            )
        }
    }
}

@Composable
private fun NavTabItem(
    label: String,
    icon: ImageVector,
    isSelected: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        BadgedBox(
            badge = {
                if (badgeCount > 0) {
                    Badge(
                        containerColor = EventFireColor,
                        contentColor = Color.White
                    ) {
                        Text("$badgeCount", fontSize = 8.sp)
                    }
                }
            }
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isSelected) RadarTextPrimary else RadarTextMuted,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 9.5.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) RadarTextPrimary else RadarTextMuted
        )
    }
}
