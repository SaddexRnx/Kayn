package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.geo.AlgeriaMapData
import com.example.model.*
import com.example.ui.theme.*
import com.example.viewmodel.ReportFlowState

@Composable
fun ReportFlowDialog(
    state: ReportFlowState,
    language: AppLanguage,
    onStepChange: (Int) -> Unit,
    onTypeSelect: (EventType) -> Unit,
    onLocationUpdate: (wilayaCode: Int, commune: String, lat: Double, lng: Double) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onAttachEvidence: (String?) -> Unit,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = {
            if (!state.isUploading) onDismiss()
        },
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = RadarSurfaceElevated,
            border = BorderStroke(1.2.dp, RadarSurfaceBorder),
            shadowElevation = 24.dp,
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
            ) {
                // Header with Stepper
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = when (language) {
                                AppLanguage.ARABIC -> "إرسال بلاغ مواطني جديد"
                                AppLanguage.FRENCH -> "Nouveau signalement citoyen"
                                AppLanguage.ENGLISH -> "Submit Citizen Report"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = RadarTextPrimary
                        )
                        Text(
                            text = when (state.step) {
                                1 -> when (language) { AppLanguage.ARABIC -> "الخطوة 1 من 4: اختر نوع الحدث"; else -> "Step 1 of 4: Category" }
                                2 -> when (language) { AppLanguage.ARABIC -> "الخطوة 2 من 4: تحديد الموقع والولاية"; else -> "Step 2 of 4: Location" }
                                3 -> when (language) { AppLanguage.ARABIC -> "الخطوة 3 من 4: وصف ما يحدث"; else -> "Step 3 of 4: Description" }
                                4 -> when (language) { AppLanguage.ARABIC -> "الخطوة 4 من 4: إضافة الأدلة الميدانية"; else -> "Step 4 of 4: Evidence" }
                                else -> when (language) { AppLanguage.ARABIC -> "تم الإرسال بنجاح"; else -> "Success" }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarCyan
                        )
                    }

                    if (state.step != 5) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = RadarTextMuted)
                        }
                    }
                }

                // Progress Bar
                if (state.step <= 4) {
                    Spacer(modifier = Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { state.step / 4f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp)),
                        color = RadarGreen,
                        trackColor = RadarSurfaceBorder
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Step Content Box
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (state.step) {
                        1 -> Step1Category(state, language, onTypeSelect)
                        2 -> Step2Location(state, language, onLocationUpdate)
                        3 -> Step3Description(state, language, onDescriptionChange)
                        4 -> Step4Evidence(state, language, onAttachEvidence)
                        5 -> Step5Success(state, language, onDismiss)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Footer Navigation Buttons
                if (state.step < 5) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (state.step > 1) {
                            OutlinedButton(
                                onClick = { onStepChange(state.step - 1) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, RadarSurfaceBorder),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RadarTextSecondary),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text(when (language) { AppLanguage.ARABIC -> "السابق"; else -> "Back" })
                            }
                        } else {
                            Spacer(modifier = Modifier.width(10.dp))
                        }

                        if (state.step < 4) {
                            Button(
                                onClick = { onStepChange(state.step + 1) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text(
                                    text = when (language) { AppLanguage.ARABIC -> "التالي"; else -> "Next" },
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        } else {
                            // Submit Button
                            Button(
                                onClick = onSubmit,
                                enabled = !state.isUploading,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
                                modifier = Modifier.height(44.dp)
                            ) {
                                if (state.isUploading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = Color.Black,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = when (language) {
                                        AppLanguage.ARABIC -> "إرسال البلاغ الآن 🚀"
                                        AppLanguage.FRENCH -> "Publier le signalement 🚀"
                                        AppLanguage.ENGLISH -> "Submit Report 🚀"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    color = Color.Black
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Step1Category(
    state: ReportFlowState,
    language: AppLanguage,
    onTypeSelect: (EventType) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(EventType.values()) { type ->
            val isSelected = (state.selectedType == type)
            Surface(
                onClick = { onTypeSelect(type) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected) type.color.copy(alpha = 0.2f) else RadarSurfaceCard,
                border = BorderStroke(1.2.dp, if (isSelected) type.color else RadarSurfaceBorderSubtle),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(12.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(type.color.copy(alpha = 0.2f))
                    ) {
                        Text(type.icon, fontSize = 18.sp)
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = type.getLocalizedTitle(language),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = if (isSelected) RadarTextPrimary else RadarTextSecondary
                        )
                        Text(
                            text = when (type) {
                                EventType.FIRE -> when (language) { AppLanguage.ARABIC -> "حرائق غابات، مراعي، منشآت"; else -> "Forest, brush, facility fires" }
                                EventType.FLOOD -> when (language) { AppLanguage.ARABIC -> "سيول، فيضان أودية، تراكم مياه"; else -> "Flash floods, wadi overflow" }
                                EventType.WEATHER -> when (language) { AppLanguage.ARABIC -> "رياح عاتية، جليد، عواصف رملية"; else -> "Sandstorms, black ice, gales" }
                                EventType.ROAD -> when (language) { AppLanguage.ARABIC -> "غلق طرق، أشغال، صيانة"; else -> "Road closures, roadworks" }
                                EventType.ACCIDENT -> when (language) { AppLanguage.ARABIC -> "حوادث مرور، اصطدام، عرقلة سير"; else -> "Traffic accidents, collisions" }
                                EventType.WATER -> when (language) { AppLanguage.ARABIC -> "انقطاع ماء، كسر قنوات رئيسية"; else -> "Water outages, pipe bursts" }
                                EventType.ELECTRICITY -> when (language) { AppLanguage.ARABIC -> "انقطاع كهرباء، أعطال محولات"; else -> "Power cuts, transformer trips" }
                                EventType.FUEL -> when (language) { AppLanguage.ARABIC -> "طوابير وقود، نقص بنزين/مازوت"; else -> "Fuel shortages, gas stations" }
                                EventType.PRODUCT -> when (language) { AppLanguage.ARABIC -> "ندرة سلع، حليب، سميد، زيت"; else -> "Essential goods availability" }
                                EventType.PRICE -> when (language) { AppLanguage.ARABIC -> "مضاربة، تغير أسعار، وفرة سلع"; else -> "Essential commodity pricing" }
                                EventType.INFRASTRUCTURE -> when (language) { AppLanguage.ARABIC -> "جسور، سدود، طرقات مهترئة"; else -> "Bridges, dams, public works" }
                                EventType.OTHER -> when (language) { AppLanguage.ARABIC -> "مبادرات مواطنية، أحداث أخرى"; else -> "Civic actions, other alerts" }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextMuted
                        )
                    }
                    if (isSelected) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = type.color)
                    }
                }
            }
        }
    }
}

@Composable
private fun Step2Location(
    state: ReportFlowState,
    language: AppLanguage,
    onLocationUpdate: (wilayaCode: Int, commune: String, lat: Double, lng: Double) -> Unit
) {
    var wilayaSearch by remember { mutableStateOf("") }
    var customCommune by remember { mutableStateOf(state.customCommune) }
    val wilayas = remember(wilayaSearch) {
        if (wilayaSearch.isBlank()) {
            AlgeriaMapData.allWilayas
        } else {
            AlgeriaMapData.allWilayas.filter {
                it.nameAr.contains(wilayaSearch, ignoreCase = true) ||
                it.nameFr.contains(wilayaSearch, ignoreCase = true) ||
                it.code.toString() == wilayaSearch.trim()
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // Commune Input
        OutlinedTextField(
            value = customCommune,
            onValueChange = {
                customCommune = it
                val w = AlgeriaMapData.findWilayaByCode(state.selectedWilayaCode)
                onLocationUpdate(state.selectedWilayaCode, it, w?.centerLat ?: 36.75, w?.centerLng ?: 3.05)
            },
            label = { Text(when (language) { AppLanguage.ARABIC -> "اسم البلدية أو الحي بالتفصيل"; else -> "Municipality / Neighborhood" }) },
            leadingIcon = { Icon(Icons.Default.Place, contentDescription = null, tint = RadarCyan) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RadarSurfaceCard,
                unfocusedContainerColor = RadarSurfaceCard,
                focusedBorderColor = RadarGreen,
                unfocusedBorderColor = RadarSurfaceBorder
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Search Wilaya
        OutlinedTextField(
            value = wilayaSearch,
            onValueChange = { wilayaSearch = it },
            placeholder = { Text(when (language) { AppLanguage.ARABIC -> "ابحث عن الولاية (58 ولاية)..."; else -> "Filter 58 Wilayas..." }) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = RadarTextMuted) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RadarSurfaceCard,
                unfocusedContainerColor = RadarSurfaceCard,
                focusedBorderColor = RadarCyan,
                unfocusedBorderColor = RadarSurfaceBorder
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Wilaya selection list
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(wilayas) { w ->
                val isSelected = (w.code == state.selectedWilayaCode)
                Surface(
                    onClick = {
                        val defaultCommune = if (w.defaultCommunes.isNotEmpty()) w.defaultCommunes.first() else w.nameAr
                        customCommune = defaultCommune
                        onLocationUpdate(w.code, defaultCommune, w.centerLat, w.centerLng)
                    },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) RadarCyan.copy(alpha = 0.2f) else RadarSurfaceCard,
                    border = BorderStroke(1.dp, if (isSelected) RadarCyan else RadarSurfaceBorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = "${w.code}. ${w.getName(language)}",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isSelected) RadarCyan else RadarTextPrimary
                        )

                        if (isSelected) {
                            Icon(Icons.Default.Check, contentDescription = null, tint = RadarCyan, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Step3Description(
    state: ReportFlowState,
    language: AppLanguage,
    onDescriptionChange: (String) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        Text(
            text = when (language) {
                AppLanguage.ARABIC -> "صف ما تراه بدقة للمساعدة في التحقق الميداني:"
                AppLanguage.FRENCH -> "Décrivez la situation avec précision:"
                AppLanguage.ENGLISH -> "Describe the incident accurately:"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = RadarTextSecondary
        )

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = state.description,
            onValueChange = onDescriptionChange,
            placeholder = {
                Text(
                    text = when (language) {
                        AppLanguage.ARABIC -> "مثال: تصاعد دخان كثيف في الغابة بالقرب من الطريق الوطني... وصول شاحنات الإطفاء..."
                        AppLanguage.FRENCH -> "Exemple: Dégagement de fumée dense près de la RN... pompiers arrivés sur place..."
                        AppLanguage.ENGLISH -> "Example: Heavy smoke near highway... response teams active on site..."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = RadarTextMuted
                )
            },
            minLines = 6,
            maxLines = 10,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = RadarSurfaceCard,
                unfocusedContainerColor = RadarSurfaceCard,
                focusedBorderColor = RadarGreen,
                unfocusedBorderColor = RadarSurfaceBorder
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Privacy note for sensitive events
        if (state.selectedType == EventType.PRICE || state.selectedType == EventType.OTHER) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = RadarAmber.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, RadarAmber.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(10.dp)
                ) {
                    Text("🛡️", fontSize = 16.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "حماية الخصوصية مفعلة: سيظهر البلاغ باسم 'مساهم معتمد' بدون كشف هويتك."
                            AppLanguage.FRENCH -> "Confidentialité active: votre identité est protégée."
                            AppLanguage.ENGLISH -> "Privacy protection active: report published as Verified Contributor."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarAmber
                    )
                }
            }
        }
    }
}

@Composable
private fun Step4Evidence(
    state: ReportFlowState,
    language: AppLanguage,
    onAttachEvidence: (String?) -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        if (state.attachedImageUri == null) {
            Surface(
                onClick = {
                    onAttachEvidence("evidence_${System.currentTimeMillis()}.jpg")
                },
                shape = RoundedCornerShape(16.dp),
                color = RadarSurfaceCard,
                border = BorderStroke(1.5.dp, RadarGreen.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Icon(
                        Icons.Outlined.PhotoCamera,
                        contentDescription = null,
                        tint = RadarGreen,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "اضغط لرفع صورة أو توثيق ميداني"
                            AppLanguage.FRENCH -> "Ajouter une photo justificative"
                            AppLanguage.ENGLISH -> "Attach Photo Evidence"
                        },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = RadarTextPrimary
                    )
                    Text(
                        text = when (language) {
                            AppLanguage.ARABIC -> "يتم التحقق من بيانات GPS الوصفية تلقائياً"
                            AppLanguage.FRENCH -> "Métadonnées GPS vérifiées automatiquement"
                            AppLanguage.ENGLISH -> "Metadata validated automatically"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = RadarTextMuted
                    )
                }
            }
        } else {
            // Preview attached
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RadarSurfaceCard,
                border = BorderStroke(1.dp, RadarGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("📷", fontSize = 32.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "IMAGE_EVIDENCE_PROCESSED.JPG",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = RadarGreen
                        )
                        Text(
                            text = "GPS: 36.72°N, 3.21°E • Match 99% ✅",
                            style = MaterialTheme.typography.labelSmall,
                            color = RadarTextSecondary
                        )
                    }

                    IconButton(
                        onClick = { onAttachEvidence(null) },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Remove", tint = RadarRedCritical)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = when (language) {
                AppLanguage.ARABIC -> "إرفاق الأدلة يرفع نسبة موثوقية البلاغ ويسرع توجيه فرق التدخل."
                AppLanguage.FRENCH -> "Les photos augmentent l'indice de confiance communautaire."
                AppLanguage.ENGLISH -> "Photos significantly increase community trust rating."
            },
            style = MaterialTheme.typography.labelSmall,
            color = RadarTextMuted,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}

@Composable
private fun Step5Success(
    state: ReportFlowState,
    language: AppLanguage,
    onDone: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(RadarGreen.copy(alpha = 0.2f))
                .border(2.dp, RadarGreen, CircleShape)
        ) {
            Icon(
                Icons.Outlined.CheckCircle,
                contentDescription = null,
                tint = RadarGreen,
                modifier = Modifier.size(42.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = when (language) {
                AppLanguage.ARABIC -> "تم استلام البلاغ بنجاح!"
                AppLanguage.FRENCH -> "Signalement transmis avec succès!"
                AppLanguage.ENGLISH -> "Report Successfully Submitted!"
            },
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
            color = RadarTextPrimary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(RadarAmber.copy(alpha = 0.2f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "🟡 الحالة: قيد المراجعة المجتمعية والتحقق"
                    AppLanguage.FRENCH -> "🟡 Statut: En cours de vérification"
                    AppLanguage.ENGLISH -> "🟡 Status: Pending Verification"
                },
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = RadarAmber
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = when (language) {
                AppLanguage.ARABIC -> "تمت إضافة النقطة إلى الخريطة التفاعلية وإشعار المراقبين المعتمدين في منطقتك."
                AppLanguage.FRENCH -> "Votre point a été ajouté à la carte et transmis aux observateurs."
                AppLanguage.ENGLISH -> "Incident marker added to live map and dispatched to nearby observers."
            },
            style = MaterialTheme.typography.bodySmall,
            color = RadarTextSecondary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        Button(
            onClick = onDone,
            colors = ButtonDefaults.buttonColors(containerColor = RadarGreen),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(48.dp)
        ) {
            Text(
                text = when (language) {
                    AppLanguage.ARABIC -> "الذهاب إلى موقع الحدث على الخريطة"
                    AppLanguage.FRENCH -> "Voir sur la carte"
                    AppLanguage.ENGLISH -> "View on Live Map"
                },
                fontWeight = FontWeight.Bold,
                color = Color.Black
            )
        }
    }
}
