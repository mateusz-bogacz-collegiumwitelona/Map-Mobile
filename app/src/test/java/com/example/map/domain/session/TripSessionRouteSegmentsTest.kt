package com.example.map.domain.session

import FakePlaceSearchRepository
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.testing.FakeTripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.time.Instant

class TripSessionRouteSegmentsTest {
    private val repository = FakeTripRepository()
    private val session = TripSession(repository, FakePlaceSearchRepository())

    @Test
    fun returnsTheSegmentsOfTheMatchingTrip() =
        runTest {
            val trip = tripStartingAt("2026-05-01T10:00:00Z")
            val segment = routeSegment("segment-1")
            repository.tripRoutes += TripRoute("another-trip", listOf(routeSegment("segment-2")))
            repository.tripRoutes += TripRoute(trip.id, listOf(segment))

            assertEquals(listOf(segment), session.getRouteSegmentsOrNull(trip))
        }

    @Test
    fun requestsTheUtcYearOfTheTripStart() =
        runTest {
            session.getRouteSegmentsOrNull(tripStartingAt("2025-12-31T23:59:59Z"))
            session.getRouteSegmentsOrNull(tripStartingAt("2026-01-01T00:00:00Z"))

            assertEquals(listOf<Int?>(2025, 2026), repository.requestedRouteYears)
        }

    @Test
    fun returnsAnEmptyListWhenNoRouteMatchesTheTrip() =
        runTest {
            repository.tripRoutes += TripRoute("another-trip", listOf(routeSegment("segment-1")))

            val segments = session.getRouteSegmentsOrNull(tripStartingAt("2026-05-01T10:00:00Z"))

            assertTrue(segments!!.isEmpty())
        }

    @Test
    fun returnsNullWhenTheRoutesCannotBeLoaded() =
        runTest {
            repository.getTripRoutesError = IOException("route fetch failed")

            assertNull(session.getRouteSegmentsOrNull(tripStartingAt("2026-05-01T10:00:00Z")))
        }

    @Test
    fun rethrowsCancellation() {
        repository.getTripRoutesError = CancellationException("cancelled")

        assertThrows(CancellationException::class.java) {
            runTest {
                session.getRouteSegmentsOrNull(tripStartingAt("2026-05-01T10:00:00Z"))
            }
        }
    }

    private fun tripStartingAt(instant: String) =
        TripDetails(
            id = "trip-1",
            draft =
                TripDraft(
                    title = "Test",
                    description = null,
                    startDateMillis = Instant.parse(instant).toEpochMilli(),
                    endDateMillis = null,
                    segments = emptyList(),
                ),
        )

    private fun routeSegment(segmentId: String) =
        TripRouteSegment(
            segmentId = segmentId,
            orderIndex = 0,
            transportType = TripTransportType.CAR,
            distanceKm = 100.0,
            isFallbackRoute = false,
            originName = "Wrocław",
            destinationName = "Warszawa",
            coordinates = listOf(GeoPoint(51.1079, 17.0385), GeoPoint(52.2297, 21.0122)),
        )
}
