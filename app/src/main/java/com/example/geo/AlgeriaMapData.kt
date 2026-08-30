package com.example.geo

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import com.example.map.MapTileManager
import com.example.model.Wilaya

object AlgeriaMapData {

    // Projection boundaries for Algeria and surrounding region
    const val MIN_LAT = 18.2
    const val MAX_LAT = 37.8
    const val MIN_LNG = -9.2
    const val MAX_LNG = 12.8

    // Center of Algeria (approx Ghardaïa / El Meniaa latitude balance)
    const val DEFAULT_CENTER_LAT = 29.5
    const val DEFAULT_CENTER_LNG = 3.0
    const val DEFAULT_ZOOM = 5.3f
    const val MIN_ZOOM = 4.2f
    const val MAX_ZOOM = 18.5f

    // Mathematical coordinate projection from Lat/Lng to normalized canvas space [0..1]
    fun projectLat(lat: Double): Float {
        val clampedLat = lat.coerceIn(MIN_LAT, MAX_LAT)
        return ((MAX_LAT - clampedLat) / (MAX_LAT - MIN_LAT)).toFloat()
    }

    fun projectLng(lng: Double): Float {
        val clampedLng = lng.coerceIn(MIN_LNG, MAX_LNG)
        return ((clampedLng - MIN_LNG) / (MAX_LNG - MIN_LNG)).toFloat()
    }

    /**
     * Standard Web Mercator screen projection (EPSG:3857)
     * Aligns 1:1 with real satellite and cartographic map tiles.
     */
    fun projectToScreen(
        lat: Double,
        lng: Double,
        canvasSize: Size,
        zoom: Float,
        centerLat: Double = DEFAULT_CENTER_LAT,
        centerLng: Double = DEFAULT_CENTER_LNG
    ): Offset {
        val (targetWorldX, targetWorldY) = MapTileManager.latLngToWorld(lat, lng, zoom)
        val (centerWorldX, centerWorldY) = MapTileManager.latLngToWorld(centerLat, centerLng, zoom)

        val screenX = (canvasSize.width / 2f) + (targetWorldX - centerWorldX).toFloat()
        val screenY = (canvasSize.height / 2f) + (targetWorldY - centerWorldY).toFloat()

        return Offset(screenX, screenY)
    }

    /**
     * Legacy signature support for canvasSize, zoom, panOffset
     */
    fun projectToScreen(
        lat: Double,
        lng: Double,
        canvasSize: Size,
        zoom: Float,
        panOffset: Offset
    ): Offset {
        val baseScreen = projectToScreen(lat, lng, canvasSize, zoom, DEFAULT_CENTER_LAT, DEFAULT_CENTER_LNG)
        return baseScreen + panOffset
    }

    fun screenToGeo(
        screenOffset: Offset,
        canvasSize: Size,
        zoom: Float,
        centerLat: Double,
        centerLng: Double
    ): Pair<Double, Double> {
        val (centerWorldX, centerWorldY) = MapTileManager.latLngToWorld(centerLat, centerLng, zoom)
        val targetWorldX = centerWorldX + (screenOffset.x - canvasSize.width / 2f).toDouble()
        val targetWorldY = centerWorldY + (screenOffset.y - canvasSize.height / 2f).toDouble()

        return MapTileManager.worldToLatLng(targetWorldX, targetWorldY, zoom)
    }

    fun screenToGeo(
        screenOffset: Offset,
        canvasSize: Size,
        zoom: Float,
        panOffset: Offset
    ): Pair<Double, Double> {
        val adjustedScreen = screenOffset - panOffset
        return screenToGeo(adjustedScreen, canvasSize, zoom, DEFAULT_CENTER_LAT, DEFAULT_CENTER_LNG)
    }

