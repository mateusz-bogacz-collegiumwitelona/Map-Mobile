package com.example.map.ui.viewmodels

import FakePlaceSearchRepository
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.session.TripSession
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
    fun loadTripDisplaysDetailsAndTheSumOfStageDistances() =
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
                            segmentDetailsForTest(distanceKm = 301.84),
                            segmentDetailsForTest(distanceKm = 120.5),
                        ),
                )
            repository.tripDetails[tripId] = details

            viewModel.loadTrip(tripId)
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertEquals(422.34, viewModel.uiState.value.totalDistanceKm, 1e-9)
            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(null, viewModel.uiState.value.errorMessage)
        }

    @Test
    fun loadTripShowsErrorWhenRepositoryFails() =
        runTest(dispatcher) {
            viewModel.loadTrip("missing-trip")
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

            viewModel.loadTrip(tripId)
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

            viewModel.loadTrip(tripId)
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
                viewModel.loadTrip("trip-1")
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

            viewModel.loadTrip(tripId)
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertTrue(
                viewModel.uiState.value.routeSegments
                    .isEmpty(),
            )
            assertNull(viewModel.uiState.value.errorMessage)
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun refreshShowsTheUpdatedTripWithoutTheLoadingState() =
        runTest(dispatcher) {
            val details = detailsForTest("trip-1", 1_000L)
            repository.tripDetails["trip-1"] = details
            viewModel.loadTrip("trip-1")
            advanceUntilIdle()

            val edited = details.copy(draft = details.draft.copy(title = "Edited"))
            repository.tripDetails["trip-1"] = edited
            viewModel.refresh()

            assertFalse(viewModel.uiState.value.isLoading)
            assertEquals(details, viewModel.uiState.value.trip)

            advanceUntilIdle()

            assertEquals(edited, viewModel.uiState.value.trip)
        }

    @Test
    fun refreshKeepsTheShownTripWhenItFails() =
        runTest(dispatcher) {
            val details = detailsForTest("trip-1", 1_000L)
            repository.tripDetails["trip-1"] = details
            viewModel.loadTrip("trip-1")
            advanceUntilIdle()

            repository.getTripDetailsError = IOException("offline")
            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertNull(viewModel.uiState.value.errorMessage)
        }

    @Test
    fun refreshDoesNothingBeforeATripIsLoaded() =
        runTest(dispatcher) {
            viewModel.refresh()
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.trip)
            assertTrue(repository.requestedRouteYears.isEmpty())
        }

    @Test
    fun deleteTripDeletesItAndMarksItDeleted() =
        runTest(dispatcher) {
            repository.tripDetails["trip-1"] = detailsForTest("trip-1", 1_000L)
            viewModel.loadTrip("trip-1")
            advanceUntilIdle()

            viewModel.deleteTrip()

            assertTrue(viewModel.uiState.value.isDeleting)

            advanceUntilIdle()

            assertEquals(listOf("trip-1"), repository.deletedTripIds)
            assertTrue(viewModel.uiState.value.isDeleted)
            assertFalse(viewModel.uiState.value.isDeleting)
        }

    @Test
    fun deleteTripTwiceDeletesOnce() =
        runTest(dispatcher) {
            repository.tripDetails["trip-1"] = detailsForTest("trip-1", 1_000L)
            viewModel.loadTrip("trip-1")
            advanceUntilIdle()

            viewModel.deleteTrip()
            viewModel.deleteTrip()
            advanceUntilIdle()
            viewModel.deleteTrip()
            advanceUntilIdle()

            assertEquals(listOf("trip-1"), repository.deletedTripIds)
        }

    @Test
    fun deleteTripFailureKeepsTheTripAndShowsAnError() =
        runTest(dispatcher) {
            val details = detailsForTest("trip-1", 1_000L)
            repository.tripDetails["trip-1"] = details
            repository.deleteError = IOException("offline")
            viewModel.loadTrip("trip-1")
            advanceUntilIdle()

            viewModel.deleteTrip()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(details, state.trip)
            assertFalse(state.isDeleted)
            assertFalse(state.isDeleting)
            assertEquals("Nie udało się usunąć podróży. Spróbuj ponownie.", state.deleteErrorMessage)

            viewModel.dismissDeleteError()

            assertNull(viewModel.uiState.value.deleteErrorMessage)
        }

    @Test
    fun deleteTripStopsARefreshInProgress() =
        runTest(dispatcher) {
            val details = detailsForTest("trip-1", 1_000L)
            repository.tripDetails["trip-1"] = details
            viewModel.loadTrip("trip-1")
            advanceUntilIdle()

            repository.tripDetails["trip-1"] = details.copy(draft = details.draft.copy(title = "Edited"))
            viewModel.refresh()
            viewModel.deleteTrip()
            advanceUntilIdle()

            assertEquals(details, viewModel.uiState.value.trip)
            assertTrue(viewModel.uiState.value.isDeleted)
        }

    private fun segmentDetailsForTest(distanceKm: Double) =
        TripSegmentDetails(
            orderIndex = 0,
            originName = "Wrocław",
            destinationName = "Warszawa",
            transportType = TripTransportType.TRAIN,
            distanceKm = distanceKm,
            isFallbackRoute = true,
        )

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
