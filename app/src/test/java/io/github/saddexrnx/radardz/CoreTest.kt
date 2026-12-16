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

    private fun day(temp: Double = 20.0, humidity: Int = 50, wind: Double = 10.0, max: Double = 22.0, gust: Double = 20.0, rain: Double = 0.0, code: Int = 1, dust: Double? = 20.0) =
        WilayaWeather(w16, temp, humidity, wind, max, gust, rain, code, dust)

    @Test fun `weather goes to the right wilaya and missing dust is not zero`() {
        val one = """{"current":{"temperature_2m":12.5,"relative_humidity_2m":80,"wind_speed_10m":9.1},"daily":{"temperature_2m_max":[15.0],"wind_gusts_10m_max":[31.0],"precipitation_sum":[2.5],"weather_code":[61]}}"""
        val two = one.replace("12.5", "30.0")
        val list = Weather.parse("[$one,$two]", """[{"current":{"dust":512.0}},{"current":{"dust":null}}]""", places.wilayas.take(2))
        assertEquals(1, list[0].wilaya.code)
        assertEquals(512.0, list[0].dust!!, 0.0)
        assertEquals(30.0, list[1].temperature, 0.0)
        assertNull(list[1].dust)
    }

    @Test fun `warnings follow the written limits`() {
        assertTrue(day().warnings.isEmpty())
        assertEquals(listOf(Warning(Danger.HEAT, true)), day(max = 46.0).warnings)
        assertEquals(listOf(Warning(Danger.WIND, false)), day(gust = 75.0).warnings)
        assertEquals(listOf(Warning(Danger.DUST, true)), day(dust = 1500.0).warnings)
        assertTrue(Warning(Danger.FIRE_WEATHER, true) in day(temp = 35.0, humidity = 20, wind = 35.0).warnings)
        assertEquals(Danger.STORM, day(code = 95).warnings.single().danger)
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
            listOf(day(max = 46.0)), now,
        )
        assertEquals(1, alerts.count { it is Alert.Fire })
        assertEquals(2, alerts.count { it is Alert.Tremor })
        assertEquals(1, alerts.count { it is Alert.Sky })
        assertEquals(alerts.map { it.key }, alerts.map { it.key }.distinct())
    }

    @Test fun `my reports survive closing the app`() {
        val r = Report(5, ReportKind.WATER, "Plus d'eau \"depuis\" hier\nrue 3", LatLng(36.7, 3.1), 7)
        assertEquals(listOf(r), Report.read(Report.write(listOf(r))))
        assertTrue(Report.read("broken").isEmpty())
    }
}
