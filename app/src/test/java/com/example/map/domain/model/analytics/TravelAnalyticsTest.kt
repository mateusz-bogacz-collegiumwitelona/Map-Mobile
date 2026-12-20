package com.example.map.domain.model.analytics

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TravelAnalyticsTest {

    @Test
    fun hasDataIsFalseWhenAllMetricsAreZero() {
        val analytics = TravelAnalytics(
            totalTrips = 0,
            totalDistanceKm = 0.0,
            transportDistances = TransportDistances(),
            visitedCountriesCount = 0,
            uniquePlacesCount = 0
        )

        assertFalse(analytics.hasData)
    }

    @Test
    fun hasDataIsTrueWhenDistanceExistsWithoutCompletedTrips() {
        val analytics = TravelAnalytics(
            totalTrips = 0,
            totalDistanceKm = 0.0,
            transportDistances = TransportDistances(carKm = 12.5),
            visitedCountriesCount = 0,
            uniquePlacesCount = 0
        )

        assertTrue(analytics.hasData)
        assertTrue(analytics.transportDistances.totalKm == 12.5)
    }

    @Test
    fun hasDataIsTrueWhenOnlyPlacesOrCountriesExist() {
        val placesOnly = TravelAnalytics(
            totalTrips = 0,
            totalDistanceKm = 0.0,
            transportDistances = TransportDistances(),
            visitedCountriesCount = 0,
            uniquePlacesCount = 1
        )
        val countriesOnly = placesOnly.copy(
            uniquePlacesCount = 0,
            visitedCountriesCount = 1
        )

        assertTrue(placesOnly.hasData)
        assertTrue(countriesOnly.hasData)
    }
}
