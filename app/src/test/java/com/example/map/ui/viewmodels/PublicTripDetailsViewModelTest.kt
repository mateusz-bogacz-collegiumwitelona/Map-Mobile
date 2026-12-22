package com.example.map.ui.viewmodels

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicTripDetailsResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.session.PublicProfileSession
import com.example.map.testing.FakePublicProfileRepository
import com.example.map.ui.viewmodels.user.PublicTripDetailsViewModel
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
import java.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class PublicTripDetailsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakePublicProfileRepository
    private val startDateMillis = Instant.parse("2026-05-01T00:00:00Z").toEpochMilli()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakePublicProfileRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsSelectedTripDetailsAndRouteForTripYear() =
        runTest(dispatcher) {
            val details = details(description = "Widoki i muzyka")
            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Success(details)
            }
            repository.tripsResultProvider = {
                PublicTripsResult.Success(
                    listOf(
                        trip(
                            id = "trip-1",
                            distanceKm = 301.84,
                            coordinates =
                                listOf(
                                    GeoPoint(51.1079, 17.0385),
                                    GeoPoint(52.2297, 21.0122),
                                ),
                        ),
                        trip("trip-2", 50.0),
                    ),
                )
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(details, state.trip)
            assertEquals("Widoki i muzyka", state.trip?.draft?.description)
            assertEquals(301.84, state.totalDistanceKm, 0.0)
            assertFalse(state.isLoading)
            assertNull(state.errorMessage)

            val route = state.routeSegments.single()
            assertEquals("public-segment-0", route.segmentId)
            assertEquals(2, route.coordinates.size)
            assertEquals("Wrocław", route.originName)

            assertEquals(listOf("trip-1"), repository.tripDetailsCalls)
            assertEquals(listOf("user-1"), repository.tripsCalls)
            assertEquals(listOf<Int?>(2026), repository.requestedTripYears)
        }

    @Test
    fun showsFriendlyMessageWhenTripDoesNotExist() =
        runTest(dispatcher) {
            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Failure(
                    PublicProfileError.UNKNOWN,
                    "Nie znaleziono podróży.",
                )
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "missing")
            advanceUntilIdle()

            assertEquals("Nie znaleziono podróży.", viewModel.uiState.value.errorMessage)
            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(repository.tripsCalls.isEmpty())
        }

    @Test
    fun mapsPrivateOrUnavailableFailureToFriendlyMessage() =
        runTest(dispatcher) {
            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Failure(PublicProfileError.UNAVAILABLE)
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            assertEquals(
                "Ten profil jest prywatny lub niedostępny.",
                viewModel.uiState.value.errorMessage,
            )
            assertTrue(repository.tripsCalls.isEmpty())
        }

    @Test
    fun retryReloadsTripAfterFailure() =
        runTest(dispatcher) {
            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Failure(PublicProfileError.NETWORK)
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()
            assertEquals("Brak połączenia z internetem.", viewModel.uiState.value.errorMessage)

            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Success(details())
            }
            repository.tripsResultProvider = {
                PublicTripsResult.Success(listOf(trip("trip-1", 12.0)))
            }
            viewModel.retry()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNotNull(state.trip)
            assertEquals("Silent Disco", state.trip?.draft?.title)
            assertEquals(2, repository.tripDetailsCalls.size)
        }

    @Test
    fun keepsTripDetailsWhenRouteFetchFails() =
        runTest(dispatcher) {
            val details = details()
            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Success(details)
            }
            repository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.NETWORK)
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(details, state.trip)
            assertTrue(state.routeSegments.isEmpty())
            assertTrue(state.isRouteLoadFailed)
            assertNull(state.errorMessage)
            assertFalse(state.isLoading)
        }

    @Test
    fun leavesRoutesEmptyWhenNoRouteMatchesTrip() =
        runTest(dispatcher) {
            repository.tripDetailsResultProvider = {
                PublicTripDetailsResult.Success(details())
            }
            repository.tripsResultProvider = {
                PublicTripsResult.Success(listOf(trip("trip-2", 50.0)))
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNotNull(state.trip)
            assertTrue(state.routeSegments.isEmpty())
            assertFalse(state.isRouteLoadFailed)
            assertNull(state.errorMessage)
            assertEquals(listOf<Int?>(2026), repository.requestedTripYears)
        }

    private fun createViewModel() = PublicTripDetailsViewModel(PublicProfileSession(repository))

    private fun details(
        id: String = "trip-1",
        title: String = "Silent Disco",
        description: String? = "Widoki i muzyka",
        distanceKm: Double = 301.84,
    ) = TripDetails(
        id = id,
        draft =
            TripDraft(
                title = title,
                description = description,
                startDateMillis = startDateMillis,
                endDateMillis = null,
                segments = emptyList(),
            ),
        segmentDetails =
            listOf(
                TripSegmentDetails(
                    orderIndex = 0,
                    originName = "Wrocław",
                    destinationName = "Warszawa",
                    transportType = TripTransportType.TRAIN,
                    distanceKm = distanceKm,
                    isFallbackRoute = false,
                ),
            ),
    )

    private fun trip(
        id: String,
        distanceKm: Double,
        coordinates: List<GeoPoint> = emptyList(),
    ): PublicTrip =
        PublicTrip(
            id = id,
            title = "Trip $id",
            startDateMillis = startDateMillis,
            endDateMillis = null,
            totalDistanceKm = distanceKm,
            transportTypes = listOf(com.example.map.domain.model.trip.TransportType.TRAIN),
            segments =
                listOf(
                    TripRouteSegment(
                        segmentId = "public-segment-0",
                        orderIndex = 0,
                        originName = "Wrocław",
                        destinationName = "Warszawa",
                        transportType = TripTransportType.TRAIN,
                        distanceKm = distanceKm,
                        isFallbackRoute = false,
                        coordinates = coordinates,
                    ),
                ),
        )
}
