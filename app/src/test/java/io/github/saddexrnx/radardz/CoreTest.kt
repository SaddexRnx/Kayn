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
    private val view = MapView(LatLng(29.5, 3.0), 5.3, 1080.0, 2000.0, 2.0)
    private val head = "latitude,longitude,bright_ti4,scan,track,acq_date,acq_time,satellite,confidence,version,bright_ti5,frp,daynight\n"

    private fun at(lat: Double, lng: Double, power: Double = 5.0, time: Long = 0, sat: String = "NOAA-20") =
        Detection(LatLng(lat, lng), time, sat, Certainty.NORMAL, power)

    @Test fun `the ground follows the finger`() {
        val algiers = LatLng(36.75, 3.05)
        val before = view.toScreen(algiers)
        val after = view.pan(100.0, 40.0).toScreen(algiers)
        assertEquals(before.x + 100, after.x, 0.5)
        assertEquals(before.y + 40, after.y, 0.5)
    }

    @Test fun `many small drags add up`() {
        val p = LatLng(33.0, 3.0)
        var v = view
        repeat(10) { v = v.pan(10.0, 0.0) }
        assertEquals(view.toScreen(p).x + 100, v.toScreen(p).x, 0.5)
    }

    @Test fun `zooming keeps the place under the fingers`() {
        val place = view.toLatLng(300.0, 800.0)
        val s = view.zoomBy(2.0, 300.0, 800.0)
        assertEquals(6.3, s.zoom, 1e-9)
        assertEquals(300.0, s.toScreen(place).x, 0.5)
        assertEquals(800.0, s.toScreen(place).y, 0.5)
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
}
