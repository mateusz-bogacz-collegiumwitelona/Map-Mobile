package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.trip.TravelMapCountryResponse
import com.example.map.data.remote.dto.response.trip.TravelMapResponse
import com.example.map.data.remote.dto.response.trip.TravelMapSegmentResponse
import com.example.map.data.remote.dto.response.trip.TravelMapTripResponse
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapCountry
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.domain.model.travelmap.TravelMapSegment
import com.example.map.domain.model.travelmap.TravelMapTrip
import org.junit.Assert.assertEquals
import org.junit.Test

class TravelMapMapperTest {
    @Test
    fun mapsTripsWithTheirSegmentsInRouteOrder() {
        val response =
            TravelMapResponse(
                trips =
                    listOf(
                        TravelMapTripResponse(
                            tripId = "trip-1",
                            title = "Majówka",
                            startDate = "2024-05-01T00:00:00Z",
                            endDate = "2024-05-05T00:00:00Z",
                            totalDistanceKm = 1234.5,
                            segments =
                                listOf(
                                    segment(id = "second", orderIndex = 1, transportType = "plane"),
                                    segment(id = "first", orderIndex = 0, transportType = "Car"),
                                ),
                        ),
                    ),
            )

        assertEquals(
            TravelMap(
                countries = emptyList(),
                trips =
                    listOf(
                        TravelMapTrip(
                            tripId = "trip-1",
                            title = "Majówka",
                            startDate = "2024-05-01T00:00:00Z",
                            endDate = "2024-05-05T00:00:00Z",
                            totalDistanceKm = 1234.5,
                            segments =
                                listOf(
                                    TravelMapSegment(
                                        segmentId = "first",
                                        orderIndex = 0,
                                        transportType = TripTransportType.CAR,
                                        isFallbackRoute = false,
                                        points = warsawBerlin,
                                    ),
                                    TravelMapSegment(
                                        segmentId = "second",
                                        orderIndex = 1,
                                        transportType = TripTransportType.PLANE,
                                        isFallbackRoute = false,
                                        points = warsawBerlin,
                                    ),
                                ),
                        ),
                    ),
            ),
            response.toDomain(),
        )
    }

    @Test
    fun mapsUnknownTransportTypesToOther() {
        val trip = tripWith(segment(id = "boat", orderIndex = 0, transportType = "Boat"))

        assertEquals(
            TripTransportType.OTHER,
            trip.toDomain().trips.single().segments.single().transportType,
        )
    }

    @Test
    fun keepsSegmentsWithABrokenPolylineWithoutPoints() {
        val trip =
            tripWith(
                segment(id = "broken", orderIndex = 0, transportType = "Train", encodedPolyline = "_p~iF"),
            )

        val mapped = trip.toDomain().trips.single().segments.single()

        assertEquals("broken", mapped.segmentId)
        assertEquals(emptyList<GeoPoint>(), mapped.points)
    }

    @Test
    fun normalizesCountryCodesAndDropsInvalidOnes() {
        val response =
            TravelMapResponse(
                visitedCountries =
                    listOf(
                        country(" pl ", tripCount = 3),
                        country("-99", tripCount = 1),
                        country("POL", tripCount = 1),
                        country("", tripCount = 1),
                        country("D3", tripCount = 1),
                        country("de", tripCount = 2),
                        country("PL", tripCount = 9),
                    ),
            )

        assertEquals(
            listOf(
                TravelMapCountry(
                    isoCode = "PL",
                    tripCount = 3,
                    firstVisitedAt = "2023-01-01T00:00:00Z",
                    lastVisitedAt = "2024-01-01T00:00:00Z",
                ),
                TravelMapCountry(
                    isoCode = "DE",
                    tripCount = 2,
                    firstVisitedAt = "2023-01-01T00:00:00Z",
                    lastVisitedAt = "2024-01-01T00:00:00Z",
                ),
            ),
            response.toDomain().countries,
        )
    }

    @Test
    fun mapsApiErrors() {
        assertEquals(TravelMapError.NOT_FOUND, mapTravelMapError(404, "COMMON_002"))
        assertEquals(TravelMapError.NOT_FOUND, mapTravelMapError(404, null))
        assertEquals(TravelMapError.RATE_LIMITED, mapTravelMapError(429, "COMMON_005"))
        assertEquals(TravelMapError.RATE_LIMITED, mapTravelMapError(429, null))
        assertEquals(TravelMapError.UNAUTHORIZED, mapTravelMapError(401, null))
        assertEquals(TravelMapError.UNAUTHORIZED, mapTravelMapError(403, null))
        assertEquals(TravelMapError.UNKNOWN, mapTravelMapError(400, "COMMON_003"))
        assertEquals(TravelMapError.UNKNOWN, mapTravelMapError(500, null))
    }

    private fun tripWith(segment: TravelMapSegmentResponse): TravelMapResponse =
        TravelMapResponse(
            trips =
                listOf(
                    TravelMapTripResponse(
                        tripId = "trip",
                        startDate = "2024-01-01T00:00:00Z",
                        segments = listOf(segment),
                    ),
                ),
        )

    private fun segment(
        id: String,
        orderIndex: Int,
        transportType: String,
        encodedPolyline: String = WARSAW_BERLIN,
    ): TravelMapSegmentResponse =
        TravelMapSegmentResponse(
            segmentId = id,
            orderIndex = orderIndex,
            transportType = transportType,
            encodedPolyline = encodedPolyline,
        )

    private fun country(
        isoCode: String,
        tripCount: Int,
    ): TravelMapCountryResponse =
        TravelMapCountryResponse(
            isoCode = isoCode,
            tripCount = tripCount,
            firstVisitedAt = "2023-01-01T00:00:00Z",
            lastVisitedAt = "2024-01-01T00:00:00Z",
        )

    private companion object {
        const val WARSAW_BERLIN = "sbx}Hg}f_Ckuw@~wlm@"
        val warsawBerlin = listOf(GeoPoint(52.2297, 21.0122), GeoPoint(52.52, 13.405))
    }
}
