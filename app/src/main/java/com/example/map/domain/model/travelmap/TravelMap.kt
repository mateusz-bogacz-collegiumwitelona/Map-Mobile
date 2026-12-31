package com.example.map.domain.model.travelmap

import java.util.Calendar

data class TravelMap(
    val countries: List<TravelMapCountry>,
    val trips: List<TravelMapTrip>,
) {
    val totalDistanceKm: Double
        get() = trips.sumOf { it.totalDistanceKm }

    val tripYears: List<Int>
        get() {
            val maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1
            return trips
                .mapNotNull {
                    it.startDate
                        .trim()
                        .take(YEAR_LENGTH)
                        .toIntOrNull()
                }.filter { it in MIN_YEAR..maxYear }
                .distinct()
                .sortedDescending()
        }

    private companion object {
        const val YEAR_LENGTH = 4
        const val MIN_YEAR = 1950
    }
}
