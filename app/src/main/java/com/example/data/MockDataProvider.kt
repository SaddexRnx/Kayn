package com.example.data

import com.example.geo.AlgeriaMapData
import com.example.model.*
import kotlin.random.Random

object MockDataProvider {

    val initialEvents: List<RadarEvent> by lazy {
        generateEvents()
    }

    val initialNotifications: List<CivicNotification> = listOf(
        CivicNotification(
            id = "notif_1",
            titleAr = "تنبيه حريق نشط: غابات أكبو",
            titleFr = "Alerte Incendie: Forêt d'Akbou",
            titleEn = "Active Fire Alert: Akbou Forest",
            messageAr = "ارتفاع عدد البلاغات في بجاية إلى 27 بلاغًا خلال الـ 30 دقيقة الأخيرة.",
            messageFr = "Augmentation des signalements à Béjaïa (27 rapports récents).",
            messageEn = "Spike in citizen reports in Béjaïa (27 recent reports).",
            timeAgoAr = "منذ 4 دقائق",
            timeAgoFr = "Il y a 4 min",
            timeAgoEn = "4 min ago",
            eventType = EventType.FIRE,
            relatedEventId = "evt_bejaia_fire_1"
        ),
        CivicNotification(
            id = "notif_2",
            titleAr = "إغلاق مروري مؤقت: الطريق السيار شرق-غرب",
            titleFr = "Fermeture temporaire: Autoroute Est-Ouest",
            titleEn = "Temporary Closure: East-West Highway",
            messageAr = "أشغال وصيانة عاجلة على مستوى محول الدار البيضاء (الجزائر).",
            messageFr = "Travaux d'urgence au niveau de l'échangeur Dar El Beïda.",
            messageEn = "Emergency roadworks near Dar El Beïda interchange.",
            timeAgoAr = "منذ 18 دقيقة",
            timeAgoFr = "Il y a 18 min",
            timeAgoEn = "18 min ago",
            eventType = EventType.ROAD,
            relatedEventId = "evt_alger_road_1"
        ),
        CivicNotification(
            id = "notif_3",
            titleAr = "تنبيه تقلبات جوية: كورنيش جيجل",
            titleFr = "Vigilance Météo: Corniche de Jijel",
            titleEn = "Weather Alert: Jijel Corniche",
            messageAr = "تساقط أمطار رعدية غزيرة وارتفاع منسوب المياه قرب زيامة منصورية.",
            messageFr = "Fortes pluies orageuses et montée des eaux près de Ziama.",
            messageEn = "Heavy thunderstorms and road water accumulation near Ziama.",
            timeAgoAr = "منذ 45 دقيقة",
            timeAgoFr = "Il y a 45 min",
            timeAgoEn = "45 min ago",
            eventType = EventType.FLOOD,
            relatedEventId = "evt_jijel_flood_1"
        ),
        CivicNotification(
            id = "notif_4",
            titleAr = "استئناف التوزيع: انقطاع الماء بوهران",
            titleFr = "Rétablissement d'eau: Oran Ouest",
            titleEn = "Water Supply Resumed: West Oran",
            messageAr = "انتهاء أشغال الصيانة في محطة تحلية المياه بالمرسى الكبير.",
            messageFr = "Fin des travaux de maintenance à Mers El Kébir.",
            messageEn = "Maintenance completed at Mers El Kébir desalination unit.",
            timeAgoAr = "منذ ساعة",
            timeAgoFr = "Il y a 1h",
            timeAgoEn = "1 hour ago",
            eventType = EventType.WATER,
            relatedEventId = "evt_oran_water_1"
        ),
        CivicNotification(
            id = "notif_5",
            titleAr = "عاصفة رملية: الطريق الوطني رقم 1 (تمنراست)",
            titleFr = "Tempête de sable: RN1 Tamanrasset",
            titleEn = "Sandstorm Advisory: Trans-Sahara RN1",
            messageAr = "رؤية منخفضة جداً قرب عين أمقل، ينصح بتوخي الحذر وتخفيف السرعة.",
            messageFr = "Visibilité très réduite près d'In M'guel. Prudence recommandée.",
            messageEn = "Low visibility near In M'guel. Exercise caution.",
            timeAgoAr = "منذ ساعتين",
            timeAgoFr = "Il y a 2h",
            timeAgoEn = "2 hours ago",
            eventType = EventType.WEATHER,
            relatedEventId = "evt_tam_sandstorm_1"
        )
    )

