package io.github.saddexrnx.kayn.ui

import io.github.saddexrnx.kayn.core.Certainty
import io.github.saddexrnx.kayn.core.Danger
import io.github.saddexrnx.kayn.core.Nearest
import io.github.saddexrnx.kayn.core.ReportKind
import io.github.saddexrnx.kayn.core.Useful
import io.github.saddexrnx.kayn.core.UsefulKind
import io.github.saddexrnx.kayn.core.Wilaya
import io.github.saddexrnx.kayn.data.Refusal
import java.util.Locale
import kotlin.math.roundToInt

enum class Language(val label: String, val rtl: Boolean, val locale: Locale) {
    ARABIC("العربية", true, Locale.forLanguageTag("ar-DZ")),
    FRENCH("Français", false, Locale.FRENCH),
    ENGLISH("English", false, Locale.ENGLISH),
}

/** All the words of the app in one language. */
class Strings(
    val language: Language,
    val search: String,
    val searchHint: String,
    val wilayas: String,
    val communes: String,
    val nothingFound: String,
    val map: String,
    val latest: String,
    val nearMe: String,
    val emergency: String,
    val zoomIn: String,
    val zoomOut: String,
    val wholeCountry: String,
    val update: String,
    val updateHeavy: String,
    val updating: String,
    val noNetwork: String,
    val neverLoaded: String,
    val lastHours: (Int) -> String,
    val possibleFires: (Int) -> String,
    val noPass: (Int) -> String,
    val noFires: String,
    val noFiresNote: String,
    val satelliteDataUntil: (String) -> String,
    val possibleFire: String,
    val usualHeat: String,
    val usualHeatNote: String,
    val seen: String,
    val firstSeen: String,
    val heat: String,
    val satellites: String,
    val certainty: String,
    val low: String,
    val normal: String,
    val high: String,
    val detections: (Int) -> String,
    val unconfirmed: String,
    val openInMaps: String,
    val share: String,
    val shareText: (String, String) -> String,
    val close: String,
    val allowLocation: String,
    val allowLocationButton: String,
    val locationDenied: String,
    val openSettings: String,
    val locating: String,
    val locationNotFound: String,
    val tryAgain: String,
    val outsideAlgeria: String,
    val within50: (Int) -> String,
    val nothingNear: String,
    val emergencyNote: String,
    val civilProtection: String,
    val civilProtectionFor: String,
    val police: String,
    val gendarmerie: String,
    val callFailed: (String) -> String,
    val about: String,
    val aboutTitle: String,
    val aboutText: List<String>,
    val noDataFrom: (String) -> String,
    val near: (String, String) -> String,
    val farFrom: (Int, String, String) -> String,
    val justNow: String,
    val minutesAgo: (Int) -> String,
    val hoursAgo: (Int) -> String,
    val daysAgo: (Int) -> String,
) {
    fun ago(time: Long, now: Long): String {
        val minutes = ((now - time) / 60_000).toInt().coerceAtLeast(0)
        return when {
            minutes < 2 -> justNow
            minutes < 60 -> minutesAgo(minutes)
            minutes < 48 * 60 -> hoursAgo((minutes / 60.0).roundToInt())
            else -> daysAgo(minutes / 1440)
        }
    }

    /** For short texts that are used in one place only. */
    fun t(en: String, fr: String, ar: String): String = when (language) {
        Language.ENGLISH -> en
        Language.FRENCH -> fr
        Language.ARABIC -> ar
    }

    val alerts get() = t("Alerts", "Alertes", "التنبيهات")
    fun quake(magnitude: Double): String {
        val m = "%.1f".format(Locale.ROOT, magnitude)
        return t("Earthquake $m", "Séisme $m", "زلزال $m")
    }
    fun forecastFor(place: String, tomorrow: Boolean = false) =
        if (tomorrow) t("Forecast for tomorrow in $place", "Prévision de demain à $place", "توقعات الغد في $place")
        else t("Forecast for today in $place", "Prévision du jour à $place", "توقعات اليوم في $place")

    /** "to the east": where a wind coming [from] these degrees blows. */
    fun windTo(from: Double): String {
        val names = when (language) {
            Language.ENGLISH -> listOf("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west")
            Language.FRENCH -> listOf("le nord", "le nord-est", "l'est", "le sud-est", "le sud", "le sud-ouest", "l'ouest", "le nord-ouest")
            Language.ARABIC -> listOf("الشمال", "الشمال الشرقي", "الشرق", "الجنوب الشرقي", "الجنوب", "الجنوب الغربي", "الغرب", "الشمال الغربي")
        }
        val to = names[((from + 180 + 22.5) % 360 / 45).toInt()]
        return t("wind to the $to", "vent vers $to", "رياح نحو $to")
    }

    private fun short(seconds: Long): String = when {
        seconds < 60 -> t("$seconds s", "$seconds s", "$seconds ث")
        seconds < 3600 -> t("${seconds / 60} min", "${seconds / 60} min", "${seconds / 60} د")
        else -> t("${seconds / 3600} h", "${seconds / 3600} h", "${seconds / 3600} سا")
    }

    /** The line over the map. [next] is a countdown such as "1:20". */
    fun live(age: Long, next: String): String =
        if (age < 5) t("Just updated · next in $next", "À jour · prochaine dans $next", "مُحدَّث الآن · التالي بعد $next")
        else t("Updated ${short(age)} ago · next in $next", "Mis à jour il y a ${short(age)} · prochaine dans $next", "آخر تحديث قبل ${short(age)} · التالي بعد $next")

    fun offlineSince(age: Long): String =
        t("No connection · data from ${short(age)} ago", "Hors connexion · données d'il y a ${short(age)}", "لا يوجد اتصال · بيانات قبل ${short(age)}")

    val always get() = t("open day and night", "ouvert jour et nuit", "مفتوح ليلًا ونهارًا")
    val mapMayBeOld get() = t(
        "From OpenStreetMap, a map made by volunteers. Some places are missing or have moved.",
        "Source : OpenStreetMap, une carte faite par des bénévoles. Des lieux peuvent manquer ou avoir déménagé.",
        "المصدر: خريطة OpenStreetMap التي ينجزها متطوعون. قد تنقصها أماكن أو تكون قد تغيّرت.",
    )
    val hoursUnknown get() = t(
        "We don't know if it's open now. At night or on Friday, call before you go.",
        "Nous ne savons pas si elle est ouverte. La nuit ou le vendredi, appelez avant de vous déplacer.",
        "لا نعرف إن كانت مفتوحة الآن. ليلًا أو يوم الجمعة، اتصل قبل أن تذهب.",
    )

    fun useful(k: UsefulKind, many: Boolean = false): String = when (k) {
        UsefulKind.HOSPITAL -> if (many) t("Hospitals", "Hôpitaux", "مستشفيات") else t("Hospital", "Hôpital", "مستشفى")
        UsefulKind.PHARMACY -> if (many) t("Pharmacies", "Pharmacies", "صيدليات") else t("Pharmacy", "Pharmacie", "صيدلية")
        UsefulKind.CLINIC -> if (many) t("Clinics", "Cliniques", "عيادات") else t("Clinic", "Clinique ou cabinet", "عيادة")
        UsefulKind.RESCUE -> t("Civil Protection", "Protection civile", "الحماية المدنية")
        UsefulKind.POLICE -> t("Police", "Police", "الشرطة")
        UsefulKind.GENDARMERIE -> t("Gendarmerie", "Gendarmerie", "الدرك الوطني")
        UsefulKind.FUEL -> if (many) t("Fuel", "Stations-service", "محطات الوقود") else t("Fuel station", "Station-service", "محطة وقود")
        UsefulKind.BLOOD -> if (many) t("Blood donation", "Don du sang", "التبرع بالدم") else t("Blood donation centre", "Centre de don du sang", "مركز التبرع بالدم")
    }

    /** Its name, or just what it is when the map has no name for it. */
    fun name(p: Useful): String =
        (if (language == Language.ARABIC) p.nameAr.ifEmpty { p.nameFr } else p.nameFr.ifEmpty { p.nameAr }).ifEmpty { useful(p.kind) }

    fun distance(km: Double): String = when {
        km < 1 -> t("${(km * 20).roundToInt() * 50} m", "${(km * 20).roundToInt() * 50} m", "${(km * 20).roundToInt() * 50} م")
        km < 10 -> "%.1f".format(Locale.ROOT, km).let { t("$it km", "${it.replace('.', ',')} km", "$it كم") }
        else -> t("${km.roundToInt()} km", "${km.roundToInt()} km", "${km.roundToInt()} كم")
    }

    fun confirmed(yes: Int): String = when {
        yes <= 0 -> t("One person says so. Not confirmed yet.", "Signalé par une seule personne, pas encore confirmé.", "بلّغ عنه شخص واحد ولم يؤكّده أحد بعد.")
        yes == 1 -> t("Confirmed by 1 other person", "Confirmé par 1 autre personne", "أكّده شخص آخر")
        else -> t("Confirmed by $yes people", "Confirmé par $yes personnes", "أكّده " + arabicCount(yes, "شخص", "شخصان", "أشخاص", "شخصًا"))
    }

    /** What to press when it's over, said the way people say it. */
    fun over(k: ReportKind): String = when (k) {
        ReportKind.WATER -> t("Water is back", "L'eau est revenue", "عاد الماء")
        ReportKind.ELECTRICITY -> t("Power is back", "Le courant est revenu", "عادت الكهرباء")
        ReportKind.ROAD -> t("Road is open", "Route rouverte", "انفتح الطريق")
        ReportKind.FIRE -> t("It's out", "Feu éteint", "انطفأ الحريق")
        ReportKind.FUEL, ReportKind.PRODUCT -> t("Available again", "De nouveau disponible", "متوفر من جديد")
        else -> t("It's over", "C'est terminé", "انتهى الأمر")
    }

    val beta get() = t("Beta", "Bêta", "تجريبي")

    fun refusal(r: Refusal): String = when (r) {
        Refusal.SLOW -> t("That's a lot in one hour. Try again later.", "Vous avez envoyé beaucoup de messages en une heure. Réessayez plus tard.", "أرسلت الكثير خلال ساعة. حاول لاحقًا.")
        Refusal.CONTACT -> t("Please leave out phone numbers and links.", "Retirez les numéros de téléphone et les liens du texte.", "احذف أرقام الهاتف والروابط من النص من فضلك.")
        Refusal.PLACE -> t("This place is outside Algeria.", "Ce lieu est hors d'Algérie.", "هذا المكان خارج الجزائر.")
        Refusal.GONE -> t("This report is already closed.", "Ce signalement est déjà terminé.", "انتهى هذا البلاغ من قبل.")
        Refusal.HERE -> t(
            "Kayn needs your position, to check that you're close. It isn't saved.",
            "Kayn a besoin de votre position pour vérifier que vous êtes sur place. Elle n'est pas enregistrée.",
            "يحتاج Kayn إلى موقعك ليتأكد أنك قريب من المكان، ولا يحفظه.",
        )
        Refusal.FAR -> t(
            "This is more than 1 km from you. Only people who are there can report or confirm.",
            "C'est à plus d'1 km de vous. Seuls ceux qui sont sur place peuvent signaler ou confirmer.",
            "هذا المكان يبعد عنك أكثر من 1 كم. لا يبلّغ أو يؤكد إلا من هو في المكان.",
        )
        Refusal.WORDS -> t("Please write it without insults.", "Merci d'écrire sans insultes.", "اكتبه من فضلك دون شتائم.")
        Refusal.BLOCKED -> t(
            "This phone can no longer send reports, after reports that were false.",
            "Ce téléphone ne peut plus envoyer de signalements, après des signalements faux.",
            "لم يعد بإمكان هذا الهاتف إرسال بلاغات بسبب بلاغات كاذبة سابقة.",
        )
        Refusal.DOWN -> t("No connection. Nothing was sent, try again.", "Pas de connexion. Rien n'a été envoyé, réessayez.", "لا يوجد اتصال. لم يُرسل شيء، أعد المحاولة.")
    }

    /** Short names that fit under a sign. */
    fun reportShort(k: ReportKind): String = when (k) {
        ReportKind.ROAD -> t("Road", "Route", "طريق")
        ReportKind.ACCIDENT -> t("Accident", "Accident", "حادث")
        ReportKind.WATER -> t("Water cut", "Eau", "ماء")
        ReportKind.ELECTRICITY -> t("Power cut", "Courant", "كهرباء")
        ReportKind.FUEL -> t("Fuel", "Carburant", "وقود")
        ReportKind.PRODUCT -> t("Shortage", "Pénurie", "ندرة")
        ReportKind.PRICE -> t("Prices", "Prix", "أسعار")
        ReportKind.INFRASTRUCTURE -> t("Damage", "Dégâts", "أضرار")
        ReportKind.WEATHER -> t("Weather", "Météo", "طقس")
        else -> report(k)
    }

    fun danger(d: Danger): String = when (d) {
        Danger.HEAT -> t("Heat", "Forte chaleur", "حر شديد")
        Danger.WIND -> t("Strong wind", "Vent fort", "رياح قوية")
        Danger.RAIN -> t("Heavy rain", "Fortes pluies", "أمطار غزيرة")
        Danger.STORM -> t("Thunderstorm", "Orage", "عاصفة رعدية")
        Danger.SNOW -> t("Snow", "Neige", "ثلوج")
        Danger.DUST -> t("Sand and dust", "Vent de sable", "زوابع رملية")
        Danger.FIRE_WEATHER -> t("Fire weather: hot, dry, windy", "Risque d'incendie : temps chaud, sec et venteux", "طقس يساعد على اندلاع الحرائق: حر وجفاف ورياح")
    }

    fun report(k: ReportKind): String = when (k) {
        ReportKind.FIRE -> t("Fire", "Incendie", "حريق")
        ReportKind.FLOOD -> t("Flood", "Inondation", "فيضان")
        ReportKind.WEATHER -> t("Bad weather", "Intempéries", "طقس سيئ")
        ReportKind.ROAD -> t("Road closed", "Route coupée", "طريق مقطوع")
        ReportKind.ACCIDENT -> t("Accident", "Accident", "حادث مرور")
        ReportKind.WATER -> t("Water cut", "Coupure d'eau", "انقطاع الماء")
        ReportKind.ELECTRICITY -> t("Power cut", "Coupure de courant", "انقطاع الكهرباء")
        ReportKind.FUEL -> t("Fuel shortage", "Pénurie de carburant", "ندرة الوقود")
        ReportKind.PRODUCT -> t("Product shortage", "Pénurie de produits", "نقص في السلع")
        ReportKind.PRICE -> t("Price surge", "Hausse des prix", "ارتفاع الأسعار")
        ReportKind.INFRASTRUCTURE -> t("Damaged road or building", "Route ou bâtiment abîmé", "طريق أو مبنى متضرر")
        ReportKind.OTHER -> t("Other", "Autre", "شيء آخر")
    }

    fun wilaya(w: Wilaya): String = if (language == Language.ARABIC) w.nameAr else w.nameFr

    fun place(n: Nearest?): String {
        n ?: return "–"
        val name = if (language == Language.ARABIC) n.commune.nameAr else n.commune.nameFr
        val wilaya = wilaya(n.commune.wilaya)
        return if (n.km < 3) near(name, wilaya) else farFrom(n.km.roundToInt(), name, wilaya)
    }

    fun certainty(c: Certainty): String = when (c) {
        Certainty.LOW -> low
        Certainty.NORMAL -> normal
        Certainty.HIGH -> high
    }

    companion object {
        fun of(language: Language): Strings = when (language) {
            Language.ARABIC -> ARABIC
            Language.FRENCH -> FRENCH
            Language.ENGLISH -> ENGLISH
        }

        private fun arabicCount(n: Int, one: String, two: String, few: String, many: String) = when {
            n == 1 -> one
            n == 2 -> two
            n % 100 in 3..10 -> "$n $few"
            else -> "$n $many"
        }

        private val ENGLISH = Strings(
            language = Language.ENGLISH,
            search = "Search",
            searchHint = "Wilaya or town",
            wilayas = "Wilayas",
            communes = "Towns",
            nothingFound = "No place with that name.",
            map = "Map",
            latest = "Latest",
            nearMe = "Near me",
            emergency = "Emergency",
            zoomIn = "Zoom in",
            zoomOut = "Zoom out",
            wholeCountry = "Show all of Algeria",
            update = "Update",
            updateHeavy = "Update (about 10 MB)",
            updating = "Getting NASA data",
            noNetwork = "No connection. Showing the last data.",
            neverLoaded = "No satellite data yet",
            lastHours = { "Last $it h" },
            possibleFires = { if (it == 1) "1 possible fire" else "$it possible fires" },
            noPass = { "No satellite data for the last $it h" },
            noFires = "No possible fires seen",
            noFiresNote = "Satellites can miss small fires and fires under cloud or smoke.",
            satelliteDataUntil = { "Satellite data up to $it" },
            possibleFire = "Possible fire",
            usualHeat = "Usual heat source",
            usualHeatNote = "Satellites see heat here almost every day. It's most likely a gas flare or a factory, not a forest fire.",
            seen = "Last seen",
            firstSeen = "First seen",
            heat = "Strongest heat",
            satellites = "Satellites",
            certainty = "Certainty",
            low = "Low",
            normal = "Normal",
            high = "High",
            detections = { if (it == 1) "1 detection" else "$it detections" },
            unconfirmed = "Seen from space, not checked on the ground.",
            openInMaps = "Open in maps",
            share = "Share",
            shareText = { place, time -> "Possible fire $place, seen by satellite $time. Not confirmed on the ground. Civil Protection: 1021" },
            close = "Close",
            allowLocation = "Allow location to see possible fires around you. Your position stays on your phone.",
            allowLocationButton = "Use my location",
            locationDenied = "Location is blocked for this app. You can allow it in the phone's settings.",
            openSettings = "Open settings",
            locating = "Finding your position",
            locationNotFound = "Couldn't find your position. Check that location is switched on.",
            tryAgain = "Try again",
            outsideAlgeria = "You're outside Algeria. This app only covers Algeria.",
            within50 = { if (it == 1) "1 possible fire within 50 km" else "$it possible fires within 50 km" },
            nothingNear = "No possible fires seen within 50 km",
            emergencyNote = "In danger? Get to a safe place first, then call. Say where you are and what you see.",
            civilProtection = "Civil Protection",
            civilProtectionFor = "Fire, injuries, rescue",
            police = "Police",
            gendarmerie = "Gendarmerie",
            callFailed = { "This device can't make calls. Dial $it." },
            about = "How it works",
            aboutTitle = "What this map can and can't tell you",
            aboutText = listOf(
                "The points come from NASA's FIRMS service. Its satellites pass over Algeria a few times a day and measure heat on the ground.",
                "A new fire can take a few hours to appear. Small fires, short fires and fires under cloud may never appear.",
                "Grey points glow almost every day. Most are gas flares in the south, cement works and steel plants.",
                "This app isn't official and doesn't replace Civil Protection. If you see a fire, call 1021.",
            ),
            noDataFrom = { "$it: no data" },
            near = { town, wilaya -> "near $town, $wilaya" },
            farFrom = { km, town, wilaya -> "$km km from $town, $wilaya" },
            justNow = "just now",
            minutesAgo = { "$it min ago" },
            hoursAgo = { if (it == 1) "1 hour ago" else "$it hours ago" },
            daysAgo = { if (it == 1) "1 day ago" else "$it days ago" },
        )

        private val FRENCH = Strings(
            language = Language.FRENCH,
            search = "Rechercher",
            searchHint = "Wilaya ou commune",
            wilayas = "Wilayas",
            communes = "Communes",
            nothingFound = "Aucun lieu avec ce nom.",
            map = "Carte",
            latest = "Récents",
            nearMe = "Autour de moi",
            emergency = "Urgence",
            zoomIn = "Zoom avant",
            zoomOut = "Zoom arrière",
            wholeCountry = "Voir toute l'Algérie",
            update = "Actualiser",
            updateHeavy = "Actualiser (environ 10 Mo)",
            updating = "Chargement des données NASA",
            noNetwork = "Pas de connexion. Voici les dernières données.",
            neverLoaded = "Pas encore de données satellite",
            lastHours = { "$it dernières h" },
            possibleFires = { if (it == 1) "1 feu possible" else "$it feux possibles" },
            noPass = { "Aucune donnée satellite depuis $it h" },
            noFires = "Aucun feu possible détecté",
            noFiresNote = "Un petit feu, ou un feu caché par les nuages ou la fumée, peut échapper aux satellites.",
            satelliteDataUntil = { "Données satellite jusqu'à $it" },
            possibleFire = "Feu possible",
            usualHeat = "Source de chaleur habituelle",
            usualHeatNote = "Les satellites voient de la chaleur ici presque chaque jour. C'est probablement une torchère ou une usine, pas un feu de forêt.",
            seen = "Vu",
            firstSeen = "Première détection",
            heat = "Chaleur maximale",
            satellites = "Satellites",
            certainty = "Certitude",
            low = "Faible",
            normal = "Normale",
            high = "Élevée",
            detections = { if (it == 1) "1 détection" else "$it détections" },
            unconfirmed = "Vu depuis l'espace, non vérifié sur le terrain.",
            openInMaps = "Ouvrir la carte",
            share = "Partager",
            shareText = { place, time -> "Feu possible $place, vu par satellite $time. Non confirmé sur le terrain. Protection civile : 1021" },
            close = "Fermer",
            allowLocation = "Autorisez la localisation pour voir les feux possibles autour de vous. Votre position reste sur votre téléphone.",
            allowLocationButton = "Utiliser ma position",
            locationDenied = "Kayn n'a pas accès à votre position. Autorisez-la dans les réglages du téléphone.",
            openSettings = "Ouvrir les réglages",
            locating = "Recherche de votre position",
            locationNotFound = "Position introuvable. Vérifiez que la localisation est activée.",
            tryAgain = "Réessayer",
            outsideAlgeria = "Vous êtes hors d'Algérie. L'application ne couvre que l'Algérie.",
            within50 = { if (it == 1) "1 feu possible à moins de 50 km" else "$it feux possibles à moins de 50 km" },
            nothingNear = "Aucun feu possible détecté à moins de 50 km",
            emergencyNote = "En danger ? Mettez-vous d'abord à l'abri, puis appelez. Dites où vous êtes et ce que vous voyez.",
            civilProtection = "Protection civile",
            civilProtectionFor = "Incendie, blessés, secours",
            police = "Police",
            gendarmerie = "Gendarmerie",
            callFailed = { "Cet appareil ne peut pas appeler. Composez le $it." },
            about = "Comment ça marche",
            aboutTitle = "Ce que cette carte peut vous dire, et ses limites",
            aboutText = listOf(
                "Les points viennent du service FIRMS de la NASA. Ses satellites passent au-dessus de l'Algérie quelques fois par jour et mesurent la chaleur au sol.",
                "Un nouveau feu peut mettre quelques heures à apparaître. Les feux petits, courts ou sous les nuages peuvent ne jamais apparaître.",
                "Les points gris chauffent presque chaque jour. Ce sont surtout des torchères au sud, des cimenteries et des aciéries.",
                "Cette application n'est pas officielle et ne remplace pas la Protection civile. Si vous voyez un feu, appelez le 1021.",
            ),
            noDataFrom = { "$it : pas de données" },
            near = { town, wilaya -> "près de $town, $wilaya" },
            farFrom = { km, town, wilaya -> "à $km km de $town, $wilaya" },
            justNow = "à l'instant",
            minutesAgo = { "il y a $it min" },
            hoursAgo = { "il y a $it h" },
            daysAgo = { "il y a $it j" },
        )

        private val ARABIC = Strings(
            language = Language.ARABIC,
            search = "بحث",
            searchHint = "ولاية أو بلدية",
            wilayas = "الولايات",
            communes = "البلديات",
            nothingFound = "لا يوجد مكان بهذا الاسم.",
            map = "الخريطة",
            latest = "الأحدث",
            nearMe = "حولي",
            emergency = "الطوارئ",
            zoomIn = "تكبير",
            zoomOut = "تصغير",
            wholeCountry = "عرض الجزائر كاملة",
            update = "تحديث",
            updateHeavy = "تحديث (حوالي 10 ميغابايت)",
            updating = "جارٍ جلب بيانات ناسا",
            noNetwork = "لا يوجد اتصال. هذه آخر البيانات.",
            neverLoaded = "لا توجد بيانات أقمار صناعية بعد",
            lastHours = { "آخر $it سا" },
            possibleFires = { arabicCount(it, "حريق محتمل واحد", "حريقان محتملان", "حرائق محتملة", "حريقًا محتملًا") },
            noPass = { "لا بيانات من الأقمار الصناعية منذ $it سا" },
            noFires = "لم يُرصد أي حريق محتمل",
            noFiresNote = "قد لا ترصد الأقمار الصناعية الحرائق الصغيرة أو التي يحجبها السحاب أو الدخان.",
            satelliteDataUntil = { "بيانات الأقمار الصناعية حتى $it" },
            possibleFire = "حريق محتمل",
            usualHeat = "مصدر حرارة معتاد",
            usualHeatNote = "ترصد الأقمار الصناعية حرارة هنا كل يوم تقريبًا. الأرجح أنه شعلة غاز أو مصنع، وليس حريق غابة.",
            seen = "آخر رصد",
            firstSeen = "أول رصد",
            heat = "أقصى حرارة",
            satellites = "الأقمار الصناعية",
            certainty = "درجة التأكد",
            low = "ضعيفة",
            normal = "عادية",
            high = "عالية",
            detections = { arabicCount(it, "رصد واحد", "رصدان", "عمليات رصد", "عملية رصد") },
            unconfirmed = "رُصد من الفضاء ولم يتحقق منه أحد في الميدان.",
            openInMaps = "فتح في الخرائط",
            share = "مشاركة",
            shareText = { place, time -> "حريق محتمل $place، رصده قمر صناعي $time. غير مؤكد ميدانيًا. الحماية المدنية: 1021" },
            close = "إغلاق",
            allowLocation = "اسمح بتحديد موقعك لرؤية الحرائق المحتملة حولك. يبقى موقعك في هاتفك فقط.",
            allowLocationButton = "استخدام موقعي",
            locationDenied = "لا يمكن لتطبيق Kayn معرفة موقعك. اسمح بذلك من إعدادات الهاتف.",
            openSettings = "فتح الإعدادات",
            locating = "جارٍ تحديد موقعك",
            locationNotFound = "تعذّر تحديد موقعك. تأكّد من تشغيل خدمة الموقع.",
            tryAgain = "إعادة المحاولة",
            outsideAlgeria = "أنت خارج الجزائر. يغطي هذا التطبيق الجزائر فقط.",
            within50 = { arabicCount(it, "حريق محتمل واحد", "حريقان محتملان", "حرائق محتملة", "حريقًا محتملًا") + " على بعد أقل من 50 كم" },
            nothingNear = "لم يُرصد أي حريق محتمل على بعد أقل من 50 كم",
            emergencyNote = "هل أنت في خطر؟ ابتعد إلى مكان آمن أولًا ثم اتصل. قل أين أنت وماذا ترى.",
            civilProtection = "الحماية المدنية",
            civilProtectionFor = "حريق، إصابات، إنقاذ",
            police = "الشرطة",
            gendarmerie = "الدرك الوطني",
            callFailed = { "لا يمكن الاتصال من هذا الجهاز. اطلب الرقم $it." },
            about = "كيف يعمل",
            aboutTitle = "ما تخبرك به هذه الخريطة وما لا تخبرك به",
            aboutText = listOf(
                "تأتي النقاط من خدمة FIRMS التابعة لناسا. تمر أقمارها فوق الجزائر بضع مرات في اليوم وتقيس الحرارة على الأرض.",
                "قد يستغرق ظهور حريق جديد بضع ساعات. وقد لا تظهر أبدًا الحرائق الصغيرة أو القصيرة أو التي تحت السحب.",
                "النقاط الرمادية تصدر حرارة كل يوم تقريبًا. معظمها شعلات غاز في الجنوب ومصانع إسمنت وحديد.",
                "هذا التطبيق غير رسمي ولا يعوّض الحماية المدنية. إذا رأيت حريقًا فاتصل بالرقم 1021.",
            ),
            noDataFrom = { "$it: لا توجد بيانات" },
            near = { town, wilaya -> "قرب $town، $wilaya" },
            farFrom = { km, town, wilaya -> "على بعد $km كم من $town، $wilaya" },
            justNow = "الآن",
            minutesAgo = { "قبل " + arabicCount(it, "دقيقة", "دقيقتين", "دقائق", "دقيقة") },
            hoursAgo = { "قبل " + arabicCount(it, "ساعة", "ساعتين", "ساعات", "ساعة") },
            daysAgo = { "قبل " + arabicCount(it, "يوم", "يومين", "أيام", "يومًا") },
        )
    }
}