    // High fidelity outline polygon of Algeria
    val algeriaOutlineCoordinates = listOf(
        // Mediterranean Coastline from West to East
        Pair(35.08, -2.21), // Marsa Ben M'hidi (Morocco border)
        Pair(35.25, -1.80), // Ghazaouet
        Pair(35.32, -1.45), // Beni Saf
        Pair(35.70, -0.64), // Oran / Cap Falcon
        Pair(35.85, -0.27), // Arzew
        Pair(35.95, 0.10),  // Mostaganem
        Pair(36.22, 0.70),  // Ténès
        Pair(36.59, 2.45),  // Tipaza / Chenoua
        Pair(36.75, 3.05),  // Algiers Bay
        Pair(36.91, 3.90),  // Cap Dellys / Boumerdès
        Pair(36.90, 4.40),  // Tigzirt / Azeffoun
        Pair(36.76, 5.08),  // Gulf of Béjaïa / Cap Carbon
        Pair(36.83, 5.76),  // Jijel / Cap Cavallo
        Pair(37.05, 6.45),  // Collo
        Pair(36.88, 6.90),  // Skikda
        Pair(36.90, 7.76),  // Annaba / Cap de Garde
        Pair(36.90, 8.44),  // El Kala
        Pair(36.95, 8.67),  // Tunisia border coast

        // Eastern Border with Tunisia
        Pair(36.50, 8.50),  // Souk Ahras border
        Pair(35.60, 8.40),  // Tébessa border
        Pair(34.30, 8.10),  // El Oued border / Chott El Gharsa
        Pair(33.80, 8.00),  // Hazoua / Taleb Larbi

        // Border with Libya
        Pair(32.00, 9.40),  // Ghadames tripoint
        Pair(30.20, 9.60),  // Debdeb
        Pair(27.80, 9.90),  // In Amenas border
        Pair(26.00, 9.95),  // Ghat / Djanet border
        Pair(24.50, 10.20), // Tassili border
        Pair(23.50, 11.99), // Libya / Niger tripoint

        // Southern Border with Niger
        Pair(21.80, 10.50),
        Pair(20.50, 8.50),
        Pair(19.57, 5.77),  // In Guezzam (Niger border)

        // Southern Border with Mali
        Pair(20.20, 3.50),  // Timiaouine
        Pair(21.33, 0.95),  // Bordj Badji Mokhtar
        Pair(22.80, -1.50),
        Pair(24.20, -3.80),
        Pair(25.00, -4.80), // Mali / Mauritania border

        // Western Border with Mauritania & Western Sahara
        Pair(26.00, -6.50),
        Pair(27.30, -8.67), // Tindouf tripoint (Mauritania/W.Sahara)
        Pair(27.67, -8.14), // Tindouf

        // Western Border with Morocco
        Pair(29.50, -6.00), // Hassi Beïda
        Pair(30.80, -3.50), // Tabelbala
        Pair(31.62, -2.22), // Béchar
        Pair(32.50, -1.80), // Beni Ounif
        Pair(33.26, -0.31), // Naâma border
        Pair(34.50, -1.80), // Maghnia border
        Pair(35.08, -2.21)  // Back to Marsa Ben M'hidi
    )

    // Major Highways Coordinates (Polylines for map rendering)
    val highwayRoutes = listOf(
        // East-West Highway (Autoroute A1)
        listOf(
            Pair(34.88, -1.31), // Tlemcen
            Pair(35.20, -0.63), // Sidi Bel Abbès
            Pair(35.39, 0.14),  // Mascara
            Pair(35.74, 0.55),  // Relizane
            Pair(36.16, 1.33),  // Chlef
            Pair(36.26, 1.97),  // Aïn Defla
            Pair(36.47, 2.83),  // Blida
            Pair(36.75, 3.05),  // Algiers
            Pair(36.76, 3.47),  // Boumerdès
            Pair(36.37, 3.90),  // Bouira
            Pair(36.07, 4.76),  // Bordj Bou Arréridj
            Pair(36.19, 5.41),  // Sétif
            Pair(36.45, 6.26),  // Mila
            Pair(36.36, 6.61),  // Constantine
            Pair(36.46, 7.43),  // Guelma
            Pair(36.90, 7.76),  // Annaba
            Pair(36.76, 8.31)   // El Tarf (Tunisia border)
        ),
        // Trans-Sahara Highway (RN1)
        listOf(
            Pair(36.75, 3.05), // Algiers
            Pair(36.47, 2.83), // Blida (Chiffa gorges)
            Pair(36.26, 2.75), // Médéa
            Pair(35.90, 2.85), // Berrouaghia
            Pair(34.67, 3.25), // Djelfa
            Pair(33.80, 2.87), // Laghouat
            Pair(32.48, 3.67), // Ghardaïa
            Pair(30.58, 2.88), // El Meniaa
            Pair(27.19, 2.46), // In Salah
            Pair(25.30, 3.50), // Arak Gorges
            Pair(22.78, 5.52), // Tamanrasset
            Pair(19.57, 5.77)  // In Guezzam
        ),
        // Coastal Highway (RN43 / RN24)
        listOf(
            Pair(36.75, 3.05), // Alger
            Pair(36.91, 3.90), // Dellys
            Pair(36.90, 4.40), // Azeffoun
            Pair(36.76, 5.08), // Béjaïa
            Pair(36.82, 5.76), // Jijel
            Pair(37.05, 6.45), // Collo
            Pair(36.87, 6.90), // Skikda
            Pair(36.90, 7.76)  // Annaba
        ),
        // Western Desert Route (RN6)
        listOf(
            Pair(35.69, -0.63), // Oran
            Pair(35.39, 0.14),  // Mascara
            Pair(34.83, 0.15),  // Saïda
            Pair(33.26, -0.31), // Naâma
            Pair(32.70, -0.58), // Aïn Séfra
            Pair(31.62, -2.22), // Béchar
            Pair(30.13, -2.17), // Béni Abbès
            Pair(27.87, -0.29), // Adrar
            Pair(21.33, 0.95)   // Bordj Badji Mokhtar
        ),
        // Eastern Route (RN3)
        listOf(
            Pair(36.87, 6.90), // Skikda
            Pair(36.36, 6.61), // Constantine
            Pair(35.55, 6.17), // Batna
            Pair(34.85, 5.73), // Biskra
            Pair(33.95, 5.92), // El M'Ghair
            Pair(33.10, 6.06), // Touggourt
            Pair(31.95, 5.33), // Ouargla
            Pair(31.65, 6.07), // Hassi Messaoud
            Pair(27.80, 9.90), // In Amenas
            Pair(26.50, 8.48), // Illizi
            Pair(24.55, 9.48)  // Djanet
        ),
        // Tindouf Link (RN50)
        listOf(
            Pair(31.62, -2.22), // Béchar
            Pair(29.80, -5.20), // Tabelbala junction
            Pair(27.67, -8.14)  // Tindouf
        )
    )