    val userProfile = UserProfile(
        username = "@dzobserver",
        titleAr = "مراقب مواطني معتمد (رتبة 3)",
        titleFr = "Observateur Citoyen Vérifié (Rang 3)",
        titleEn = "Verified Citizen Observer (Rank 3)",
        reliabilityScore = 82,
        totalReports = 47,
        validatedReports = 39,
        rejectedReports = 3,
        wilaya = "الجزائر العاصمة (Alger)",
        joinDate = "مارس 2024"
    )

    private fun generateEvents(): List<RadarEvent> {
        val list = mutableListOf<RadarEvent>()

        // 1. BEJAIA FOREST FIRE (High Activity Showcase)
        list.add(
            RadarEvent(
                id = "evt_bejaia_fire_1",
                type = EventType.FIRE,
                titleAr = "حريق غابي نشط بأعالي تيشي وأكبو",
                titleFr = "Incendie de forêt sur les hauteurs de Tichy & Akbou",
                titleEn = "Active Forest Fire in Tichy & Akbou Heights",
                descriptionAr = "رصد أعمدة دخان كثيفة متصاعدة من الغابات الجبلية المجاورة للطريق الوطني رقم 9. تدخل فرق الحماية المدنية متواصل بمشاركة المواطنين لفتح مسالك العزل.",
                descriptionFr = "Dégagement de fumée dense observé dans les massifs boisés le long de la RN9. Les pompiers et les comités de village sont sur place pour circonscrire le feu.",
                descriptionEn = "Heavy smoke plumes detected from mountainous forested terrain near RN9. Civil protection teams and local volunteer brigades deployed on site.",
                latitude = 36.68,
                longitude = 5.16,
                wilayaCode = 6,
                wilayaNameAr = "بجاية",
                wilayaNameFr = "Béjaïa",
                communeAr = "تيشي / أقبو",
                communeFr = "Tichy / Akbou",
                createdAtHoursAgo = 0.6,
                status = EventStatus.INVESTIGATING,
                confidence = 88,
                severity = Severity.CRITICAL,
                reportCount = 34,
                imageCount = 16,
                sourceCount = 9,
                reports = generateReportsForEvent("evt_bejaia_fire_1", "بجاية - تيشي", 8, "أعمدة دخان واضحة من جهة الوادي والرياح تشتد", "Fumée visible depuis la route nationale"),
                timeline = listOf(
                    EventTimelineItem("t1", "14:10", "أول بلاغ من مواطن", "Premier signalement citoyen", "First citizen report", "تم إرسال إشعار أولي عبر تطبيق رادار ديزاد مع إحداثيات GPS.", "Rapport initial avec coordonnées GPS.", "Initial report with GPS coords.", "📍", true),
                    EventTimelineItem("t2", "14:18", "تجمع 6 بلاغات مؤكدة", "6 signalements concordants", "6 matching reports", "تطابق موقع الدخان من عدة مواطنين في تيشي وأقبو.", "Concordance des signalements locaux.", "Matching local citizen reports.", "👥", false),
                    EventTimelineItem("t3", "14:25", "رفع صور وفيديو للتحقق", "Photos et preuves ajoutées", "Photos uploaded", "إضافة 8 صور تظهر جبهة الحريق.", "Ajout de 8 photos sur le terrain.", "8 photos uploaded from ground.", "📷", false),
                    EventTimelineItem("t4", "14:38", "وصول شاحنات الإطفاء", "Arrivée de la Protection Civile", "Firefighters on site", "تمركز فرق التدخل السريع للحماية المدنية لحماية المنازل.", "Déploiement des camions de pompiers.", "Deployment of fire engines.", "🚒", true),
                    EventTimelineItem("t5", "14:52", "تحديث الوضع الميداني", "Dernier point de situation", "Latest update", "السيطرة الجزئية على الجناح الغربي وتأمين محور الطريق.", "Maîtrise partielle du flanc ouest.", "Partial containment achieved.", "✅", false)
                )
            )
        )

        // 2. ALGIERS HIGHWAY CLOSURE & ACCIDENT
        list.add(
            RadarEvent(
                id = "evt_alger_road_1",
                type = EventType.ROAD,
                titleAr = "ازدحام خانق وأشغال صيانة بالطريق السريع الدار البيضاء",
                titleFr = "Ralentissement majeur et travaux sur la rocade Dar El Beïda",
                titleEn = "Heavy Traffic & Roadworks on Dar El Beïda Highway",
                descriptionAr = "تباطؤ شديد في حركة السير باتجاه المطار والرويبة بسبب أشغال تزفيت طارئة وحادث سير شاحنة وزن ثقيل تم سحبها.",
                descriptionFr = "Trafic très dense en direction de l'aéroport suite à des travaux de réfection d'urgence et un incident matériel dégagé.",
                descriptionEn = "Severe traffic slowdown towards the airport due to emergency pavement resurfacing and a heavy vehicle incident.",
                latitude = 36.72,
                longitude = 3.21,
                wilayaCode = 16,
                wilayaNameAr = "الجزائر",
                wilayaNameFr = "Alger",
                communeAr = "الدار البيضاء",
                communeFr = "Dar El Beïda",
                createdAtHoursAgo = 1.2,
                status = EventStatus.HIGH_CONFIDENCE,
                confidence = 94,
                severity = Severity.HIGH,
                reportCount = 52,
                imageCount = 21,
                sourceCount = 14,
                reports = generateReportsForEvent("evt_alger_road_1", "الدار البيضاء - الطريق السريع", 10, "طابور السيارات متوقف منذ المحول، استعملوا طريق الحراش", "Bouchon à l'arrêt, privilégiez l'itinéraire par El Harrach"),
                timeline = listOf(
                    EventTimelineItem("t11", "13:30", "توقف حركة المرور", "Arrêt de circulation", "Traffic halt", "بلاغات متعددة من السائقين العالقين.", "Signalements de conducteurs bloqués.", "Multiple driver reports.", "🚗", false),
                    EventTimelineItem("t12", "13:45", "تدخل شرطة المرور", "Régulation policière", "Traffic police present", "بدء تحويل السير نحو المحاور الثانوية.", "Déviation vers les axes secondaires.", "Rerouting via secondary axes.", "👮", false),
                    EventTimelineItem("t13", "14:20", "فتح مسلكين إضافيين", "Ouverture de 2 voies", "2 lanes reopened", "انفراج تدريجي في حركة المرور.", "Fluidification progressive du trafic.", "Gradual traffic improvement.", "🟢", true)
                )
            )
        )

        // 3. JIJEL CORNICHE FLOOD & ROCKFALL
        list.add(
            RadarEvent(
                id = "evt_jijel_flood_1",
                type = EventType.FLOOD,
                titleAr = "ارتفاع منسوب المياه وتجمع الأمطار بكورنيش زيامة منصورية",
                titleFr = "Inondation et ruissellement sur la corniche de Ziama",
                titleEn = "Roadway Flooding on Jijel Coastal Corniche",
                descriptionAr = "تراكم كبير لمياه الأمطار الرعدية على الطريق الوطني رقم 43 الرابط بين جيجل وبجاية مع تساقط جزئي للحجارة من المنحدرات الصخرية.",
                descriptionFr = "Accumulation des eaux pluviales sur la RN43 côtière avec éboulements mineurs de rochers. Circulation au ralenti.",
                descriptionEn = "Heavy flash rain runoff and rock debris on coastal highway RN43 connecting Jijel and Béjaïa. Extreme caution advised.",
                latitude = 36.67,
                longitude = 5.48,
                wilayaCode = 18,
                wilayaNameAr = "جيجل",
                wilayaNameFr = "Jijel",
                communeAr = "زيامة منصورية",
                communeFr = "Ziama Mansouriah",
                createdAtHoursAgo = 2.1,
                status = EventStatus.INVESTIGATING,
                confidence = 82,
                severity = Severity.HIGH,
                reportCount = 19,
                imageCount = 9,
                sourceCount = 6,
                reports = generateReportsForEvent("evt_jijel_flood_1", "زيامة منصورية - كورنيش", 6, "الماء غامر أحد مسالك الطريق قرب الأنفاق", "L'eau monte sur la chaussée près des tunnels")
            )
        )

        // 4. ORAN WATER OUTAGE & DESALINATION MAINTENANCE
        list.add(
            RadarEvent(
                id = "evt_oran_water_1",
                type = EventType.WATER,
                titleAr = "انقطاع مبرمج للتزود بالماء الشروب ببلديات غرب وهران",
                titleFr = "Interruption programmée de distribution d'eau à Oran Ouest",
                titleEn = "Scheduled Water Outage in West Oran Municipalities",
                descriptionAr = "توقف التزويد بالمياه في بلديات المرسى الكبير، عين الترك وبوسفر بسبب أشغال صيانة طارئة بشبكة الضخ الرئيسية لمحطة التحلية.",
                descriptionFr = "Coupure temporaire d'eau potable touchant Mers El Kébir et Aïn El Turk pour travaux de maintenance préventive.",
                descriptionEn = "Temporary drinking water interruption affecting Ain El Turk and Mers El Kebir due to pumping station repairs.",
                latitude = 35.73,
                longitude = -0.71,
                wilayaCode = 31,
                wilayaNameAr = "وهران",
                wilayaNameFr = "Oran",
                communeAr = "المرسى الكبير / عين الترك",
                communeFr = "Mers El Kébir / Aïn El Turk",
                createdAtHoursAgo = 3.4,
                status = EventStatus.CONFIRMED,
                confidence = 96,
                severity = Severity.MEDIUM,
                reportCount = 41,
                imageCount = 5,
                sourceCount = 11,
                reports = generateReportsForEvent("evt_oran_water_1", "عين الترك", 7, "تم توفير صهاريج مياه للشرب في الأحياء الكبرى", "Des camions citernes mis à disposition")
            )
        )

        // 5. CONSTANTINE HISTORIC BRIDGE MAINTENANCE
        list.add(
            RadarEvent(
                id = "evt_const_infra_1",
                type = EventType.INFRASTRUCTURE,
                titleAr = "أشغال تثبيت الصخور وفحص هيكلي بجسر سيدي مسيد",
                titleFr = "Inspection et consolidation rocheuse au pont Sidi M'Cid",
                titleEn = "Rockface Stabilization & Structural Check at Sidi M'Cid Bridge",
                descriptionAr = "غلق جزئي للممر الراجل لتقييم استقرار الحواف الصخرية أسفل الجسر المعلق بعد الهزات الارتدادية الخفيفة المسجلة.",
                descriptionFr = "Fermeture partielle de la passerelle piétonne pour inspection géotechnique sous les câbles du pont suspendu.",
                descriptionEn = "Pedestrian walkway inspection and geotechnical reinforcement beneath the historic suspension bridge.",
                latitude = 36.37,
                longitude = 6.62,
                wilayaCode = 25,
                wilayaNameAr = "قسنطينة",
                wilayaNameFr = "Constantine",
                communeAr = "قسنطينة المركز",
                communeFr = "Constantine Centre",
                createdAtHoursAgo = 5.0,
                status = EventStatus.HIGH_CONFIDENCE,
                confidence = 91,
                severity = Severity.MEDIUM,
                reportCount = 18,
                imageCount = 8,
                sourceCount = 7
            )
        )

        // 6. SETIF ESSENTIAL PRODUCT DISTRIBUTION MONITORING
        list.add(
            RadarEvent(
                id = "evt_setif_prod_1",
                type = EventType.PRODUCT,
                titleAr = "وفرة مادة السميد والحليب بأسواق الجملة بالعلمة",
                titleFr = "Disponibilité normale de la semoule et du lait à El Eulma",
                titleEn = "Semolina & Milk Supply Stable in El Eulma Market",
                descriptionAr = "تقارير مواطنين تؤكد وصول شحنات إضافية من مادة السميد وحليب الأكياس المدعم في المجمعات التجارية بدون طوابير.",
                descriptionFr = "Arrivage massif de semoule et lait pasteurisé aux grossistes d'El Eulma, flux d'approvisionnement fluide.",
                descriptionEn = "Citizen reports confirm plentiful supply of subsidized semolina and milk at El Eulma commercial center.",
                latitude = 36.15,
                longitude = 5.69,
                wilayaCode = 19,
                wilayaNameAr = "سطيف",
                wilayaNameFr = "Sétif",
                communeAr = "العلمة",
                communeFr = "El Eulma",
                createdAtHoursAgo = 6.5,
                status = EventStatus.CONFIRMED,
                confidence = 89,
                severity = Severity.LOW,
                reportCount = 28,
                imageCount = 12,
                sourceCount = 8
            )
        )

        // 7. TIZI OUZOU MOUNTAIN PASS SNOW / ICE
        list.add(
            RadarEvent(
                id = "evt_tizi_snow_1",
                type = EventType.WEATHER,
                titleAr = "تشكل الجليد والضباب الكثيف بممر تيزي نكولال (جرجرة)",
                titleFr = "Verglas et brouillard épais au col de Tizi N'Koulal",
                titleEn = "Black Ice & Dense Fog at Tizi N'Koulal Pass (Djurdjura)",
                descriptionAr = "صعوبة بالغة في السير عبر المنعرجات الجبلية المؤدية لمرتفعات تيكجدة وجرجرة بسبب الجليد وانعدام الرؤية.",
                descriptionFr = "Conditions de conduite périlleuses en altitude vers Tikjda et le Djurdjura. Chaines ou prudence requises.",
                descriptionEn = "Hazardous winter driving conditions through Djurdjura mountain pass due to freezing temperatures and thick cloud cover.",
                latitude = 36.47,
                longitude = 4.25,
                wilayaCode = 15,
                wilayaNameAr = "تيزي وزو",
                wilayaNameFr = "Tizi Ouzou",
                communeAr = "إفرحونن / تيكجدة",
                communeFr = "Iferhounène / Tikjda",
                createdAtHoursAgo = 7.8,
                status = EventStatus.MULTIPLE_REPORTS,
                confidence = 85,
                severity = Severity.HIGH,
                reportCount = 22,
                imageCount = 11,
                sourceCount = 5
            )
        )

        // 8. TAMANRASSET DESERT DUST STORM (South)
        list.add(
            RadarEvent(
                id = "evt_tam_sandstorm_1",
                type = EventType.WEATHER,
                titleAr = "عاصفة رملية وتدني الرؤية بالطريق الوطني رقم 1 (عين أمقل)",
                titleFr = "Tempête de sable et visibilité réduite sur la RN1 (In M'guel)",
                titleEn = "Sandstorm & Zero Visibility on Trans-Sahara RN1",
                descriptionAr = "رياح صحراوية قوية محملة بالرمال تقلص مدى الرؤية الأفقية إلى أقل من 50 مترًا بين تمنراست وعين أمقل.",
                descriptionFr = "Vents violents de sable réduisant la visibilité à moins de 50 mètres. Convois poids-lourds en attente.",
                descriptionEn = "Severe desert dust storm dropping horizontal visibility below 50 meters along the Trans-Sahara corridor.",
                latitude = 23.68,
                longitude = 5.27,
                wilayaCode = 11,
                wilayaNameAr = "تمنراست",
                wilayaNameFr = "Tamanrasset",
                communeAr = "عين أمقل",
                communeFr = "In M'guel",
                createdAtHoursAgo = 4.1,
                status = EventStatus.HIGH_CONFIDENCE,
                confidence = 92,
                severity = Severity.HIGH,
                reportCount = 17,
                imageCount = 6,
                sourceCount = 5
            )
        )

        // 9. GHARDAIA WADI SURVEILLANCE & FLOOD PREVENTION
        list.add(
            RadarEvent(
                id = "evt_ghardaia_wadi_1",
                type = EventType.FLOOD,
                titleAr = "مراقبة احترازية لمنسوب وادي ميزاب بعد أمطار الهضاب",
                titleFr = "Surveillance préventive du niveau de l'Oued M'zab",
                titleEn = "Precautionary Riverbed Level Monitoring in M'zab Valley",
                descriptionAr = "لجان الأحياء والوقاية تتابع تدفق مياه السيول القادمة من شعاب متليلي وبريان نحو السدود التحويلية بدون تسجيل أضرار.",
                descriptionFr = "Suivi continu du débit des eaux pluviales dans les digues de régulation de la vallée du M'zab.",
                descriptionEn = "Local civic committee monitoring rainwater flow into flood retention basins in Ghardaïa valley.",
                latitude = 32.49,
                longitude = 3.68,
                wilayaCode = 47,
                wilayaNameAr = "غرداية",
                wilayaNameFr = "Ghardaïa",
                communeAr = "غرداية / بني يزقن",
                communeFr = "Ghardaïa / Beni Isguen",
                createdAtHoursAgo = 8.3,
                status = EventStatus.RESOLVED,
                confidence = 95,
                severity = Severity.LOW,
                reportCount = 31,
                imageCount = 14,
                sourceCount = 10
            )
        )

        // 10. OUARGLA SOLAR GRID & ELECTRICITY
        list.add(
            RadarEvent(
                id = "evt_ouargla_power_1",
                type = EventType.ELECTRICITY,
                titleAr = "انقطاع كهربائي موضعي بحي الرويسات إثر ارتفاع درجات الحرارة",
                titleFr = "Coupure électrique localisée à Rouissat suite à la canicule",
                titleEn = "Localized Electricity Outage in Rouissat (Heat Load)",
                descriptionAr = "عطل في محول كهربائي فرعي بسبب الضغط العالي لمكيفات الهواء. فرق سونلغاز في عين المكان للإصلاح.",
                descriptionFr = "Panne sur un transformateur moyenne tension sous forte charge thermique. Équipes techniques mobilisées.",
                descriptionEn = "Substation transformer trip caused by heavy air conditioning load during peak heat hours. Maintenance active.",
                latitude = 31.92,
                longitude = 5.35,
                wilayaCode = 30,
                wilayaNameAr = "ورقلة",
                wilayaNameFr = "Ouargla",
                communeAr = "الرويسات",
                communeFr = "Rouissat",
                createdAtHoursAgo = 1.9,
                status = EventStatus.INVESTIGATING,
                confidence = 84,
                severity = Severity.MEDIUM,
                reportCount = 26,
                imageCount = 4,
                sourceCount = 8
            )
        )

        // Generate 35+ more geographically diverse events to achieve 60+ total events
        val wilayaPool = AlgeriaMapData.allWilayas
        val eventTypes = EventType.values()
        val severities = Severity.values()
        val statuses = EventStatus.values()

        val sampleTitlesAr = listOf(
            "حادث مرور طفيف وانسيابية بطيئة للمركبات",
            "أشغال صيانة وإصلاح شبكة توزيع المياه",
            "رياح قوية مثيرة للغبار وتدني الرؤية",
            "تذبذب في التزود بالكهرباء بحي سكني",
            "وفرة المواد الغذائية وتراجع في الأسعار",
            "حملة تطوعية لغرس الأشجار بالمنطقة",
            "صيانة مجاري تصريف مياه الأمطار",
            "إخماد بؤرة حريق حشائش جافة بسرعة"
        )
        val sampleTitlesFr = listOf(
            "Incident de circulation mineur et ralentissement",
            "Travaux de réparation sur le réseau d'eau potable",
            "Fortes rafales de vent et poussière sur les axes",
            "Fluctuation électrique temporaire dans le quartier",
            "Bonne disponibilité des produits sur les marchés",
            "Action citoyenne de reboisement et embellissement",
            "Curage préventif des avaloirs pluviaux",
            "Extinction rapide d'un feu de broussailles"
        )
        val sampleTitlesEn = listOf(
            "Minor traffic disruption and slow vehicle flow",
            "Drinking water distribution maintenance works",
            "Strong wind gusts and blowing dust on roadways",
            "Temporary power fluctuation in residential area",
            "Good food supply and stabilized local prices",
            "Community volunteer tree planting initiative",
            "Preventive clearing of rainwater street drains",
            "Quick extinguishment of minor brush fire"
        )

        for (i in 29..64) {
            val wilaya = wilayaPool[i % wilayaPool.size]
            val type = eventTypes[i % eventTypes.size]
            val severity = severities[i % severities.size]
            val status = statuses[i % statuses.size]
            val titleIdx = i % sampleTitlesAr.size

            val latOffset = (Random.nextDouble() - 0.5) * 0.35
            val lngOffset = (Random.nextDouble() - 0.5) * 0.35
            val reportsCount = Random.nextInt(8, 48)
            val imagesCount = (reportsCount * 0.4).toInt()

            val selectedCommune: String = if (wilaya.defaultCommunes.isNotEmpty()) {
                wilaya.defaultCommunes[i % wilaya.defaultCommunes.size]
            } else {
                wilaya.nameAr
            }

            list.add(
                RadarEvent(
                    id = "evt_gen_${i}_${wilaya.code}",
                    type = type,
                    titleAr = "${sampleTitlesAr[titleIdx]} - ${wilaya.nameAr}",
                    titleFr = "${sampleTitlesFr[titleIdx]} - ${wilaya.nameFr}",
                    titleEn = "${sampleTitlesEn[titleIdx]} - ${wilaya.nameFr}",
                    descriptionAr = "بلاغ مواطني مسجل عبر منصة رادار ديزاد ببلدية $selectedCommune بولاية ${wilaya.nameAr}. تم التوثيق من قبل المراقبين المحليين.",
                    descriptionFr = "Signalement citoyen enregistré via la plateforme RADAR DZ dans la commune de $selectedCommune (${wilaya.nameFr}).",
                    descriptionEn = "Citizen report registered via RADAR DZ in the municipality of $selectedCommune (${wilaya.nameFr}). Verified by local observers.",
                    latitude = wilaya.centerLat + latOffset,
                    longitude = wilaya.centerLng + lngOffset,
                    wilayaCode = wilaya.code,
                    wilayaNameAr = wilaya.nameAr,
                    wilayaNameFr = wilaya.nameFr,
                    communeAr = selectedCommune,
                    communeFr = selectedCommune,
                    createdAtHoursAgo = (Random.nextDouble() * 24.0).coerceAtLeast(0.2),
                    status = status,
                    confidence = Random.nextInt(68, 99),
                    severity = severity,
                    reportCount = reportsCount,
                    imageCount = imagesCount,
                    sourceCount = Random.nextInt(3, 15),
                    isSensitivePrivacy = (type == EventType.PRICE || type == EventType.OTHER),
                    reports = generateReportsForEvent("evt_gen_${i}_${wilaya.code}", "$selectedCommune (${wilaya.nameAr})", (reportsCount.coerceAtMost(6)), "تمت المعاينة الميدانية من قبل السكان", "Observation confirmée sur le terrain")
                )
            )
        }

        return list
    }

