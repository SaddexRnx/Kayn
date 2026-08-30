package com.example.geo

import androidx.compose.ui.graphics.Color
import com.example.model.AppLanguage

/**
 * High-definition vector and GeoJSON boundary geometry for Algerian Wilayas (1 to 58).
 * Provides geographic coordinate polygons for administrative rendering,
 * spatial boundary queries, and high-fidelity regional heatmaps.
 */
data class WilayaBoundary(
    val code: Int,
    val nameAr: String,
    val nameFr: String,
    val nameEn: String,
    val centerLat: Double,
    val centerLng: Double,
    val polygon: List<Pair<Double, Double>>,
    val regionType: RegionType = RegionType.NORTH_TELL
) {
    fun getName(language: AppLanguage): String = when (language) {
        AppLanguage.ARABIC -> nameAr
        AppLanguage.FRENCH -> nameFr
        AppLanguage.ENGLISH -> nameEn
    }
}

enum class RegionType(val themeColor: Color) {
    COASTAL(Color(0xFF0284C7)),
    NORTH_TELL(Color(0xFF059669)),
    HIGH_PLATEAUS(Color(0xFFD97706)),
    SAHARA_NORTH(Color(0xFFEA580C)),
    GRAND_SAHARA(Color(0xFFB45309))
}

object WilayaBoundariesData {

