package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.trip.TripDetailsResponse
import com.example.map.data.remote.dto.response.trip.TripDetailsSegmentResponse
import com.example.map.data.remote.dto.response.trip.TripPointResponse
import com.example.map.data.remote.dto.response.trip.TripRouteCoordinateResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripRouteSegmentResponse
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripWaypoint
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TripMapperTest {
    @Test
    fun mapsAndSortsTripRouteSegments() {
        val response =
            TripRouteResponse(
                tripId = "trip-1",
                title = "Wyjazd",
                startDate = "2026-05-01T00:00:00Z",
                segments =
                    listOf(
                        TripRouteSegmentResponse(
                            segmentId = "segment-2",
                            orderIndex = 1,
                            transportType = "train",
                            distanceKm = 250.0,
                            isFallbackRoute = false,
                            originName = "Warszawa",
                            destinationName = "Gdańsk",
                            coordinates =
                                listOf(
                                    TripRouteCoordinateResponse(52.2297, 21.0122),
                                    TripRouteCoordinateResponse(54.3520, 18.6466),
                                ),
                        ),
                        TripRouteSegmentResponse(
                            segmentId = "segment-1",
                            orderIndex = 0,
                            transportType = "car",
                            distanceKm = 300.0,
                            isFallbackRoute = true,
                            originName = "Wrocław",
                            destinationName = "Warszawa",
                            coordinates =
                                listOf(
                                    TripRouteCoordinateResponse(51.1079, 17.0385),
                                    TripRouteCoordinateResponse(52.2297, 21.0122),
                                ),
                        ),
                    ),
            )

        val result = response.toDomain()

        assertEquals("trip-1", result.tripId)
        assertEquals(
            listOf("segment-1", "segment-2"),
            result.segments.map { it.segmentId },
        )
        assertEquals(TripTransportType.CAR, result.segments[0].transportType)
        assertEquals(300.0, result.segments[0].distanceKm, 0.0)
        assertTrue(result.segments[0].isFallbackRoute)
        assertEquals(
            listOf(
                GeoPoint(51.1079, 17.0385),
                GeoPoint(52.2297, 21.0122),
            ),
            result.segments[0].coordinates,
        )
        assertEquals(TripTransportType.TRAIN, result.segments[1].transportType)
    }

    @Test
    fun readsWaypointsFromDetailsInOrder() {
        val waypoints =
            detailsResponse(
                TripRouteCoordinateResponse(50.8661, 20.6286),
                TripRouteCoordinateResponse(50.0614, 19.9372),
            ).toDomain()
                .draft
                .segments
                .single()
                .waypoints

        assertEquals(
            listOf(
                TripWaypoint(id = 1L, point = GeoPoint(50.8661, 20.6286)),
                TripWaypoint(id = 2L, point = GeoPoint(50.0614, 19.9372)),
            ),
            waypoints,
        )
    }

    @Test
    fun sendsTheSameWaypointsBackWhenTheTripIsEdited() {
        val request =
            detailsResponse(
                TripRouteCoordinateResponse(50.866077, 20.628568),
                TripRouteCoordinateResponse(50.0614, 19.9372),
            ).toDomain().draft.toRequest()

        assertEquals(
            """[{"latitude":50.866077,"longitude":20.628568},{"latitude":50.0614,"longitude":19.9372}]""",
            Json.encodeToString(request.segments.single().waypoints),
        )
    }

    @Test
    fun sendsNoWaypointsForOtherTransportTypesOrEmptyLists() {
        val segment =
            detailsResponse(TripRouteCoordinateResponse(50.8661, 20.6286))
                .toDomain()
                .draft.segments
                .single()
        val draft =
            TripDraft(
                title = "Wyjazd",
                description = null,
                startDateMillis = 0L,
                endDateMillis = null,
                segments =
                    listOf(
                        segment.copy(transportType = TripTransportType.TRAIN),
                        segment.copy(waypoints = emptyList()),
                    ),
            )

        assertEquals(listOf(null, null), draft.toRequest().segments.map { it.waypoints })
    }

    private fun detailsResponse(vararg waypoints: TripRouteCoordinateResponse) =
        TripDetailsResponse(
            id = "trip-1",
            title = "Wyjazd",
            startDate = "2026-05-01T00:00:00Z",
            segments =
                listOf(
                    TripDetailsSegmentResponse(
                        orderIndex = 0,
                        segmentId = "segment-1",
                        transportType = "Car",
                        origin = TripPointResponse("1", "Warszawa", 52.2297, 21.0122),
                        destination = TripPointResponse("2", "Zakopane", 49.2992, 19.9496),
                        waypoints = waypoints.toList(),
                    ),
                ),
        )
}
