package com.example.map.ui.components.travelmap

import org.junit.Assert.assertEquals
import org.junit.Test

class TravelMapFormattingTest {
    @Test
    fun countsCountriesWithPolishPlurals() {
        assertEquals(
            listOf("0 krajów", "1 kraj", "2 kraje", "4 kraje", "5 krajów", "12 krajów", "14 krajów", "22 kraje", "25 krajów", "112 krajów"),
            listOf(0, 1, 2, 4, 5, 12, 14, 22, 25, 112).map(::formatCountryCount),
        )
    }

    @Test
    fun countsTripsWithPolishPlurals() {
        assertEquals(
            listOf("1 podróż", "3 podróże", "5 podróży", "13 podróży", "23 podróże"),
            listOf(1, 3, 5, 13, 23).map(::formatTripCount),
        )
    }

    @Test
    fun summaryShowsCountriesAndWholeKilometres() {
        assertEquals("3 kraje • 1\u00A0235 km", formatTravelMapSummary(countryCount = 3, distanceKm = 1234.6))
        assertEquals("0 krajów • 0 km", formatTravelMapSummary(countryCount = 0, distanceKm = Double.NaN))
    }

    @Test
    fun showsApiDatesTheSameWayAsTheTripList() {
        assertEquals("01.05.24", formatTravelMapDate("2024-05-01T00:00:00Z"))
        assertEquals("01.05.24 – 05.05.24", formatTravelMapDateRange("2024-05-01T00:00:00Z", "2024-05-05T00:00:00Z"))
        assertEquals("01.05.24 – Trwa", formatTravelMapDateRange("2024-05-01T00:00:00Z", null))
        assertEquals("soon", formatTravelMapDate("soon"))
    }

    @Test
    fun namesCountriesInPolish() {
        assertEquals("Polska", countryDisplayName("PL"))
        assertEquals("Niemcy", countryDisplayName("DE"))
        assertEquals("XX", countryDisplayName("XX"))
    }
}
