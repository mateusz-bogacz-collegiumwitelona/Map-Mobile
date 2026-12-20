package com.example.map.ui.viewmodels

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.session.TripSession
import com.example.map.testing.FakePlaceSearchRepository
import com.example.map.testing.FakeTripRepository
import com.example.map.ui.viewmodels.trip.TripDetailsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class TripDetailsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeTripRepository
    private lateinit var viewModel: TripDetailsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeTripRepository()
        viewModel =
            TripDetailsViewModel(
                TripSession(repository, FakePlaceSearchRepository()),
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadTripDisplaysDetailsAndListDistance() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val details =
                TripDetails(
                    id = tripId,
                    draft =
                        TripDraft(
                            title = "Silent Disco",
                            description = "Wyjazd do Warszawy",
                            startDateMillis = 1_000L,
                            endDateMillis = 2_000L,
                            segments = emptyList(),
                        ),
                    segmentDetails =
                        listOf(
                            TripSegmentDetails(
                                orderIndex = 0,
                                originName = "Wrocław",
                                destinationName = "Warszawa",
                                transportType = TripTransportType.TRAIN,
                                distanceKm = 301.84,
                                isFallbackRoute = true,
                            ),
                        ),
                )
            repository.tripDetails[tripId] = details

            viewModel.loadTrip(tripId, 603.68)
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertEquals(603.68, viewModel.uiState.value.totalDistanceKm, 0.0)
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(null, viewModel.uiState.value.errorMessage)
        }

    @Test
    fun loadTripShowsErrorWhenRepositoryFails() =
        runTest(dispatcher) {
            viewModel.loadTrip("missing-trip", 0.0)
            advanceUntilIdle()

            assertNotNull(viewModel.uiState.value.errorMessage)
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun loadsSavedRoutesForTheTripAndRequestsTheTripYear() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val startDateMillis = Instant.parse("2026-05-01T00:00:00Z").toEpochMilli()
            val details = detailsForTest(tripId, startDateMillis)
            val savedSegment = routeSegmentForTest("segment-1")

            repository.tripDetails[tripId] = details
            repository.tripRoutes += TripRoute(tripId, listOf(savedSegment))

            viewModel.loadTrip(tripId, 100.0)
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertEquals(listOf(savedSegment), viewModel.uiState.value.routeSegments)
            assertEquals(listOf(2026), repository.requestedRouteYears)
        }

    @Test
    fun leavesRoutesEmptyWhenNoRouteMatchesTheTrip() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val details =
                detailsForTest(
                    tripId,
                    Instant.parse("2026-05-01T00:00:00Z").toEpochMilli(),
                )
            repository.tripDetails[tripId] = details
            repository.tripRoutes +=
                TripRoute(
                    tripId = "another-trip",
                    segments = listOf(routeSegmentForTest("segment-1")),
                )

            viewModel.loadTrip(tripId, 100.0)
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertTrue(
                viewModel.uiState.value.routeSegments
                    .isEmpty(),
            )
            assertNull(viewModel.uiState.value.errorMessage)
        }

    @Test
    fun reportsAMissingRouteOnlyForCarTrips() =
        runTest(dispatcher) {
            val start = Instant.parse("2026-05-01T00:00:00Z").toEpochMilli()

            suspend fun hasMissingRoute(transportType: TripTransportType): Boolean {
                val details = detailsForTest("trip-1", start)
                val segment = TripSegmentDraft(id = 1L, transportType = transportType)
                repository.tripDetails["trip-1"] =
                    details.copy(draft = details.draft.copy(segments = listOf(segment)))
                viewModel.loadTrip("trip-1", 100.0)
                advanceUntilIdle()
                return viewModel.uiState.value.hasMissingCarRoute
            }

            assertFalse(hasMissingRoute(TripTransportType.CAR))

            repository.getTripRoutesError = IOException("route fetch failed")
            assertTrue(hasMissingRoute(TripTransportType.CAR))
            assertFalse(hasMissingRoute(TripTransportType.TRAIN))
        }

    @Test
    fun keepsTripDetailsWhenSavedRouteFetchFails() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val details =
                detailsForTest(
                    tripId,
                    Instant.parse("2026-05-01T00:00:00Z").toEpochMilli(),
                )
            repository.tripDetails[tripId] = details
            repository.getTripRoutesError = IOException("route fetch failed")

            viewModel.loadTrip(tripId, 100.0)
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertTrue(
                viewModel.uiState.value.routeSegments
                    .isEmpty(),
            )
            assertNull(viewModel.uiState.value.errorMessage)
            assertFalse(viewModel.uiState.value.isLoading)
        }

    private fun detailsForTest(
        tripId: String,
        startDateMillis: Long,
    ) = TripDetails(
        id = tripId,
        draft =
            TripDraft(
                title = "Test",
                description = null,
                startDateMillis = startDateMillis,
                endDateMillis = null,
                segments = emptyList(),
            ),
    )

    private fun routeSegmentForTest(segmentId: String) =
        TripRouteSegment(
            segmentId = segmentId,
            orderIndex = 0,
            transportType = TripTransportType.CAR,
            distanceKm = 100.0,
            isFallbackRoute = true,
            originName = "Wrocław",
            destinationName = "Warszawa",
            coordinates =
                listOf(
                    GeoPoint(51.1079, 17.0385),
                    GeoPoint(52.2297, 21.0122),
                ),
        )
}