    // Relief lines representing the Atlas mountain ranges & Hoggar (for depth)
    val mountainRidges = listOf(
        // Tell Atlas (Djurdjura, Babors, Ouarsenis)
        listOf(Pair(36.4, 0.8), Pair(36.3, 1.8), Pair(36.5, 2.7), Pair(36.4, 3.8), Pair(36.6, 4.4), Pair(36.5, 5.3)),
        // Saharan Atlas (Ksour, Amour, Ouled Naïl)
        listOf(Pair(32.8, -0.6), Pair(33.5, 0.8), Pair(33.9, 2.1), Pair(34.5, 3.4), Pair(34.9, 4.8)),
        // Aurès Mountains
        listOf(Pair(35.2, 5.8), Pair(35.4, 6.3), Pair(35.5, 6.9), Pair(35.2, 7.5)),
        // Hoggar Massif (Tahat Peak region)
        listOf(Pair(23.3, 5.2), Pair(23.2, 5.5), Pair(23.0, 5.9), Pair(22.7, 6.2))
    )

    // Comprehensive list of Algeria's 58 Wilayas with coordinates & names
    val allWilayas = listOf(
        Wilaya(1, "أدرار", "Adrar", 27.87, -0.29, "South", listOf("أدرار", "تيمقطن", "رقان", "أولف")),
        Wilaya(2, "الشلف", "Chlef", 36.16, 1.33, "North", listOf("الشلف", "تنس", "بوقادير", "أولاد فارس")),
        Wilaya(3, "الأغواط", "Laghouat", 33.80, 2.87, "Hauts Plateaux", listOf("الأغواط", "أفلو", "قصر الحيران", "عين ماضي")),
        Wilaya(4, "أم البواقي", "Oum El Bouaghi", 35.87, 7.11, "East", listOf("أم البواقي", "عين البيضاء", "عين مليلة", "مسكيانة")),
        Wilaya(5, "باتنة", "Batna", 35.55, 6.17, "East", listOf("باتنة", "بريكة", "عين التوتة", "مروانة", "أريس")),
        Wilaya(6, "بجاية", "Béjaïa", 36.75, 5.08, "North", listOf("بجاية", "أقبو", "تيشي", "خراطة", "أميزور", "صدوق")),
        Wilaya(7, "بسكرة", "Biskra", 34.85, 5.73, "East", listOf("بسكرة", "طولقة", "سيدي عقبة", "زريبة الوادي")),
        Wilaya(8, "بشار", "Béchar", 31.62, -2.22, "South", listOf("بشار", "القنادسة", "تاغيت", "العبادلة")),
        Wilaya(9, "البليدة", "Blida", 36.47, 2.83, "North", listOf("البليدة", "بوفاريك", "العفرون", "الشفة", "موزاية")),
        Wilaya(10, "البويرة", "Bouira", 36.37, 3.90, "North", listOf("البويرة", "الأخضرية", "سور الغزلان", "عين بسام")),
        Wilaya(11, "تمنراست", "Tamanrasset", 22.78, 5.52, "South", listOf("تمنراست", "أبلسة", "عين أمقل", "إدلس")),
        Wilaya(12, "تبسة", "Tébessa", 35.40, 8.12, "East", listOf("تبسة", "بئر العاتر", "الشريعة", "الونزة")),
        Wilaya(13, "تلمسان", "Tlemcen", 34.88, -1.31, "West", listOf("تلمسان", "مغنية", "الغزوات", "سبدو", "شتوان")),
        Wilaya(14, "تيارت", "Tiaret", 35.37, 1.32, "Hauts Plateaux", listOf("تيارت", "السوقر", "فرندة", "مهدية")),
        Wilaya(15, "تيزي وزو", "Tizi Ouzou", 36.71, 4.04, "North", listOf("تيزي وزو", "عزازقة", "ذراع الميزان", "لاربعا ناث إيراثن", "تيقزيرت")),
        Wilaya(16, "الجزائر", "Alger", 36.75, 3.05, "North", listOf("باب الوادي", "حيدرة", "القبة", "الدار البيضاء", "زرالدة", "بئر مراد رايس")),
        Wilaya(17, "الجلفة", "Djelfa", 34.67, 3.25, "Hauts Plateaux", listOf("الجلفة", "عين وسارة", "مسعد", "حاسي بحبح")),
        Wilaya(18, "جيجل", "Jijel", 36.82, 5.76, "North", listOf("جيجل", "الطاهير", "زيامة منصورية", "الميلية", "العوانة")),
        Wilaya(19, "سطيف", "Sétif", 36.19, 5.41, "East", listOf("سطيف", "العلمة", "عين ولمان", "عين الكبيرة", "بوقاعة")),
        Wilaya(20, "سعيدة", "Saïda", 34.83, 0.15, "West", listOf("سعيدة", "يوب", "عين الحجر", "سيدي بوبكر")),
        Wilaya(21, "سكيكدة", "Skikda", 36.87, 6.90, "North", listOf("سكيكدة", "القل", "عزابة", "الحروش", "تمالوس")),
        Wilaya(22, "سيدي بلعباس", "Sidi Bel Abbès", 35.20, -0.63, "West", listOf("سيدي بلعباس", "تلاغ", "سفيزف", "ابن باديس")),
        Wilaya(23, "عنابة", "Annaba", 36.90, 7.76, "North", listOf("عنابة", "البوني", "سرايدي", "الحجار", "برحال")),
        Wilaya(24, "قالمة", "Guelma", 36.46, 7.43, "East", listOf("قالمة", "وادي الزناتي", "بوشقوف", "هيليوبوليس")),
        Wilaya(25, "قسنطينة", "Constantine", 36.36, 6.61, "East", listOf("قسنطينة", "الخروب", "علي منجلي", "حامة بوزيان", "زيغود يوسف")),
        Wilaya(26, "المدية", "Médéa", 36.26, 2.75, "North", listOf("المدية", "البرواقية", "قصر البخاري", "تابلاط")),
        Wilaya(27, "مستغانم", "Mostaganem", 35.93, 0.09, "West", listOf("مستغانم", "سيدي علي", "عين تادلس", "حاسي ماماش")),
        Wilaya(28, "المسيلة", "M'Sila", 35.70, 4.54, "Hauts Plateaux", listOf("المسيلة", "بوسعادة", "سيدي عيسى", "مقرة")),
        Wilaya(29, "معسكر", "Mascara", 35.39, 0.14, "West", listOf("معسكر", "سيق", "المحمدية", "تيغنيف")),
        Wilaya(30, "ورقلة", "Ouargla", 31.95, 5.33, "South", listOf("ورقلة", "حاسي مسعود", "الرويسات", "البرمة")),
        Wilaya(31, "وهران", "Oran", 35.69, -0.63, "West", listOf("وهران", "السانية", "بئر الجير", "عين الترك", "أرزيو")),
        Wilaya(32, "البيض", "El Bayadh", 33.68, 1.02, "Hauts Plateaux", listOf("البيض", "الأبيض سيدي الشيخ", "بوعلام")),
        Wilaya(33, "إليزي", "Illizi", 26.50, 8.48, "South", listOf("إليزي", "عين أميناس", "دبداب")),
        Wilaya(34, "برج بوعريريج", "Bordj Bou Arréridj", 36.07, 4.76, "Hauts Plateaux", listOf("برج بوعريريج", "رأس الوادي", "المنصورة")),
        Wilaya(35, "بومرداس", "Boumerdès", 36.76, 3.47, "North", listOf("بومرداس", "دلس", "يسر", "الثنية", "برج منايل")),
        Wilaya(36, "الطارف", "El Tarf", 36.76, 8.31, "North", listOf("الطارف", "القالة", "بوثلجة", "الذرعان")),
        Wilaya(37, "تندوف", "Tindouf", 27.67, -8.14, "South", listOf("تندوف", "أم العسل")),
        Wilaya(38, "تيسمسيلت", "Tissemsilt", 35.60, 1.81, "North", listOf("تيسمسيلت", "ثنية الحد", "برج بونعامة")),
        Wilaya(39, "الوادي", "El Oued", 33.36, 6.86, "South", listOf("الوادي", "قمار", "الدبيلة", "الرقيبة")),
        Wilaya(40, "خنشلة", "Khenchela", 35.43, 7.14, "East", listOf("خنشلة", "ششار", "قايس", "بوحمامة")),
        Wilaya(41, "سوق أهراس", "Souk Ahras", 36.28, 7.95, "East", listOf("سوق أهراس", "سدراتة", "مداوروش", "تاورة")),
        Wilaya(42, "تيبازة", "Tipaza", 36.59, 2.44, "North", listOf("تيبازة", "شرشال", "القليعة", "حجوط", "الداموس")),
        Wilaya(43, "ميلة", "Mila", 36.45, 6.26, "East", listOf("ميلة", "شلغوم العيد", "تاجنانت", "فرجيوة")),
        Wilaya(44, "عين الدفلى", "Aïn Defla", 36.26, 1.97, "North", listOf("عين الدفلى", "خميس مليانة", "العطاف", "مليانة")),
        Wilaya(45, "النعامة", "Naâma", 33.26, -0.31, "Hauts Plateaux", listOf("النعامة", "المشرية", "عين الصفراء", "مكمن بن عمار")),
        Wilaya(46, "عين تموشنت", "Aïn Témouchent", 35.30, -1.14, "West", listOf("عين تموشنت", "بني صاف", "حمام بوحجر")),
        Wilaya(47, "غرداية", "Ghardaïa", 32.48, 3.67, "South", listOf("غرداية", "بني يزقن", "القرارة", "بريان", "متليلي")),
        Wilaya(48, "غليزان", "Relizane", 35.74, 0.55, "West", listOf("غليزان", "وادي ارهيو", "مازونة", "زمورة")),
        Wilaya(49, "تيميمون", "Timimoun", 29.26, 0.23, "South", listOf("تيميمون", "أوقروت", "شروين")),
        Wilaya(50, "برج باجي مختار", "Bordj Badji Mokhtar", 21.33, 0.95, "South", listOf("برج باجي مختار", "تيمياوين")),
        Wilaya(51, "أولاد جلال", "Ouled Djellal", 34.43, 5.06, "Hauts Plateaux", listOf("أولاد جلال", "سيدي خالد", "رأس الميعاد")),
        Wilaya(52, "بني عباس", "Béni Abbès", 30.13, -2.17, "South", listOf("بني عباس", "كرزاز", "إقلي")),
        Wilaya(53, "عين صالح", "In Salah", 27.19, 2.46, "South", listOf("عين صالح", "فقارة الزاوية", "إينغر")),
        Wilaya(54, "عين قزام", "In Guezzam", 19.57, 5.77, "South", listOf("عين قزام", "تين زواتين")),
        Wilaya(55, "تقرت", "Touggourt", 33.10, 6.06, "South", listOf("تقرت", "الطيبات", "تماسين", "المقارين")),
        Wilaya(56, "جانت", "Djanet", 24.55, 9.48, "South", listOf("جانت", "برج الحواس")),
        Wilaya(57, "المغير", "El M'Ghair", 33.95, 5.92, "South", listOf("المغير", "جامعة", "المرارة")),
        Wilaya(58, "المنيعة", "El Meniaa", 30.58, 2.88, "South", listOf("المنيعة", "حاسي القارة"))
    )

    fun findWilayaByCode(code: Int): Wilaya? = allWilayas.firstOrNull { it.code == code }
    fun findWilayaByName(query: String): Wilaya? {
        val q = query.trim().lowercase()
        return allWilayas.firstOrNull {
            it.nameAr.contains(q, ignoreCase = true) ||
            it.nameFr.contains(q, ignoreCase = true) ||
            it.code.toString() == q
        }
    }
}
