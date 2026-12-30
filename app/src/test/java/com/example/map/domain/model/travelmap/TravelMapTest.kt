package com.example.map.domain.model.travelmap

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar

class TravelMapTest {
    @Test
    fun addsUpTheDistanceOfEveryTrip() {
        assertEquals(350.5, map("2024-01-01", "2023-01-01", distances = listOf(100.25, 250.25)).totalDistanceKm, 0.0001)
    }

    @Test
    fun listsEachTripYearOnceNewestFirst() {
        assertEquals(listOf(2024, 2023), map("2023-05-01T00:00:00", "2024-01-01T00:00:00", "2023-12-31T00:00:00").tripYears)
    }

    @Test
    fun leavesOutYearsTheApiCannotFilterBy() {
        val tooLate = Calendar.getInstance().get(Calendar.YEAR) + 2

        assertEquals(listOf(2020), map("1949-01-01", "$tooLate-01-01", "not a date", "2020-02-02").tripYears)
    }

    private fun map(
        vararg startDates: String,
        distances: List<Double> = startDates.map { 0.0 },
    ): TravelMap =
        TravelMap(
            countries = emptyList(),
            trips =
                startDates.mapIndexed { index, startDate ->
                    TravelMapTrip(
                        tripId = "trip-$index",
                        title = "",
                        startDate = startDate,
                        endDate = null,
                        totalDistanceKm = distances[index],
                        segments = emptyList(),
                    )
                },
        )
}
