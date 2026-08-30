package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.geo.AlgeriaMapData
import com.example.model.*
import com.example.ui.theme.*

@Composable
fun QuickCategoryFilterBar(
    selectedCategories: Set<EventType>,
    language: AppLanguage,
    onToggleCategory: (EventType) -> Unit,
    onOpenAllFilters: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        // Filter Settings Button (Opens full sheet)
        Surface(
            onClick = onOpenAllFilters,
            shape = RoundedCornerShape(14.dp),
            color = if (selectedCategories.isNotEmpty()) RadarSurfaceElevated else RadarSurfaceElevated.copy(alpha = 0.9f),
            border = BorderStroke(1.dp, if (selectedCategories.isNotEmpty()) RadarTextPrimary else RadarSurfaceBorder),
            modifier = Modifier
                .height(34.dp)
                .padding(end = 6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 10.dp)
            ) {
                Icon(
                    Icons.Default.Tune,
                    contentDescription = "Filters",
                    tint = if (selectedCategories.isNotEmpty()) RadarTextPrimary else RadarTextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                if (selectedCategories.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${selectedCategories.size}",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = RadarTextPrimary
                    )
                }
            }
        }

        // Horizontal Category Chips
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(EventType.values()) { type ->
                val isSelected = selectedCategories.contains(type)

                Surface(
                    onClick = { onToggleCategory(type) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) type.color.copy(alpha = 0.25f) else RadarSurfaceElevated.copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (isSelected) type.color else RadarSurfaceBorderSubtle
                    ),
                    modifier = Modifier.height(34.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp)
                    ) {
                        Text(
                            text = type.icon,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = type.getLocalizedTitle(language),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (isSelected) RadarTextPrimary else RadarTextSecondary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullFiltersBottomSheet(
    selectedCategories: Set<EventType>,
    selectedStatus: EventStatus?,
    selectedSeverity: Severity?,
    selectedTimeFilter: TimeFilter,
    selectedWilayaCode: Int?,
    language: AppLanguage,
    onToggleCategory: (EventType) -> Unit,
    onSetStatus: (EventStatus?) -> Unit,
    onSetSeverity: (Severity?) -> Unit,
    onSetTimeFilter: (TimeFilter) -> Unit,
    onSetWilaya: (Int?) -> Unit,
    onClearAll: () -> Unit,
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
            // Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.FilterList,
                        contentDescription = null,
                        tint = RadarGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "تصفية الخريطة المتقدمة"
                            AppLanguage.FRENCH -> "Filtres avancés"
                            AppLanguage.ENGLISH -> "Advanced Map Filters"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = RadarTextPrimary
                    )
                }

                TextButton(onClick = onClearAll) {
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "إعادة تعيين الكل"
                            AppLanguage.FRENCH -> "Tout effacer"
                            AppLanguage.ENGLISH -> "Reset All"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = RadarOrangeAlert
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 1. Categories Multi-Select Grid
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "تصنيفات الأحداث"
                    AppLanguage.FRENCH -> "Catégories d'incidents"
                    AppLanguage.ENGLISH -> "Incident Categories"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = RadarCyan
            )
            Spacer(modifier = Modifier.height(8.dp))

            // 2-column chip wrap
            val categories = EventType.values().toList()
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                categories.chunked(2).forEach { rowItems ->
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        rowItems.forEach { type ->
                            val isSelected = selectedCategories.contains(type)
                            Surface(
                                onClick = { onToggleCategory(type) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) type.color.copy(alpha = 0.22f) else RadarSurfaceCard,
                                border = BorderStroke(
                                    1.dp,
                                    if (isSelected) type.color else RadarSurfaceBorderSubtle
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp)
                                ) {
                                    Text(type.icon, fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = type.getLocalizedTitle(language),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = if (isSelected) RadarTextPrimary else RadarTextSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 2. Severity Filter
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "مستوى الخطورة"
                    AppLanguage.FRENCH -> "Niveau de gravité"
                    AppLanguage.ENGLISH -> "Severity Level"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = RadarCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // All Option
                FilterChip(
                    selected = (selectedSeverity == null),
                    onClick = { onSetSeverity(null) },
                    label = { Text(when (language) { AppLanguage.ARABIC -> "الكل"; else -> "All" }) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RadarGreen.copy(alpha = 0.25f),
                        selectedLabelColor = RadarGreen
                    )
                )

                Severity.values().forEach { sev ->
                    FilterChip(
                        selected = (selectedSeverity == sev),
                        onClick = { onSetSeverity(if (selectedSeverity == sev) null else sev) },
                        label = { Text(sev.getLabel(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = sev.color.copy(alpha = 0.25f),
                            selectedLabelColor = sev.color
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 3. Time Filter
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "النطاق الزمني"
                    AppLanguage.FRENCH -> "Période"
                    AppLanguage.ENGLISH -> "Time Period"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = RadarCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(TimeFilter.values()) { time ->
                    FilterChip(
                        selected = (selectedTimeFilter == time),
                        onClick = { onSetTimeFilter(time) },
                        label = { Text(time.getLabel(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RadarGreen.copy(alpha = 0.25f),
                            selectedLabelColor = RadarGreen
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 4. Status Filter
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "حالة البلاغ"
                    AppLanguage.FRENCH -> "Statut"
                    AppLanguage.ENGLISH -> "Status"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = RadarCyan
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(
                        selected = (selectedStatus == null),
                        onClick = { onSetStatus(null) },
                        label = { Text(when (language) { AppLanguage.ARABIC -> "جميع الحالات"; else -> "All Statuses" }) }
                    )
                }
                items(EventStatus.values()) { st ->
                    FilterChip(
                        selected = (selectedStatus == st),
                        onClick = { onSetStatus(if (selectedStatus == st) null else st) },
                        label = { Text(st.getLabel(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = st.color.copy(alpha = 0.25f),
                            selectedLabelColor = st.color
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Done Button
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "تطبيق وتحديث الخريطة"
                        AppLanguage.FRENCH -> "Appliquer et actualiser"
                        AppLanguage.ENGLISH -> "Apply Filters"
                    },
                    fontWeight = FontWeight.Bold,
                    color = Color.Black
                )
            }
        }
    }
}
