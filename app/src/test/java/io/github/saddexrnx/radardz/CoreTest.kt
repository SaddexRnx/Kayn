package io.github.saddexrnx.radardz

import io.github.saddexrnx.radardz.core.*
import java.io.File
import org.junit.Assert.*
import org.junit.Test

class CoreTest {
    private fun asset(name: String) = File("src/main/assets/$name").readText()
    private val border = Outline.parse(asset("border.tsv"))
    private val places = Places.parse(asset("wilayas.tsv"), asset("communes.tsv"))
    private val sites = Fires.parseSites(asset("heat_sites.tsv"))
    private val head = "latitude,longitude,bright_ti4,scan,track,acq_date,acq_time,satellite,confidence,version,bright_ti5,frp,daynight\n"

    private fun at(lat: Double, lng: Double, power: Double = 5.0, time: Long = 0, sat: String = "NOAA-20") =
        Detection(LatLng(lat, lng), time, sat, Certainty.NORMAL, power)

    @Test fun `a point can be moved out from under a panel`() {
        val algiers = LatLng(36.75, 3.05)
        val center = below(algiers, 9.0, 120.0)
        assertEquals(120.0, Mercator.toWorld(center, 9.0).y - Mercator.toWorld(algiers, 9.0).y, 0.01)
        assertEquals(algiers.lng, center.lng, 1e-9)
        assertTrue(center.lat < algiers.lat)
    }

    @Test fun `neighbours are not Algeria`() {
        for (p in listOf(LatLng(36.75, 3.05), LatLng(22.79, 5.52), LatLng(36.89, 8.44), LatLng(34.88, -1.32), LatLng(27.67, -8.14)))
            assertTrue("$p should be inside", border.contains(p))
        for (p in listOf(LatLng(36.8, 10.18), LatLng(34.68, -1.91), LatLng(30.13, 9.5), LatLng(24.96, 10.18), LatLng(38.5, 1.4)))
            assertFalse("$p should be outside", border.contains(p))
    }

    @Test fun `all 69 wilayas and their communes load`() {
        assertEquals((1..69).toList(), places.wilayas.map { it.code })
        assertEquals(69, places.communes.map { it.wilaya.code }.toSet().size)
        assertTrue(places.communes.size > 1500)
        assertTrue(places.communes.all { it.at.lat in 18.9..37.2 && it.at.lng in -8.7..12.0 })
    }

    @Test fun `search ignores accents and letter variants`() {
        assertEquals(6, places.searchWilayas("bejaia").first().code)
        assertEquals(6, places.searchWilayas("بجايه").first().code)
        assertEquals(16, places.searchWilayas("16").first().code)
        assertEquals("Akbou", places.searchCommunes("اقبو").first().nameFr)
        assertEquals("Akbou", places.nearest(LatLng(36.47, 4.47))!!.commune.nameFr)
    }

    @Test fun `times are read as UTC and bad rows are dropped`() {
        assertEquals(1797296040000L, Fires.parseTime("2026-12-15", "0054"))
        assertEquals(1797296040000L, Fires.parseTime("2026-12-15", "54"))
        assertNull(Fires.parseTime("Today", "0000"))
        assertNull(Fires.parseTime("2026-12-15", "2460"))
        val csv = head +
            "36.7,4.0,325,0.4,0.4,2026-12-15,0054,N20,high,2.0NRT,282,2.95,N\n" +
            "x,4.0,325,0.4,0.4,2026-12-15,0054,N20,high,2.0NRT,282,2.95,N\n" +
            "36.8,10.2,325,0.4,0.4,2026-12-15,0054,N20,high,2.0NRT,282,2.95,N\n" +
            "36.7,4.1\n"
        val d = Fires.parse(csv.reader().buffered(), border::contains)
        assertEquals(1, d.size)
        assertEquals("NOAA-20", d[0].satellite)
        assertEquals(Certainty.HIGH, d[0].certainty)
        assertEquals(2.95, d[0].power, 1e-9)
    }

