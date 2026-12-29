package com.example.map.domain.geo

import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoBoundsTest {
    private val wroclaw = GeoPoint(51.1079, 17.0385)
    private val warsaw = GeoPoint(52.2297, 21.0122)
    private val tokyo = GeoPoint(35.68, 139.69)
    private val losAngeles = GeoPoint(34.05, -118.24)

    @Test
    fun noPointsHaveNoBounds() {
        assertNull(GeoBounds.of(emptyList()))
    }

    @Test
    fun boundsOfNearbyPointsAreTheirMinimumAndMaximum() {
        val bounds = GeoBounds.of(listOf(warsaw, wroclaw))!!

        assertEquals(GeoBounds(52.2297, 51.1079, 17.0385, 21.0122), bounds)
        assertTrue(bounds.east <= 180.0)
    }

    @Test
    fun singlePointHasEmptyBounds() {
        assertEquals(GeoBounds(51.1079, 51.1079, 17.0385, 17.0385), GeoBounds.of(listOf(wroclaw)))
    }

    @Test
    fun pacificFlightBoundsCrossTheAntimeridianInsteadOfSpanningTheWorld() {
        val bounds = GeoBounds.of(GreatCircle.arc(tokyo, losAngeles))!!

        assertTrue(bounds.east > 180.0)
        assertEquals(139.69, bounds.west, 1e-9)
        assertEquals(-118.24 + 360.0, bounds.east, 1e-9)
        assertEquals(34.05, bounds.south, 1e-9)
        assertTrue(bounds.north > 45.0)
    }

    @Test
    fun boundsSpanningMoreThanHalfTheWorldStayUnwrappedWhenThatIsShorter() {
        val lisbon = GeoPoint(38.72, -9.14)
        val bounds = GeoBounds.of(listOf(lisbon, tokyo))!!

        assertEquals(-9.14, bounds.west, 1e-9)
        assertEquals(139.69, bounds.east, 1e-9)
        assertTrue(bounds.east <= 180.0)
    }

    @Test
    fun pointsOnBothSidesOfTheAntimeridianAreFramedTogether() {
        val fiji = GeoPoint(-17.71, 178.07)
        val samoa = GeoPoint(-13.76, -172.10)
        val bounds = GeoBounds.of(listOf(samoa, fiji))!!

        assertEquals(178.07, bounds.west, 1e-9)
        assertEquals(-172.10 + 360.0, bounds.east, 1e-9)
        assertTrue(bounds.east > 180.0)
    }
}
