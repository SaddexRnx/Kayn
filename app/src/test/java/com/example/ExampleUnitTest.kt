package com.example

import com.example.data.api.NasaFirmsRepository
import com.example.geo.AlgeriaMapData
import com.example.geo.WilayaBoundariesData
import org.junit.Assert.*
import org.junit.Test

/**
 * Unit tests for NASA FIRMS CSV parsing, Wilaya Boundary GeoJSON data, and high-zoom math.
 */
class ExampleUnitTest {

    @Test
    fun testWilayaBoundariesLoaded() {
        val boundaries = WilayaBoundariesData.allWilayaBoundaries
        assertTrue("Wilaya boundaries list should not be empty", boundaries.isNotEmpty())
        assertTrue("Should include major wilayas like Algiers (16)", boundaries.any { it.code == 16 })
        assertTrue("Should include Oran (31)", boundaries.any { it.code == 31 })
        assertTrue("Should include Constantine (25)", boundaries.any { it.code == 25 })
        assertTrue("Should include Tizi Ouzou (15)", boundaries.any { it.code == 15 })

        for (boundary in boundaries) {
            assertTrue("Polygon should have at least 3 vertices for ${boundary.nameFr}", boundary.polygon.size >= 3)
            assertTrue("Center latitude should be in Algeria range", boundary.centerLat in 18.0..38.0)
            assertTrue("Center longitude should be in Algeria range", boundary.centerLng in -9.0..13.0)
        }
    }

    @Test
    fun testNasaFirmsCsvParsing() {
        val sampleCsv = """
            latitude,longitude,bright_ti4,scan,track,acq_date,acq_time,satellite,instrument,confidence,version,bright_ti5,frp,daynight
            36.7118,4.0459,345.8,0.375,0.375,2026-08-29,1345,N,VIIRS,nominal,2.0NRT,295.4,32.4,D
            35.6987,-0.6349,328.2,0.375,0.375,2026-08-29,1345,N,VIIRS,high,2.0NRT,290.1,18.6,D
        """.trimIndent()

        val detections = NasaFirmsRepository.parseFirmsCsv(sampleCsv, "VIIRS_NOAA20_NRT")
        assertEquals(2, detections.size)

        val first = detections[0]
        assertEquals(36.7118, first.latitude, 0.0001)
        assertEquals(4.0459, first.longitude, 0.0001)
        assertEquals(345.8, first.brightnessKelvin, 0.01)
        assertEquals(32.4, first.fireRadiativePowerMw, 0.01)
        assertEquals("VIIRS_NOAA20_NRT", first.instrument)
        assertEquals("D", first.dayNight)
    }

    @Test
    fun testHighZoomLimits() {
        assertEquals(18.5f, AlgeriaMapData.MAX_ZOOM, 0.01f)
        assertTrue(AlgeriaMapData.MAX_ZOOM >= 18.0f)
    }
}
