package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AppLanguage
import com.example.ui.theme.*
import com.example.viewmodel.ActiveSheet

@Composable
fun TopBar(
    language: AppLanguage,
    searchQuery: String,
    unreadNotifsCount: Int,
    isDemoBannerDismissed: Boolean,
    onSearchChange: (String) -> Unit,
    onOpenSheet: (ActiveSheet) -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onDismissDemoBanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isSearchExpanded by remember { mutableStateOf(false) }
    var isLangMenuOpen by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        // Floating Top Bar Container (Clean Obsidian Glass)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RadarSurface.copy(alpha = 0.92f),
            border = BorderStroke(1.dp, RadarSurfaceBorder),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Left: Clean Civic Typography Logo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 2.dp)
                ) {
                    // Subtle Civic Beacon Mark
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(RadarSurfaceElevated)
                            .border(1.dp, RadarSurfaceBorder, RoundedCornerShape(10.dp))
                    ) {
                        Text(
                            text = "🇩🇿",
                            fontSize = 17.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "RADAR",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.0.sp
                                ),
                                color = RadarTextPrimary
                            )
                            Spacer(modifier = Modifier.width(3.dp))
                            Text(
                                text = "DZ",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp
                                ),
                                color = CivicAccentBlue
                            )
                        }

                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "رادار ديزاد • منصة الرصد المدني"
                                AppLanguage.FRENCH -> "Plateforme d'information citoyenne"
                                AppLanguage.ENGLISH -> "Civic Geospatial Intelligence"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = RadarTextMuted
                        )
                    }
                }

                // Right: Search, Language Switcher, Alerts & Profile
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.End
                ) {
                    // Search Bar / Expandable input
                    if (isSearchExpanded) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    text = when (language) {
                                        AppLanguage.ARABIC -> "ابحث عن ولاية أو حدث..."
                                        AppLanguage.FRENCH -> "Rechercher wilaya, événement..."
                                        AppLanguage.ENGLISH -> "Search wilaya, event..."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RadarTextMuted
                                )
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = RadarTextPrimary),
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Search,
                                    contentDescription = "Search",
                                    tint = RadarTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            trailingIcon = {
                                IconButton(
                                    onClick = {
                                        if (searchQuery.isNotEmpty()) {
                                            onSearchChange("")
                                        } else {
                                            isSearchExpanded = false
                                            focusManager.clearFocus()
                                        }
                                    },
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Close",
                                        tint = RadarTextMuted,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            },
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = RadarSurfaceElevated,
                                unfocusedContainerColor = RadarSurfaceElevated,
                                focusedBorderColor = RadarTextSecondary,
                                unfocusedBorderColor = RadarSurfaceBorder
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .widthIn(min = 170.dp, max = 260.dp)
                                .height(38.dp)
                        )
                    } else {
                        IconButton(
                            onClick = { isSearchExpanded = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Search,
                                contentDescription = "Search",
                                tint = RadarTextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(2.dp))

                    // Language Selector
                    Box {
                        Surface(
                            onClick = { isLangMenuOpen = true },
                            shape = RoundedCornerShape(8.dp),
                            color = RadarSurfaceElevated,
                            border = BorderStroke(1.dp, RadarSurfaceBorderSubtle),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            ) {
                                Text(
                                    text = language.displayName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = RadarTextSecondary
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = isLangMenuOpen,
                            onDismissRequest = { isLangMenuOpen = false },
                            modifier = Modifier.background(RadarSurfaceElevated)
                        ) {
                            AppLanguage.values().forEach { lang ->
                                DropdownMenuItem(
                                    text = {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                lang.displayName,
                                                color = if (language == lang) Color.White else RadarTextPrimary,
                                                fontWeight = if (language == lang) FontWeight.Bold else FontWeight.Normal
                                            )
                                            if (language == lang) {
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    },
                                    onClick = {
                                        onLanguageChange(lang)
                                        isLangMenuOpen = false
                                    }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    // Alerts Notification Button
                    IconButton(
                        onClick = { onOpenSheet(ActiveSheet.NOTIFICATIONS) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadNotifsCount > 0) {
                                    Badge(
                                        containerColor = EventFireColor,
                                        contentColor = Color.White
                                    ) {
                                        Text("$unreadNotifsCount", fontSize = 8.sp)
                                    }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Outlined.Notifications,
                                contentDescription = "Notifications",
                                tint = RadarTextSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    // Profile Button
                    IconButton(
                        onClick = { onOpenSheet(ActiveSheet.PROFILE) },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Person,
                            contentDescription = "Profile",
                            tint = RadarTextSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }

        // Subtle Prototype Banner
        AnimatedVisibility(visible = !isDemoBannerDismissed) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 4.dp, end = 4.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(RadarSurface.copy(alpha = 0.85f))
                    .border(0.6.dp, RadarSurfaceBorderSubtle, RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "DEMO",
                        fontSize = 8.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = RadarTextMuted,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(RadarSurfaceBorderSubtle)
                            .padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "بيانات تجريبية ميدانية للتوضيح"
                            AppLanguage.FRENCH -> "Données de simulation démonstratives"
                            AppLanguage.ENGLISH -> "Simulated demonstration data"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                        color = RadarTextMuted
                    )
                }

                IconButton(
                    onClick = onDismissDemoBanner,
                    modifier = Modifier.size(18.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Dismiss",
                        tint = RadarTextMuted,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
        }
    }
}
