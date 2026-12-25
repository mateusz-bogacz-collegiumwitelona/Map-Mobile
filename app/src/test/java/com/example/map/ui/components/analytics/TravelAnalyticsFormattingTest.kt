package com.example.map.ui.components.analytics

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class TravelAnalyticsFormattingTest {

    @Test
    fun formatsZeroAndPositiveDistancesWithOneDecimal() {
        assertEquals(
            String.format(Locale.getDefault(), "%.1f km", 0.0),
            formatDistanceKm(0.0)
        )
        assertEquals(
            String.format(Locale.getDefault(), "%.1f km", 1234.56),
            formatDistanceKm(1234.56)
        )
        assertEquals(
            String.format(Locale.getDefault(), "%.1f km", 0.05),
            formatDistanceKm(0.05)
        )
    }

    @Test
    fun clampsNegativeAndNonFiniteDistancesToZero() {
        val expected = String.format(Locale.getDefault(), "%.1f km", 0.0)

        assertEquals(expected, formatDistanceKm(-15.0))
        assertEquals(expected, formatDistanceKm(Double.NaN))
        assertEquals(expected, formatDistanceKm(Double.POSITIVE_INFINITY))
        assertEquals(expected, formatDistanceKm(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun computesTransportShareWithinZeroToOne() {
        assertEquals(0.25f, transportShare(25.0, 100.0), 0.0001f)
        assertEquals(0f, transportShare(0.0, 100.0), 0.0001f)
        assertEquals(0f, transportShare(10.0, 0.0), 0.0001f)
        assertEquals(0f, transportShare(-10.0, 100.0), 0.0001f)
        assertEquals(0f, transportShare(Double.NaN, 100.0), 0.0001f)
        assertEquals(0f, transportShare(10.0, Double.NaN), 0.0001f)
        assertEquals(1f, transportShare(150.0, 100.0), 0.0001f)
    }
}
