package com.example.map.ui.travelmap

import androidx.test.platform.app.InstrumentationRegistry
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapCountry
import com.example.map.domain.model.travelmap.TravelMapSegment
import com.example.map.domain.model.travelmap.TravelMapTrip
import java.io.File

internal fun emptyTestStyle(): String {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val file = File(context.cacheDir, "travel_map_test_style.json")
    file.writeText("""{"version":8,"sources":{},"layers":[]}""")
    return "file://${file.absolutePath}"
}

internal val berlinTrip =
    TravelMapTrip(
        tripId = "trip-berlin",
        title = "Majówka w Berlinie",
        startDate = "2024-05-01T00:00:00Z",
        endDate = "2024-05-05T00:00:00Z",
        totalDistanceKm = 573.4,
        segments =
            listOf(
                TravelMapSegment(
                    segmentId = "segment-1",
                    orderIndex = 0,
                    transportType = TripTransportType.TRAIN,
                    isFallbackRoute = false,
                    points = listOf(GeoPoint(52.2297, 21.0122), GeoPoint(52.52, 13.405)),
                ),
                TravelMapSegment(
                    segmentId = "segment-2",
                    orderIndex = 1,
                    transportType = TripTransportType.PLANE,
                    isFallbackRoute = true,
                    points = listOf(GeoPoint(52.52, 13.405), GeoPoint(48.8566, 2.3522)),
                ),
            ),
    )

internal val polandAndGermany =
    listOf(
        TravelMapCountry(isoCode = "PL", tripCount = 3, firstVisitedAt = "2023-02-10T00:00:00Z", lastVisitedAt = "2024-05-05T00:00:00Z"),
        TravelMapCountry(isoCode = "DE", tripCount = 1, firstVisitedAt = "2024-05-01T00:00:00Z", lastVisitedAt = "2024-05-05T00:00:00Z"),
    )

internal val berlinMap = TravelMap(countries = polandAndGermany, trips = listOf(berlinTrip))

internal val emptyMap = TravelMap(countries = emptyList(), trips = emptyList())
