package com.example.model

import androidx.compose.ui.graphics.Color

enum class EventType(
    val icon: String,
    val titleAr: String,
    val titleFr: String,
    val titleEn: String,
    val color: Color
) {
    FIRE("🔥", "حرائق غابات", "Feux de forêt", "Forest Fires", Color(0xFFFF4D30)),
    FLOOD("🌊", "فيضانات وتراكم مياه", "Inondations", "Floods", Color(0xFF2196F3)),
    WEATHER("🌧️", "طقس قاسي ورياح", "Météo sévère", "Severe Weather", Color(0xFF60A5FA)),
    ROAD("🚧", "غلق أشغال وطرقات", "Fermetures de routes", "Road Closures", Color(0xFFFB8C00)),
    ACCIDENT("🚗", "حوادث مرور", "Accidents de la route", "Traffic Accidents", Color(0xFFE53935)),
    WATER("💧", "انقطاع مياه الشرب", "Coupures d'eau", "Water Outages", Color(0xFF00ACC1)),
    ELECTRICITY("⚡", "انقطاع التيار الكهربائي", "Coupures d'électricité", "Power Outages", Color(0xFF8E24AA)),
    FUEL("⛽", "أزمة الوقود والمحطات", "Carburant & stations", "Fuel Availability", Color(0xFFD81B60)),
    PRODUCT("🛒", "ندرة السلع الأساسية", "Disponibilité produits", "Product Shortages", Color(0xFF2E7D32)),
    PRICE("💰", "تجاوز الأسعار والمضاربة", "Anomalies de prix", "Price Surges", Color(0xFFFFB300)),
    INFRASTRUCTURE("🏚️", "تدهور البنية التحتية", "Infrastructures", "Infrastructure", Color(0xFF78909C)),
    OTHER("⚠️", "حوادث وبلاغات أخرى", "Autres incidents", "Other Incidents", Color(0xFF94A3B8));

    fun getLocalizedTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
    }
}

enum class EventStatus(
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    val color: Color
) {
    NEW("جديد", "Nouveau", "New", Color(0xFF0A84FF)),
    INVESTIGATING("قيد التحقق", "En vérification", "Investigating", Color(0xFFFF9F0A)),
    MULTIPLE_REPORTS("بلاغات متتالية", "Signalements multiples", "Multiple Reports", Color(0xFFFFD60A)),
    HIGH_CONFIDENCE("موثوقية عالية", "Haute confiance", "High Confidence", Color(0xFF30D158)),
    CONFIRMED("مؤكد رسميًا", "Confirmé", "Confirmed", Color(0xFF32D74B)),
    RESOLVED("تم حل المشكل", "Résolu", "Resolved", Color(0xFF8E8E93));

    fun getLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

enum class Severity(
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    val color: Color
) {
    LOW("منخفض", "Faible", "Low", Color(0xFF30D158)),
    MEDIUM("متوسط", "Moyen", "Medium", Color(0xFFFFD60A)),
    HIGH("مرتفع", "Élevé", "High", Color(0xFFFF9F0A)),
    CRITICAL("حرج / طارئ", "Critique", "Critical", Color(0xFFFF453A));

    fun getLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

enum class TimeFilter(
    val labelAr: String,
    val labelFr: String,
    val labelEn: String,
    val maxHours: Int
) {
    LAST_HOUR("آخر ساعة", "Dernière heure", "Last Hour", 1),
    LAST_6_HOURS("آخر 6 ساعات", "Dernières 6h", "Last 6 Hours", 6),
    TODAY("اليوم (24 ساعة)", "Aujourd'hui (24h)", "Today (24h)", 24),
    LAST_7_DAYS("آخر 7 أيام", "Derniers 7 jours", "Last 7 Days", 168),
    ALL_TIME("الكل", "Tout", "All", 10000);

    fun getLabel(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> labelAr
        AppLanguage.FRENCH -> labelFr
        AppLanguage.ENGLISH -> labelEn
    }
}

enum class AppLanguage(val code: String, val displayName: String, val isRtl: Boolean) {
    ARABIC("ar", "العربية", true),
    FRENCH("fr", "Français", false),
    ENGLISH("en", "English", false)
}

data class RadarEvent(
    val id: String,
    val type: EventType,
    val titleAr: String,
    val titleFr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionFr: String,
    val descriptionEn: String,
    val latitude: Double,
    val longitude: Double,
    val wilayaCode: Int,
    val wilayaNameAr: String,
    val wilayaNameFr: String,
    val communeAr: String,
    val communeFr: String,
    val createdAtHoursAgo: Double,
    val status: EventStatus,
    val confidence: Int, // 0 to 100
    val severity: Severity,
    val reportCount: Int,
    val imageCount: Int,
    val sourceCount: Int,
    val isSensitivePrivacy: Boolean = false,
    val reports: List<CitizenReport> = emptyList(),
    val timeline: List<EventTimelineItem> = emptyList()
) {
    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
    }

    fun getDescription(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.FRENCH -> descriptionFr
        AppLanguage.ENGLISH -> descriptionEn
    }

    fun getWilayaName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> wilayaNameAr
        else -> wilayaNameFr
    }

    fun getCommune(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> communeAr
        else -> communeFr
    }
}

