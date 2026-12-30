package com.example.map.data.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class CountriesAssetTest {
    private val assetFile = File("src/main/assets/countries.geojson")
    private val shapes by lazy { parseCountryShapes(assetFile.readText()) }

    @Test
    fun containsEveryCountryTheApiCanReport() {
        assertEquals(237, shapes.size)
        listOf("PL", "DE", "FR", "GB", "US", "RU", "CN", "BR", "AU", "NZ", "FJ", "JP").forEach { code ->
            assertTrue("$code is missing", code in shapes)
        }
    }

    @Test
    fun everyOutlineIsAClosedRing() {
        shapes.values.flatMap { it.polygons }.forEach { polygon ->
            assertTrue(polygon.outline.size >= 4)
            assertEquals(polygon.outline.first(), polygon.outline.last())
        }
    }

    @Test
    fun polandIsWhereItShouldBe() {
        val points = shapes.getValue("PL").polygons.flatMap { it.outline }

        assertTrue(points.all { it.latitude in 48.9..55.0 && it.longitude in 14.0..24.2 })
    }

    @Test
    fun staysSmallEnoughToShipInTheApp() {
        assertTrue("countries.geojson is ${assetFile.length()} bytes", assetFile.length() < 1_500_000)
    }
}