    @Test fun `an empty file means no data, not an error`() {
        assertTrue(Fires.parse(head.reader().buffered()) { true }.isEmpty())
        assertTrue(Fires.parse("".reader().buffered()) { true }.isEmpty())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `an error page is not taken for a quiet day`() {
        Fires.parse("Invalid MAP_KEY.\n".reader().buffered()) { true }
    }

    @Test fun `two satellites seeing one fire give one point with its real numbers`() {
        val s = Fires.group(listOf(at(36.60, 4.60, 12.0, 1000), at(36.605, 4.603, 30.0, 5000, "NOAA-21"), at(36.9, 6.2, 3.0, 2000)), sites)
        assertEquals(2, s.size)
        assertEquals(2, s[0].detections)
        assertEquals(5000L, s[0].lastSeen)
        assertEquals(1000L, s[0].firstSeen)
        assertEquals(30.0, s[0].maxPower, 1e-9)
        assertEquals(listOf("NOAA-20", "NOAA-21"), s[0].satellites)
    }

    @Test fun `gas flares are told apart from fires`() {
        assertEquals(SpotKind.USUAL_HEAT, Fires.kindOf(at(31.7, 6.0), sites))
        assertEquals(SpotKind.USUAL_HEAT, Fires.kindOf(at(36.86, 6.96), sites))
        assertEquals(SpotKind.POSSIBLE_FIRE, Fires.kindOf(at(36.60, 4.60), sites))
        assertEquals("a blaze beside a refinery is still shown", SpotKind.POSSIBLE_FIRE, Fires.kindOf(at(36.86, 6.96, 400.0), sites))
        assertEquals("forest near Skikda", SpotKind.POSSIBLE_FIRE, Fires.kindOf(at(36.95, 6.75), sites))
    }

    @Test fun `the copy on the phone reads back the same`() {
        val d = listOf(at(36.6, 4.6, 12.0, 1797296040000L), at(31.7, 6.0, 1.5, 1797299640000L, "Suomi NPP"))
        val back = Fires.parse(Fires.write(d).reader().buffered()) { true }
        assertEquals(d, back)
    }

    private val w16 = places.wilayas.first { it.code == 16 }

    @Test fun `earthquakes are read from both agencies`() {
        val emsc = """{"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"Point","coordinates":[4.1,36.6,-10.0]},"id":"20261215_0000123","properties":{"unid":"20261215_0000123","time":"2026-12-15T00:54:00.1Z","flynn_region":"NORTHERN ALGERIA","lat":36.6,"lon":4.1,"depth":10.0,"mag":3.4}}]}"""
        val usgs = """{"features":[{"type":"Feature","properties":{"mag":4.2,"time":1797296040000},"geometry":{"type":"Point","coordinates":[4.1,36.6,10]},"id":"us1"},{"properties":{"mag":null,"time":1},"geometry":{"coordinates":[1,2,3]},"id":"x"}]}"""
        val a = Quakes.parse(emsc).single()
        assertEquals(3.4, a.magnitude, 0.0)
        assertEquals(1797296040000, a.time)
        assertEquals(10.0, a.depthKm, 0.0)
        assertEquals(4.2, Quakes.parse(usgs).single().magnitude, 0.0)
        assertTrue(Quakes.parse("").isEmpty())
    }

    private fun day(max: Double = 22.0, driest: Int = 50, gust: Double = 20.0, rain: Double = 0.0, code: Int = 1, date: String = "2026-12-15") =
        Day(date, max, 10.0, driest, gust, rain, code)
    private fun sky(vararg days: Day, dust: Double? = 20.0) = WilayaWeather(w16, 20.0, 50, 10.0, 270.0, days.toList(), dust)

    private val snapshotTime = 1797296040000 // 2026-12-15 00:54 UTC, 01:54 in Algiers

    private fun answer(vararg parts: String) = "{\"v\":1,${parts.joinToString(",")}}"
    private fun place(temperature: Double) =
        """{"current":{"temperature_2m":$temperature,"relative_humidity_2m":80,"wind_speed_10m":9.1,"wind_direction_10m":180},"daily":{"time":["2026-12-14","2026-12-15","2026-12-16"],"temperature_2m_max":[1.0,15.0,16.0],"temperature_2m_min":[0,5,6],"relative_humidity_2m_min":[10,40,50],"wind_gusts_10m_max":[99,31.0,20],"precipitation_sum":[99,2.5,60],"weather_code":[99,61,63]}}"""

    @Test fun `the server's answer is read in one go`() {
        val two = places.wilayas.take(2)
        val fire = "latitude,longitude,bright_ti4,scan,track,acq_date,acq_time,satellite,instrument,confidence,version,bright_ti5,frp,daynight\n"
        val s = Snapshot.parse(
            answer(
                """"fires":{"NOAA-20":{"at":5,"data":${org.json.JSONObject.quote(fire + "36.5,3.1,330,0.4,0.4,2026-12-15,0040,N20,VIIRS,n,2.0NRT,290,4.5,N\n36.5,3.1,330,0.4,0.4,2026-12-12,0040,N20,VIIRS,n,2.0NRT,290,4.5,N")}},"Suomi NPP":{"at":4,"data":${org.json.JSONObject.quote(fire)}}}""",
                """"quakes":{"at":5,"data":{"features":[]}}""",
                """"weather":{"at":5,"data":[${place(12.5)},${place(30.0)}]}""",
                """"air":{"at":5,"data":[{"current":{"dust":512.0}},{"current":{"dust":null}}]}""",
            ),
            two, snapshotTime, { true },
        )
        assertEquals("only the last 24 hours", 1, s.detections.size)
        assertEquals(5L, s.firesAt)
        assertNull(s.satellites.first { it.name == "Suomi NPP" }.newest)
        assertEquals(0, s.quakes!!.size)
        assertEquals(1, s.weather!![0].wilaya.code)
        assertEquals("yesterday is left out", 15.0, s.weather!![0].today.max, 0.0)
        assertEquals(512.0, s.weather!![0].dust!!, 0.0)
        assertNull("missing dust isn't zero", s.weather!![1].dust)
        assertEquals(listOf(Warning(Danger.RAIN, true)), s.weather!![1].tomorrow!!.warnings)
    }

    @Test fun `parts that never arrived are unknown, not empty`() {
        val s = Snapshot.parse(answer("\"fires\":{}"), places.wilayas, snapshotTime) { true }
        assertNull(s.firesAt)
        assertNull(s.quakes)
        assertNull(s.weather)
    }

    @Test fun `warnings follow the written limits`() {
        assertTrue(sky(day()).warnings.isEmpty())
        assertEquals(listOf(Warning(Danger.HEAT, true)), day(max = 46.0).warnings)
        assertEquals(listOf(Warning(Danger.WIND, false)), day(gust = 75.0).warnings)
        assertEquals(listOf(Warning(Danger.DUST, true)), sky(day(), dust = 1500.0).warnings)
        assertTrue(Warning(Danger.FIRE_WEATHER, true) in day(max = 35.0, driest = 20, gust = 55.0).warnings)
        assertEquals(Danger.STORM, day(code = 95).warnings.single().danger)
    }

    @Test fun `fire risk grows with heat, dryness and wind`() {
        assertEquals(1, day(max = 15.0, driest = 70).fireRisk)
        assertEquals(5, day(max = 43.0, driest = 12, gust = 65.0).fireRisk)
        assertEquals("rain", 1, day(max = 43.0, driest = 12, gust = 65.0, rain = 5.0).fireRisk)
        val rising = listOf(day(28.0, 45), day(32.0, 35), day(36.0, 25, 45.0), day(41.0, 15, 62.0)).map { it.fireRisk }
        assertEquals(rising.sorted(), rising)
    }

    @Test fun `alerts are for my wilaya, once`() {
        val now = 1797296040000
        fun fire(lat: Double, lng: Double) = PlacedSpot(
            Spot(SpotKind.POSSIBLE_FIRE, LatLng(lat, lng), now, now, 1, 5.0, listOf("NOAA-20"), Certainty.NORMAL), places.nearest(LatLng(lat, lng)),
        )
        fun quake(mag: Double, at: LatLng) = PlacedQuake(Quake("q$mag", at, mag, 10.0, now), null)
        val alerts = Alerts.pick(
            w16, listOf(fire(36.70, 3.1), fire(22.8, 5.5)),
            listOf(quake(3.5, LatLng(36.5, 3.3)), quake(2.0, w16.at), quake(6.0, LatLng(35.0, 8.0)), quake(4.0, LatLng(23.0, 5.0))),
            listOf(sky(day(max = 46.0), day(rain = 60.0, date = "2026-12-16"), day(max = 50.0))), now,
        )
        assertEquals(1, alerts.count { it is Alert.Fire })
        assertEquals(2, alerts.count { it is Alert.Tremor })
        assertEquals("today, and tomorrow when it is strong", 2, alerts.count { it is Alert.Sky })
        assertEquals(alerts.map { it.key }, alerts.map { it.key }.distinct())
    }

    private fun report(id: String, yes: Int = 0, time: Long = 1000) = Report(id, ReportKind.WATER, "", LatLng(36.7, 3.1), time, time, yes)

    @Test fun `reports are read, and unknown kinds don't break the list`() {
        val list = Report.read("""[{"id":"a","kind":"WATER","text":"depuis \"8h\"","lat":36.723,"lng":3.169,"at":5,"last":7,"yes":2},{"id":"b","kind":"SOMETHING_NEW","text":"","lat":1,"lng":1,"at":1,"last":1,"yes":0}]""")
        assertEquals(1, list.size)
        assertEquals(Report("a", ReportKind.WATER, "depuis \"8h\"", LatLng(36.723, 3.169), 5, 7, 2), list[0])
    }

    @Test fun `what I just did shows until the server's list has it`() {
        val mine = report("new", yes = 1)
        fun done(r: Report?, id: String = "new") = mapOf(id to Report.Done(r, 100_000))
        assertEquals(listOf("new", "a"), Report.merge(listOf(report("a")), done(mine), 160_000).map { it.id })
        assertEquals("an older count doesn't undo my answer", 1, Report.merge(listOf(report("new", 0)), done(mine), 160_000).single().yes)
        assertEquals("a newer count wins", 3, Report.merge(listOf(report("new", 3)), done(mine), 160_000).single().yes)
        assertEquals("a deleted one stays away", 0, Report.merge(listOf(report("a")), done(null, "a"), 160_000).size)
        assertEquals("not for ever", 0, Report.merge(emptyList(), done(mine), 100_000 + 6 * 60_000).size)
    }

    @Test fun `only confirmed reports alert`() {
        val alerts = Alerts.pick(w16, emptyList(), emptyList(), emptyList(), 0, listOf(report("a", 1), report("b", 2)))
        assertEquals(listOf("report:b"), alerts.map { it.key })
    }

    @Test fun `useful places are read and sorted by distance`() {
        val places = UsefulPlaces.parse("PHARMACY\t36.7\t3.1\tAmel\t\t021000000\t1\nPHARMACY\t36.71\t3.1\t\tالأمل\t\t\nPOLICE\t36.7\t3.1\t\t\t\t\nNEW_KIND\t1\t1\t\t\t\t\n")
        val near = places.nearest(UsefulKind.PHARMACY, LatLng(36.712, 3.1), 5)
        assertEquals(listOf("الأمل", ""), near.map { it.first.nameAr })
        assertTrue(near[1].first.always)
        assertEquals(1, places.of(UsefulKind.POLICE).size)
    }

    @Test fun `the places in the app are complete and in Algeria`() {
        val places = UsefulPlaces.parse(java.io.File("src/main/assets/useful.tsv").readText())
        assertTrue(places.of(UsefulKind.HOSPITAL).size > 500)
        assertTrue(places.of(UsefulKind.PHARMACY).size > 2000)
        UsefulKind.entries.flatMap(places::of).forEach { assertTrue("${it.at}", it.at.lat in 18.5..37.6 && it.at.lng in -9.0..12.5) }
        assertTrue("Algiers has a pharmacy close by", places.nearest(UsefulKind.PHARMACY, LatLng(36.765, 3.055), 1).single().second < 2)
    }

    @Test fun `cold winter evenings warn about heaters, not every hour`() {
        fun at(time: String) = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").apply { timeZone = java.util.TimeZone.getTimeZone("Africa/Algiers") }.parse(time)!!.time
        fun cold(time: String, min: Double) =
            Alerts.pick(w16, emptyList(), emptyList(), listOf(sky(day(), day().copy(min = min))), at(time)).filterIsInstance<Alert.Cold>()
        assertEquals(1, cold("2026-12-17 19:00", 2.0).size)
        assertEquals("not in the morning", 0, cold("2026-12-17 09:00", 2.0).size)
        assertEquals("not when mild", 0, cold("2026-12-17 19:00", 9.0).size)
        assertEquals("not in summer", 0, cold("2026-07-17 19:00", 2.0).size)
        assertEquals("one warning for a cold spell", cold("2026-12-17 19:00", 2.0)[0].key, cold("2026-12-17 22:00", 1.0)[0].key)
    }
}