    private fun generateReportsForEvent(
        eventId: String,
        location: String,
        count: Int,
        sampleAr: String,
        sampleFr: String
    ): List<CitizenReport> {
        val usernames = listOf(
            "@dzobserver", "@amine23", "@kabyle_view", "@oran_live",
            "@citizen_dz", "@sahara_patrol", "@setif_watch", "@annaba_alert",
            "@constantine_now", "@alger_centre", "@medea_route", "@djanet_explorer",
            "@tlemcen_direct", "@bejaia_info", "@oasis_reporter", "@boumerdes_live"
        )
        val reports = mutableListOf<CitizenReport>()
        for (i in 0 until count) {
            val safeIndex = Math.floorMod(i + (eventId.hashCode() and 0x7FFFFFFF), usernames.size)
            val user = usernames[safeIndex]
            val isVerified = (i % 2 == 0)
            val minutesAgo = (i + 1) * 8 + Random.nextInt(1, 15)

            reports.add(
                CitizenReport(
                    id = "rep_${eventId}_$i",
                    eventId = eventId,
                    username = if (isVerified) user else "@citizen_dz_${Random.nextInt(100, 999)}",
                    isVerifiedContributor = isVerified,
                    timestampTextAr = "منذ $minutesAgo دقيقة",
                    timestampTextFr = "Il y a $minutesAgo min",
                    timestampTextEn = "$minutesAgo min ago",
                    locationDescription = location,
                    contentAr = "$sampleAr (تقرير مواطني رقم #${i + 1})",
                    contentFr = "$sampleFr (Rapport citoyen #${i + 1})",
                    contentEn = "Confirmed on the ground near $location (Report #${i + 1})",
                    imagePlaceholder = if (i % 2 == 0) "DEMO_IMG_${(i % 3) + 1}" else null,
                    upvotes = Random.nextInt(5, 45)
                )
            )
        }
        return reports
    }
}
