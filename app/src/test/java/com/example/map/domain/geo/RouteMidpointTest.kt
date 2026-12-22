package com.example.map.domain.geo

import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class RouteMidpointTest {
    @Test
    fun straightLineHasItsMidpointHalfway() {
        val midpoint = RouteMidpoint.of(listOf(GeoPoint(0.0, 10.0), GeoPoint(0.0, 30.0)))

        assertPoint(GeoPoint(0.0, 20.0), midpoint)
    }

    @Test
    fun midpointLiesOnTheLineDrawnOnTheMap() {
        val midpoint = RouteMidpoint.of(listOf(GeoPoint(0.0, 0.0), GeoPoint(60.0, 60.0)))

        assertPoint(GeoPoint(35.2644, 30.0), midpoint)
    }

    @Test
    fun unevenPointsDoNotMoveTheMidpoint() {
        val midpoint =
            RouteMidpoint.of(
                listOf(0.0, 1.0, 2.0, 3.0, 20.0).map { GeoPoint(0.0, it) },
            )

        assertPoint(GeoPoint(0.0, 10.0), midpoint)
    }

    @Test
    fun routeAcrossTheDateLineHasItsMidpointNearTheDateLine() {
        val midpoint = RouteMidpoint.of(listOf(GeoPoint(0.0, 170.0), GeoPoint(0.0, -170.0)))

        assertEquals(180.0, abs(requireNotNull(midpoint).longitude), 1e-6)
    }

    @Test
    fun repeatedPointsAndPolesDoNotBreakTheResult() {
        val warsaw = GeoPoint(52.23, 21.01)

        assertEquals(warsaw, RouteMidpoint.of(listOf(warsaw, warsaw)))
        assertNull(RouteMidpoint.of(emptyList()))
        assertTrue(
            requireNotNull(RouteMidpoint.of(listOf(GeoPoint(-90.0, 0.0), GeoPoint(90.0, 0.0)))).latitude.isFinite(),
        )
    }

    private fun assertPoint(
        expected: GeoPoint,
        actual: GeoPoint?,
    ) {
        assertEquals(expected.latitude, requireNotNull(actual).latitude, 1e-3)
        assertEquals(expected.longitude, actual.longitude, 1e-3)
    }
}