data class CitizenReport(
    val id: String,
    val eventId: String,
    val username: String,
    val isVerifiedContributor: Boolean,
    val timestampTextAr: String,
    val timestampTextFr: String,
    val timestampTextEn: String,
    val locationDescription: String,
    val contentAr: String,
    val contentFr: String,
    val contentEn: String,
    val imagePlaceholder: String? = null,
    val statusAr: String = "تم التحقق من البلاغ",
    val statusFr: String = "Signalement validé",
    val statusEn: String = "Report verified",
    val upvotes: Int = 12
) {
    fun getContent(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> contentAr
        AppLanguage.FRENCH -> contentFr
        AppLanguage.ENGLISH -> contentEn
    }

    fun getTimestamp(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> timestampTextAr
        AppLanguage.FRENCH -> timestampTextFr
        AppLanguage.ENGLISH -> timestampTextEn
    }

    fun getStatus(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> statusAr
        AppLanguage.FRENCH -> statusFr
        AppLanguage.ENGLISH -> statusEn
    }
}

data class EventTimelineItem(
    val id: String,
    val time: String,
    val titleAr: String,
    val titleFr: String,
    val titleEn: String,
    val descriptionAr: String,
    val descriptionFr: String,
    val descriptionEn: String,
    val icon: String,
    val isKeyMilestone: Boolean = false
) {
    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
    }

    fun getDescription(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> descriptionAr
        AppLanguage.FRENCH -> descriptionFr
        AppLanguage.ENGLISH -> descriptionEn
    }
}

data class Wilaya(
    val code: Int,
    val nameAr: String,
    val nameFr: String,
    val centerLat: Double,
    val centerLng: Double,
    val region: String,
    val defaultCommunes: List<String> = emptyList()
) {
    fun getName(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> nameAr
        else -> nameFr
    }
}

data class CivicNotification(
    val id: String,
    val titleAr: String,
    val titleFr: String,
    val titleEn: String,
    val messageAr: String,
    val messageFr: String,
    val messageEn: String,
    val timeAgoAr: String,
    val timeAgoFr: String,
    val timeAgoEn: String,
    val eventType: EventType,
    val relatedEventId: String? = null,
    val isUnread: Boolean = true
) {
    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
    }

    fun getMessage(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> messageAr
        AppLanguage.FRENCH -> messageFr
        AppLanguage.ENGLISH -> messageEn
    }

    fun getTimeAgo(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> timeAgoAr
        AppLanguage.FRENCH -> timeAgoFr
        AppLanguage.ENGLISH -> timeAgoEn
    }
}

data class UserProfile(
    val username: String = "@dzobserver",
    val titleAr: String = "مراقب مواطني معتمد",
    val titleFr: String = "Observateur Citoyen Vérifié",
    val titleEn: String = "Verified Citizen Observer",
    val reliabilityScore: Int = 82, // /100
    val totalReports: Int = 47,
    val validatedReports: Int = 39,
    val rejectedReports: Int = 3,
    val wilaya: String = "الجزائر العاصمة (Alger)",
    val joinDate: String = "مارس 2024"
) {
    fun getTitle(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> titleAr
        AppLanguage.FRENCH -> titleFr
        AppLanguage.ENGLISH -> titleEn
    }
}

data class EventCluster(
    val clusterId: String,
    val latitude: Double,
    val longitude: Double,
    val dominantType: EventType,
    val events: List<RadarEvent>,
    val totalReports: Int
)
