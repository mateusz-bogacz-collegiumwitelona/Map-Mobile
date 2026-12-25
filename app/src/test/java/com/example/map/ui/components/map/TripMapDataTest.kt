package com.example.map.ui.components.map

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.geo.GreatCircle
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.model.trip.TripWaypoint
import com.example.map.ui.components.transport.style
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripMapDataTest {
    @Test
    fun savedRoutesAreMatchedBySegmentIdAfterReordering() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val krakow = place("krakow", "Kraków", 50.06, 19.94)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)

        val routeA =
            listOf(
                GeoPoint(52.23, 21.01),
                GeoPoint(50.06, 19.94),
            )
        val routeB =
            listOf(
                GeoPoint(50.06, 19.94),
                GeoPoint(52.52, 13.40),
            )

        val segments =
            listOf(
                TripSegmentDraft(
                    id = 2L,
                    serverSegmentId = "segment-b",
                    origin = krakow,
                    destination = berlin,
                ),
                TripSegmentDraft(
                    id = 1L,
                    serverSegmentId = "segment-a",
                    origin = warsaw,
                    destination = krakow,
                ),
            )

        val savedRoutes =
            listOf(
                route("segment-a", orderIndex = 0, coordinates = routeA),
                route("segment-b", orderIndex = 1, coordinates = routeB),
            )

        val lines = tripSegmentsToMapLines(segments, savedRoutes)

        assertEquals(routeB, lines[0].points)
        assertEquals(routeA, lines[1].points)
    }

    @Test
    fun usesCalculatedGeometryWhenSavedRouteWasInvalidated() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)

        val segment =
            TripSegmentDraft(
                id = 1L,
                serverSegmentId = "segment-a",
                origin = warsaw,
                destination = berlin,
                transportType = TripTransportType.CAR,
            )

        val lines =
            tripSegmentsToMapLines(
                segments = listOf(segment),
                savedRouteSegments = emptyList(),
            )

        assertEquals(
            listOf(
                GeoPoint(52.23, 21.01),
                GeoPoint(52.52, 13.40),
            ),
            lines.single().points,
        )
    }

    @Test
    fun skipsSegmentsWithInvalidCoordinates() {
        val valid = place("valid", "Wrocław", 51.1079, 17.0385)
        val invalid = place("invalid", "Błędne miejsce", 91.0, 181.0)
        val segment =
            TripSegmentDraft(
                id = 1L,
                origin = valid,
                destination = invalid,
            )

        assertTrue(
            tripSegmentsToMapLines(
                segments = listOf(segment),
                savedRouteSegments = emptyList(),
            ).isEmpty(),
        )
        assertEquals(
            listOf(GeoPoint(51.1079, 17.0385)),
            tripSegmentsToMapMarkers(listOf(segment)).map { it.point },
        )
    }

    @Test
    fun fallsBackWhenSavedRouteHasEmptyOrSingleCoordinate() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)
        val segment =
            TripSegmentDraft(
                id = 1L,
                serverSegmentId = "segment-a",
                origin = warsaw,
                destination = berlin,
            )

        val staleRoutes =
            listOf(
                route("segment-a", 0, emptyList()),
                route("segment-a", 0, listOf(GeoPoint(52.23, 21.01))),
            )

        staleRoutes.forEach { staleRoute ->
            val line =
                tripSegmentsToMapLines(
                    segments = listOf(segment),
                    savedRouteSegments = listOf(staleRoute),
                ).single()

            assertEquals(
                listOf(GeoPoint(52.23, 21.01), GeoPoint(52.52, 13.40)),
                line.points,
            )
        }
    }

    @Test
    fun ignoresSavedRoutesWhenSegmentIdIsDuplicated() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)
        val segment =
            TripSegmentDraft(
                id = 1L,
                serverSegmentId = "segment-a",
                origin = warsaw,
                destination = berlin,
            )

        val savedRoutes =
            listOf(
                route(
                    "segment-a",
                    0,
                    listOf(
                        GeoPoint(52.23, 21.01),
                        GeoPoint(51.0, 20.0),
                        GeoPoint(52.52, 13.40),
                    ),
                ),
                route(
                    "segment-a",
                    0,
                    listOf(
                        GeoPoint(52.23, 21.01),
                        GeoPoint(50.0, 18.0),
                        GeoPoint(52.52, 13.40),
                    ),
                ),
            )

        val line =
            tripSegmentsToMapLines(
                segments = listOf(segment),
                savedRouteSegments = savedRoutes,
            ).single()

        assertEquals(
            listOf(GeoPoint(52.23, 21.01), GeoPoint(52.52, 13.40)),
            line.points,
        )
    }

    @Test
    fun usesFreshRouteAndFallsBackForPartiallyStaleRoutes() {
        val wroclaw = place("wroclaw", "Wrocław", 51.1079, 17.0385)
        val warsaw = place("warsaw", "Warszawa", 52.2297, 21.0122)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)

        val segments =
            listOf(
                TripSegmentDraft(
                    id = 1L,
                    serverSegmentId = "segment-a",
                    origin = wroclaw,
                    destination = warsaw,
                ),
                TripSegmentDraft(
                    id = 2L,
                    serverSegmentId = "segment-b",
                    origin = warsaw,
                    destination = berlin,
                ),
            )

        val freshRoute =
            listOf(
                GeoPoint(51.1079, 17.0385),
                GeoPoint(51.8, 19.0),
                GeoPoint(52.2297, 21.0122),
            )

        val lines =
            tripSegmentsToMapLines(
                segments = segments,
                savedRouteSegments =
                    listOf(
                        route("segment-a", 0, freshRoute),
                        route("segment-b", 1, listOf(GeoPoint(52.2297, 21.0122))),
                    ),
            )

        assertEquals(freshRoute, lines[0].points)
        assertEquals(
            listOf(GeoPoint(52.2297, 21.0122), GeoPoint(52.52, 13.40)),
            lines[1].points,
        )
    }

    @Test
    fun linesUseTheStyleOfTheirTransportType() {
        val warsaw = place("warsaw", "Warszawa", 52.23, 21.01)
        val berlin = place("berlin", "Berlin", 52.52, 13.40)

        val segments =
            TripTransportType.entries.mapIndexed { index, type ->
                TripSegmentDraft(
                    id = index.toLong(),
                    origin = warsaw,
                    destination = berlin,
                    transportType = type,
                )
            }

        val lines = tripSegmentsToMapLines(segments, savedRouteSegments = emptyList())

        TripTransportType.entries.zip(lines).forEach { (type, line) ->
            if (type != TripTransportType.CAR) assertEquals(type.style.color, line.color)
            assertEquals(type.style.linePattern, line.pattern)
            assertEquals(type.style.icon, line.icon)
        }
    }

    @Test
    fun unsavedCarRouteGoesThroughWaypointsAndIsApproximate() {
        val line = tripSegmentsToMapLines(listOf(carWithWaypoint()), emptyList()).single()

        assertEquals(
            listOf(GeoPoint(52.23, 21.01), GeoPoint(50.06, 19.94), GeoPoint(52.52, 13.40)),
            line.points,
        )
        assertNotEquals(TransportType.CAR.style.color, line.color)
    }

    @Test
    fun savedCarRouteIsApproximateOnlyWhenTheApiFellBack() {
        val segment = carWithWaypoint().copy(serverSegmentId = "segment-1")
        val saved = route("segment-1", 0, listOf(GeoPoint(52.23, 21.01), GeoPoint(52.52, 13.40)))

        listOf(true, false).forEach { isFallback ->
            val line =
                tripSegmentsToMapLines(
                    listOf(segment),
                    listOf(saved.copy(isFallbackRoute = isFallback)),
                ).single()

            assertEquals(isFallback, line.color != TransportType.CAR.style.color)
        }
    }

    @Test
    fun otherTransportTypesAreNeverApproximate() {
        val saved =
            route("segment-1", 0, listOf(GeoPoint(52.23, 21.01), GeoPoint(52.52, 13.40)))
                .copy(isFallbackRoute = true)

        (TripTransportType.entries - TripTransportType.CAR).forEach { type ->
            val segment =
                carWithWaypoint().copy(
                    serverSegmentId = "segment-1",
                    transportType = type,
                    waypoints = emptyList(),
                )

            assertEquals(type.style.color, tripSegmentsToMapLines(listOf(segment), listOf(saved)).single().color)
            assertEquals(type.style.color, tripSegmentsToMapLines(listOf(segment), emptyList()).single().color)
        }
    }

    @Test
    fun flightSavedOnlyAsItsEndpointsIsDrawnAsAGreatCircleArc() {
        val tokyo = GeoPoint(35.68, 139.69)
        val losAngeles = GeoPoint(34.05, -118.24)
        val flight =
            TripSegmentDraft(
                id = 1L,
                serverSegmentId = "segment-1",
                origin = place("tyo", "Tokio", tokyo.latitude, tokyo.longitude),
                destination = place("lax", "Los Angeles", losAngeles.latitude, losAngeles.longitude),
                transportType = TripTransportType.PLANE,
            )
        val savedEndpoints =
            route("segment-1", 0, listOf(tokyo, losAngeles))
                .copy(transportType = TripTransportType.PLANE, isFallbackRoute = true)

        val line = tripSegmentsToMapLines(listOf(flight), listOf(savedEndpoints)).single()

        assertEquals(GreatCircle.arc(tokyo, losAngeles), line.points)
        assertEquals(line.points, tripSegmentsToMapLines(listOf(flight), emptyList()).single().points)
    }

    @Test
    fun waypointMarkersAreSmallerAndDrawnBelowPlaceMarkers() {
        val markers = tripSegmentsToMapMarkers(listOf(carWithWaypoint()))

        assertEquals(
            listOf(GeoPoint(50.06, 19.94), GeoPoint(52.23, 21.01), GeoPoint(52.52, 13.40)),
            markers.map { it.point },
        )
        assertTrue(markers[0].radius < markers[1].radius)
        assertEquals(markers.size, markers.map { it.id }.distinct().size)
    }

    private fun carWithWaypoint() =
        TripSegmentDraft(
            id = 1L,
            origin = place("warsaw", "Warszawa", 52.23, 21.01),
            destination = place("berlin", "Berlin", 52.52, 13.40),
            transportType = TripTransportType.CAR,
            waypoints = listOf(TripWaypoint(id = 1L, point = GeoPoint(50.06, 19.94))),
        )

    private fun place(
        id: String,
        name: String,
        latitude: Double,
        longitude: Double,
    ) = PlaceOption(
        id = id,
        name = name,
        countryName = "Test",
        countryCode = "XX",
        latitude = latitude,
        longitude = longitude,
    )

    private fun route(
        segmentId: String,
        orderIndex: Int,
        coordinates: List<GeoPoint>,
    ) = TripRouteSegment(
        segmentId = segmentId,
        orderIndex = orderIndex,
        transportType = TripTransportType.CAR,
        distanceKm = 100.0,
        isFallbackRoute = false,
        originName = "Origin",
        destinationName = "Destination",
        coordinates = coordinates,
    )
}