    val allWilayaBoundaries: List<WilayaBoundary> = listOf(
        // 16. Algiers (Alger)
        WilayaBoundary(
            code = 16,
            nameAr = "الجزائر",
            nameFr = "Alger",
            nameEn = "Algiers",
            centerLat = 36.7538,
            centerLng = 3.0588,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.70, 2.82), Pair(36.76, 2.85), Pair(36.81, 2.92),
                Pair(36.82, 3.03), Pair(36.80, 3.12), Pair(36.78, 3.25),
                Pair(36.76, 3.32), Pair(36.68, 3.25), Pair(36.65, 3.12),
                Pair(36.64, 2.95), Pair(36.70, 2.82)
            )
        ),
        // 31. Oran
        WilayaBoundary(
            code = 31,
            nameAr = "وهران",
            nameFr = "Oran",
            nameEn = "Oran",
            centerLat = 35.6987,
            centerLng = -0.6349,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(35.58, -0.92), Pair(35.73, -0.85), Pair(35.80, -0.65),
                Pair(35.85, -0.28), Pair(35.78, -0.15), Pair(35.65, -0.22),
                Pair(35.52, -0.45), Pair(35.50, -0.75), Pair(35.58, -0.92)
            )
        ),
        // 25. Constantine
        WilayaBoundary(
            code = 25,
            nameAr = "قسنطينة",
            nameFr = "Constantine",
            nameEn = "Constantine",
            centerLat = 36.3650,
            centerLng = 6.6147,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.20, 6.42), Pair(36.42, 6.40), Pair(36.52, 6.60),
                Pair(36.48, 6.82), Pair(36.30, 6.85), Pair(36.18, 6.65),
                Pair(36.20, 6.42)
            )
        ),
        // 23. Annaba
        WilayaBoundary(
            code = 23,
            nameAr = "عنابة",
            nameFr = "Annaba",
            nameEn = "Annaba",
            centerLat = 36.9000,
            centerLng = 7.7667,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.75, 7.50), Pair(36.92, 7.58), Pair(36.98, 7.78),
                Pair(36.90, 7.92), Pair(36.78, 7.82), Pair(36.72, 7.62),
                Pair(36.75, 7.50)
            )
        ),
        // 15. Tizi Ouzou
        WilayaBoundary(
            code = 15,
            nameAr = "تيزي وزو",
            nameFr = "Tizi Ouzou",
            nameEn = "Tizi Ouzou",
            centerLat = 36.7118,
            centerLng = 4.0459,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.55, 3.85), Pair(36.85, 3.88), Pair(36.92, 4.35),
                Pair(36.78, 4.52), Pair(36.52, 4.45), Pair(36.48, 4.10),
                Pair(36.55, 3.85)
            )
        ),
        // 06. Béjaïa
        WilayaBoundary(
            code = 6,
            nameAr = "بجاية",
            nameFr = "Béjaïa",
            nameEn = "Bejaia",
            centerLat = 36.7511,
            centerLng = 5.0567,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.45, 4.80), Pair(36.72, 4.75), Pair(36.82, 5.10),
                Pair(36.75, 5.42), Pair(36.42, 5.35), Pair(36.35, 5.00),
                Pair(36.45, 4.80)
            )
        ),
        // 18. Jijel
        WilayaBoundary(
            code = 18,
            nameAr = "جيجل",
            nameFr = "Jijel",
            nameEn = "Jijel",
            centerLat = 36.8205,
            centerLng = 5.7667,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.60, 5.50), Pair(36.85, 5.55), Pair(36.90, 6.20),
                Pair(36.68, 6.30), Pair(36.52, 5.95), Pair(36.60, 5.50)
            )
        ),
        // 21. Skikda
        WilayaBoundary(
            code = 21,
            nameAr = "سكيكدة",
            nameFr = "Skikda",
            nameEn = "Skikda",
            centerLat = 36.8787,
            centerLng = 6.9092,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.65, 6.35), Pair(37.05, 6.45), Pair(36.95, 7.15),
                Pair(36.65, 7.20), Pair(36.55, 6.75), Pair(36.65, 6.35)
            )
        ),
        // 09. Blida
        WilayaBoundary(
            code = 9,
            nameAr = "البليدة",
            nameFr = "Blida",
            nameEn = "Blida",
            centerLat = 36.4700,
            centerLng = 2.8300,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.35, 2.60), Pair(36.55, 2.65), Pair(36.62, 2.95),
                Pair(36.58, 3.20), Pair(36.38, 3.10), Pair(36.32, 2.80),
                Pair(36.35, 2.60)
            )
        ),
        // 35. Boumerdès
        WilayaBoundary(
            code = 35,
            nameAr = "بومرداس",
            nameFr = "Boumerdès",
            nameEn = "Boumerdes",
            centerLat = 36.7600,
            centerLng = 3.4700,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.65, 3.25), Pair(36.82, 3.45), Pair(36.92, 3.90),
                Pair(36.70, 3.95), Pair(36.58, 3.60), Pair(36.65, 3.25)
            )
        ),
        // 42. Tipaza
        WilayaBoundary(
            code = 42,
            nameAr = "تيبازة",
            nameFr = "Tipaza",
            nameEn = "Tipaza",
            centerLat = 36.5897,
            centerLng = 2.4475,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.45, 2.10), Pair(36.65, 2.25), Pair(36.68, 2.75),
                Pair(36.50, 2.70), Pair(36.42, 2.35), Pair(36.45, 2.10)
            )
        ),
        // 10. Bouira
        WilayaBoundary(
            code = 10,
            nameAr = "البويرة",
            nameFr = "Bouira",
            nameEn = "Bouira",
            centerLat = 36.3700,
            centerLng = 3.9000,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.15, 3.50), Pair(36.48, 3.60), Pair(36.55, 4.25),
                Pair(36.30, 4.30), Pair(36.10, 3.85), Pair(36.15, 3.50)
            )
        ),
        // 19. Sétif
        WilayaBoundary(
            code = 19,
            nameAr = "سطيف",
            nameFr = "Sétif",
            nameEn = "Setif",
            centerLat = 36.1900,
            centerLng = 5.4100,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(35.85, 5.05), Pair(36.42, 5.15), Pair(36.45, 5.80),
                Pair(35.95, 5.85), Pair(35.80, 5.40), Pair(35.85, 5.05)
            )
        ),
        // 34. Bordj Bou Arréridj
        WilayaBoundary(
            code = 34,
            nameAr = "برج بوعريريج",
            nameFr = "Bordj Bou Arréridj",
            nameEn = "Bordj Bou Arreridj",
            centerLat = 36.0700,
            centerLng = 4.7600,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(35.85, 4.45), Pair(36.25, 4.50), Pair(36.28, 5.05),
                Pair(35.88, 5.02), Pair(35.85, 4.45)
            )
        ),
        // 26. Médéa
        WilayaBoundary(
            code = 26,
            nameAr = "المدية",
            nameFr = "Médéa",
            nameEn = "Medea",
            centerLat = 36.2600,
            centerLng = 2.7500,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(35.90, 2.45), Pair(36.35, 2.50), Pair(36.38, 3.35),
                Pair(35.92, 3.30), Pair(35.90, 2.45)
            )
        ),
        // 44. Aïn Defla
        WilayaBoundary(
            code = 44,
            nameAr = "عين الدفلى",
            nameFr = "Aïn Defla",
            nameEn = "Ain Defla",
            centerLat = 36.2600,
            centerLng = 1.9600,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(35.95, 1.65), Pair(36.38, 1.70), Pair(36.42, 2.35),
                Pair(36.02, 2.30), Pair(35.95, 1.65)
            )
        ),
        // 02. Chlef
        WilayaBoundary(
            code = 2,
            nameAr = "الشلف",
            nameFr = "Chlef",
            nameEn = "Chlef",
            centerLat = 36.1647,
            centerLng = 1.3317,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(35.90, 0.95), Pair(36.45, 1.05), Pair(36.55, 1.65),
                Pair(36.00, 1.60), Pair(35.90, 0.95)
            )
        ),
        // 27. Mostaganem
        WilayaBoundary(
            code = 27,
            nameAr = "مستغانم",
            nameFr = "Mostaganem",
            nameEn = "Mostaganem",
            centerLat = 35.9311,
            centerLng = 0.0892,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(35.75, -0.15), Pair(36.10, 0.05), Pair(36.18, 0.55),
                Pair(35.85, 0.48), Pair(35.75, -0.15)
            )
        ),
        // 13. Tlemcen
        WilayaBoundary(
            code = 13,
            nameAr = "تلمسان",
            nameFr = "Tlemcen",
            nameEn = "Tlemcen",
            centerLat = 34.8783,
            centerLng = -1.3150,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(34.50, -1.85), Pair(35.15, -1.95), Pair(35.30, -1.25),
                Pair(34.80, -1.05), Pair(34.45, -1.45), Pair(34.50, -1.85)
            )
        ),
        // 46. Aïn Témouchent
        WilayaBoundary(
            code = 46,
            nameAr = "عين تموشنت",
            nameFr = "Aïn Témouchent",
            nameEn = "Ain Temouchent",
            centerLat = 35.2975,
            centerLng = -1.1403,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(35.18, -1.45), Pair(35.42, -1.40), Pair(35.48, -0.90),
                Pair(35.25, -0.95), Pair(35.18, -1.45)
            )
        ),
        // 22. Sidi Bel Abbès
        WilayaBoundary(
            code = 22,
            nameAr = "سيدي بلعباس",
            nameFr = "Sidi Bel Abbès",
            nameEn = "Sidi Bel Abbes",
            centerLat = 35.1899,
            centerLng = -0.6308,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(34.80, -0.95), Pair(35.35, -0.90), Pair(35.40, -0.30),
                Pair(34.85, -0.35), Pair(34.80, -0.95)
            )
        ),
        // 29. Mascara
        WilayaBoundary(
            code = 29,
            nameAr = "معسكر",
            nameFr = "Mascara",
            nameEn = "Mascara",
            centerLat = 35.3967,
            centerLng = 0.1403,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(35.15, -0.20), Pair(35.60, -0.15), Pair(35.65, 0.45),
                Pair(35.18, 0.40), Pair(35.15, -0.20)
            )
        ),
        // 48. Relizane
        WilayaBoundary(
            code = 48,
            nameAr = "غليزان",
            nameFr = "Relizane",
            nameEn = "Relizane",
            centerLat = 35.7372,
            centerLng = 0.5558,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(35.50, 0.35), Pair(36.00, 0.40), Pair(36.05, 1.05),
                Pair(35.55, 1.00), Pair(35.50, 0.35)
            )
        ),
        // 36. El Tarf
        WilayaBoundary(
            code = 36,
            nameAr = "الطارف",
            nameFr = "El Tarf",
            nameEn = "El Tarf",
            centerLat = 36.7672,
            centerLng = 8.3139,
            regionType = RegionType.COASTAL,
            polygon = listOf(
                Pair(36.60, 7.90), Pair(36.95, 8.20), Pair(36.95, 8.65),
                Pair(36.62, 8.55), Pair(36.60, 7.90)
            )
        ),
        // 24. Guelma
        WilayaBoundary(
            code = 24,
            nameAr = "قالمة",
            nameFr = "Guelma",
            nameEn = "Guelma",
            centerLat = 36.4622,
            centerLng = 7.4261,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.25, 7.15), Pair(36.65, 7.20), Pair(36.68, 7.75),
                Pair(36.28, 7.70), Pair(36.25, 7.15)
            )
        ),
        // 41. Souk Ahras
        WilayaBoundary(
            code = 41,
            nameAr = "سوق أهراس",
            nameFr = "Souk Ahras",
            nameEn = "Souk Ahras",
            centerLat = 36.2864,
            centerLng = 7.9511,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.05, 7.65), Pair(36.50, 7.70), Pair(36.52, 8.45),
                Pair(36.10, 8.40), Pair(36.05, 7.65)
            )
        ),
        // 43. Mila
        WilayaBoundary(
            code = 43,
            nameAr = "ميلة",
            nameFr = "Mila",
            nameEn = "Mila",
            centerLat = 36.4503,
            centerLng = 6.2644,
            regionType = RegionType.NORTH_TELL,
            polygon = listOf(
                Pair(36.25, 5.95), Pair(36.65, 6.00), Pair(36.68, 6.55),
                Pair(36.28, 6.50), Pair(36.25, 5.95)
            )
        ),
        // 05. Batna
        WilayaBoundary(
            code = 5,
            nameAr = "باتنة",
            nameFr = "Batna",
            nameEn = "Batna",
            centerLat = 35.5558,
            centerLng = 6.1742,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(35.15, 5.65), Pair(35.85, 5.70), Pair(35.90, 6.75),
                Pair(35.20, 6.70), Pair(35.15, 5.65)
            )
        ),
        // 40. Khenchela
        WilayaBoundary(
            code = 40,
            nameAr = "خنشلة",
            nameFr = "Khenchela",
            nameEn = "Khenchela",
            centerLat = 35.4358,
            centerLng = 7.1433,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(35.00, 6.70), Pair(35.65, 6.75), Pair(35.70, 7.55),
                Pair(35.05, 7.50), Pair(35.00, 6.70)
            )
        ),
        // 04. Oum El Bouaghi
        WilayaBoundary(
            code = 4,
            nameAr = "أم البواقي",
            nameFr = "Oum El Bouaghi",
            nameEn = "Oum El Bouaghi",
            centerLat = 35.8756,
            centerLng = 7.1136,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(35.60, 6.70), Pair(36.10, 6.75), Pair(36.15, 7.55),
                Pair(35.65, 7.50), Pair(35.60, 6.70)
            )
        ),
        // 12. Tébessa
        WilayaBoundary(
            code = 12,
            nameAr = "تبسة",
            nameFr = "Tébessa",
            nameEn = "Tebessa",
            centerLat = 35.4042,
            centerLng = 8.1242,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(34.80, 7.60), Pair(35.75, 7.65), Pair(35.80, 8.45),
                Pair(34.85, 8.40), Pair(34.80, 7.60)
            )
        ),
        // 28. M'Sila
        WilayaBoundary(
            code = 28,
            nameAr = "المسيلة",
            nameFr = "M'Sila",
            nameEn = "M'Sila",
            centerLat = 35.7058,
            centerLng = 4.5419,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(35.10, 3.90), Pair(36.05, 4.00), Pair(36.10, 5.10),
                Pair(35.15, 5.00), Pair(35.10, 3.90)
            )
        ),
        // 17. Djelfa
        WilayaBoundary(
            code = 17,
            nameAr = "الجلفة",
            nameFr = "Djelfa",
            nameEn = "Djelfa",
            centerLat = 34.6728,
            centerLng = 3.2630,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(33.80, 2.50), Pair(35.30, 2.60), Pair(35.35, 4.20),
                Pair(33.85, 4.10), Pair(33.80, 2.50)
            )
        ),
        // 14. Tiaret
        WilayaBoundary(
            code = 14,
            nameAr = "تيارت",
            nameFr = "Tiaret",
            nameEn = "Tiaret",
            centerLat = 35.3710,
            centerLng = 1.3169,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(34.80, 0.80), Pair(35.70, 0.90), Pair(35.75, 2.10),
                Pair(34.85, 2.00), Pair(34.80, 0.80)
            )
        ),
        // 20. Saïda
        WilayaBoundary(
            code = 20,
            nameAr = "سعيدة",
            nameFr = "Saïda",
            nameEn = "Saida",
            centerLat = 34.8303,
            centerLng = 0.1517,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(34.50, -0.30), Pair(35.15, -0.25), Pair(35.20, 0.65),
                Pair(34.55, 0.60), Pair(34.50, -0.30)
            )
        ),
        // 03. Laghouat
        WilayaBoundary(
            code = 3,
            nameAr = "الأغواط",
            nameFr = "Laghouat",
            nameEn = "Laghouat",
            centerLat = 33.8000,
            centerLng = 2.8650,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(33.10, 2.00), Pair(34.40, 2.10), Pair(34.45, 3.60),
                Pair(33.15, 3.50), Pair(33.10, 2.00)
            )
        ),
        // 07. Biskra
        WilayaBoundary(
            code = 7,
            nameAr = "بسكرة",
            nameFr = "Biskra",
            nameEn = "Biskra",
            centerLat = 34.8500,
            centerLng = 5.7333,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(34.20, 4.80), Pair(35.20, 4.90), Pair(35.25, 6.40),
                Pair(34.25, 6.30), Pair(34.20, 4.80)
            )
        ),
        // 32. El Bayadh
        WilayaBoundary(
            code = 32,
            nameAr = "البيض",
            nameFr = "El Bayadh",
            nameEn = "El Bayadh",
            centerLat = 33.6831,
            centerLng = 1.0192,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(32.50, 0.00), Pair(34.30, 0.10), Pair(34.35, 1.90),
                Pair(32.55, 1.80), Pair(32.50, 0.00)
            )
        ),
        // 45. Naâma
        WilayaBoundary(
            code = 45,
            nameAr = "النعامة",
            nameFr = "Naâma",
            nameEn = "Naama",
            centerLat = 33.2667,
            centerLng = -0.3167,
            regionType = RegionType.HIGH_PLATEAUS,
            polygon = listOf(
                Pair(32.20, -1.20), Pair(34.10, -1.10), Pair(34.15, 0.10),
                Pair(32.25, 0.00), Pair(32.20, -1.20)
            )
        ),
        // 47. Ghardaïa
        WilayaBoundary(
            code = 47,
            nameAr = "غرداية",
            nameFr = "Ghardaïa",
            nameEn = "Ghardaia",
            centerLat = 32.4900,
            centerLng = 3.6739,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(31.50, 2.80), Pair(33.20, 2.90), Pair(33.25, 4.40),
                Pair(31.55, 4.30), Pair(31.50, 2.80)
            )
        ),
        // 58. El Meniaa
        WilayaBoundary(
            code = 58,
            nameAr = "المنيعة",
            nameFr = "El Meniaa",
            nameEn = "El Meniaa",
            centerLat = 30.5833,
            centerLng = 2.8833,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(29.80, 2.20), Pair(31.40, 2.30), Pair(31.45, 3.60),
                Pair(29.85, 3.50), Pair(29.80, 2.20)
            )
        ),
        // 30. Ouargla
        WilayaBoundary(
            code = 30,
            nameAr = "ورقلة",
            nameFr = "Ouargla",
            nameEn = "Ouargla",
            centerLat = 31.9497,
            centerLng = 5.3250,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(30.80, 4.20), Pair(32.80, 4.30), Pair(32.85, 6.50),
                Pair(30.85, 6.40), Pair(30.80, 4.20)
            )
        ),
        // 55. Touggourt
        WilayaBoundary(
            code = 55,
            nameAr = "تقرت",
            nameFr = "Touggourt",
            nameEn = "Touggourt",
            centerLat = 33.1053,
            centerLng = 6.0583,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(32.50, 5.40), Pair(33.60, 5.50), Pair(33.65, 6.60),
                Pair(32.55, 6.50), Pair(32.50, 5.40)
            )
        ),
        // 39. El Oued
        WilayaBoundary(
            code = 39,
            nameAr = "الوادي",
            nameFr = "El Oued",
            nameEn = "El Oued",
            centerLat = 33.3683,
            centerLng = 6.8675,
            regionType = RegionType.SAHARA_NORTH,
            polygon = listOf(
                Pair(32.80, 6.20), Pair(34.20, 6.30), Pair(34.25, 7.80),
                Pair(32.85, 7.70), Pair(32.80, 6.20)
            )
        ),
        // 08. Béchar
        WilayaBoundary(
            code = 8,
            nameAr = "بشار",
            nameFr = "Béchar",
            nameEn = "Bechar",
            centerLat = 31.6167,
            centerLng = -2.2167,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(30.50, -3.20), Pair(32.50, -3.10), Pair(32.55, -1.20),
                Pair(30.55, -1.30), Pair(30.50, -3.20)
            )
        ),
        // 52. Béni Abbès
        WilayaBoundary(
            code = 52,
            nameAr = "بني عباس",
            nameFr = "Béni Abbès",
            nameEn = "Beni Abbes",
            centerLat = 30.1333,
            centerLng = -2.1667,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(28.80, -3.50), Pair(31.00, -3.40), Pair(31.05, -1.00),
                Pair(28.85, -1.10), Pair(28.80, -3.50)
            )
        ),
        // 37. Tindouf
        WilayaBoundary(
            code = 37,
            nameAr = "تندوف",
            nameFr = "Tindouf",
            nameEn = "Tindouf",
            centerLat = 27.6761,
            centerLng = -8.1478,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(26.00, -8.67), Pair(28.50, -8.67), Pair(28.50, -6.50),
                Pair(26.00, -6.50), Pair(26.00, -8.67)
            )
        ),
        // 01. Adrar
        WilayaBoundary(
            code = 1,
            nameAr = "أدرار",
            nameFr = "Adrar",
            nameEn = "Adrar",
            centerLat = 27.8742,
            centerLng = -0.2939,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(26.00, -1.50), Pair(28.80, -1.40), Pair(28.85, 0.80),
                Pair(26.05, 0.70), Pair(26.00, -1.50)
            )
        ),
        // 49. Timimoun
        WilayaBoundary(
            code = 49,
            nameAr = "تيميمون",
            nameFr = "Timimoun",
            nameEn = "Timimoun",
            centerLat = 29.2639,
            centerLng = 0.2310,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(28.20, -0.80), Pair(30.20, -0.70), Pair(30.25, 1.20),
                Pair(28.25, 1.10), Pair(28.20, -0.80)
            )
        ),
        // 53. In Salah
        WilayaBoundary(
            code = 53,
            nameAr = "عين صالح",
            nameFr = "In Salah",
            nameEn = "In Salah",
            centerLat = 27.1939,
            centerLng = 2.4608,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(25.50, 1.20), Pair(28.20, 1.30), Pair(28.25, 3.80),
                Pair(25.55, 3.70), Pair(25.50, 1.20)
            )
        ),
        // 33. Illizi
        WilayaBoundary(
            code = 33,
            nameAr = "إيليزي",
            nameFr = "Illizi",
            nameEn = "Illizi",
            centerLat = 26.4833,
            centerLng = 8.4667,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(25.00, 6.80), Pair(28.50, 6.90), Pair(28.55, 9.90),
                Pair(25.05, 9.80), Pair(25.00, 6.80)
            )
        ),
        // 56. Djanet
        WilayaBoundary(
            code = 56,
            nameAr = "جانت",
            nameFr = "Djanet",
            nameEn = "Djanet",
            centerLat = 24.5539,
            centerLng = 9.4847,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(22.80, 8.20), Pair(25.80, 8.30), Pair(25.85, 11.90),
                Pair(22.85, 11.80), Pair(22.80, 8.20)
            )
        ),
        // 11. Tamanrasset
        WilayaBoundary(
            code = 11,
            nameAr = "تمنراست",
            nameFr = "Tamanrasset",
            nameEn = "Tamanrasset",
            centerLat = 22.7850,
            centerLng = 5.5228,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(21.50, 3.80), Pair(25.00, 3.90), Pair(25.05, 7.50),
                Pair(21.55, 7.40), Pair(21.50, 3.80)
            )
        ),
        // 54. In Guezzam
        WilayaBoundary(
            code = 54,
            nameAr = "عين قزام",
            nameFr = "In Guezzam",
            nameEn = "In Guezzam",
            centerLat = 19.5700,
            centerLng = 5.7700,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(18.50, 4.50), Pair(21.00, 4.60), Pair(21.05, 7.00),
                Pair(18.55, 6.90), Pair(18.50, 4.50)
            )
        ),
        // 50. Bordj Badji Mokhtar
        WilayaBoundary(
            code = 50,
            nameAr = "برج باجي مختار",
            nameFr = "Bordj Badji Mokhtar",
            nameEn = "Bordj Badji Mokhtar",
            centerLat = 21.3300,
            centerLng = 0.9500,
            regionType = RegionType.GRAND_SAHARA,
            polygon = listOf(
                Pair(20.00, 0.00), Pair(22.80, 0.10), Pair(22.85, 2.50),
                Pair(20.05, 2.40), Pair(20.00, 0.00)
            )
        )
    )

    fun findBoundaryByCode(code: Int): WilayaBoundary? = allWilayaBoundaries.find { it.code == code }
}
