package com.example.map.ui.components.map

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDraft
import org.junit.Assert.assertEquals
import org.junit.Test

class TripMapDataTest {

    @Test
    fun savedRoutesAreMatchedBySegmentIdAfterReordering() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val krakow = place("krakow", "Kraków", 50.06, 19.94)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)

        val routeA = listOf(
            GeoPoint(52.23, 21.01),
            GeoPoint(50.06, 19.94)
        )
        val routeB = listOf(
            GeoPoint(50.06, 19.94),
            GeoPoint(52.52, 13.40)
        )

        val segments = listOf(
            TripSegmentDraft(
                id = 2L,
                serverSegmentId = "segment-b",
                origin = krakow,
                destination = berlin
            ),
            TripSegmentDraft(
                id = 1L,
                serverSegmentId = "segment-a",
                origin = warsaw,
                destination = krakow
            )
        )

        val savedRoutes = listOf(
            route("segment-a", orderIndex = 0, coordinates = routeA),
            route("segment-b", orderIndex = 1, coordinates = routeB)
        )

        val lines = tripSegmentsToMapLines(segments, savedRoutes)

        assertEquals(routeB, lines[0].points)
        assertEquals(routeA, lines[1].points)
    }

    @Test
    fun usesCalculatedGeometryWhenSavedRouteWasInvalidated() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)

        val segment = TripSegmentDraft(
            id = 1L,
            serverSegmentId = "segment-a",
            origin = warsaw,
            destination = berlin,
            transportType = TripTransportType.CAR
        )

        val lines = tripSegmentsToMapLines(
            segments = listOf(segment),
            savedRouteSegments = emptyList()
        )

        assertEquals(
            listOf(
                GeoPoint(52.23, 21.01),
                GeoPoint(52.52, 13.40)
            ),
            lines.single().points
        )
    }

    private fun place(
        id: String,
        name: String,
        latitude: Double,
        longitude: Double
    ) = PlaceOption(
        id = id,
        name = name,
        countryName = "Test",
        countryCode = "XX",
        latitude = latitude,
        longitude = longitude
    )

    private fun route(
        segmentId: String,
        orderIndex: Int,
        coordinates: List<GeoPoint>
    ) = TripRouteSegment(
        segmentId = segmentId,
        orderIndex = orderIndex,
        transportType = TripTransportType.CAR,
        distanceKm = 100.0,
        isFallbackRoute = false,
        originName = "Origin",
        destinationName = "Destination",
        coordinates = coordinates
    )
}