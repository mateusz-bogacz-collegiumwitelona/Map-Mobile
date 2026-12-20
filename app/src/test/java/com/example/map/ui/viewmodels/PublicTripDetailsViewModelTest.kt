package com.example.map.ui.viewmodels

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.user.PublicProfileError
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
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PublicTripDetailsViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakePublicProfileRepository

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
    fun loadsSelectedTripWithSegmentsAndDistance() =
        runTest(dispatcher) {
            repository.tripsResultProvider = {
                PublicTripsResult.Success(
                    listOf(
                        trip("trip-1", "Silent Disco", 301.84),
                        trip("trip-2", "Góry", 50.0),
                    ),
                )
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("Silent Disco", state.trip?.draft?.title)
            assertEquals(301.84, state.totalDistanceKm, 0.0)
            assertEquals(1, state.trip?.segmentDetails?.size)
            assertEquals(
                "Wrocław → Warszawa",
                state.trip?.segmentDetails?.single()?.let {
                    "${it.originName} → ${it.destinationName}"
                },
            )
            assertFalse(state.isLoading)
            assertEquals(null, state.errorMessage)
            assertEquals(listOf("user-1"), repository.tripsCalls)
        }

    @Test
    fun showsFriendlyMessageWhenTripDoesNotExist() =
        runTest(dispatcher) {
            repository.tripsResultProvider = { PublicTripsResult.Success(emptyList()) }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "missing")
            advanceUntilIdle()

            assertEquals("Nie znaleziono podróży.", viewModel.uiState.value.errorMessage)
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun mapsPrivateOrUnavailableFailureToFriendlyMessage() =
        runTest(dispatcher) {
            repository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.UNAVAILABLE)
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            assertEquals(
                "Ten profil jest prywatny lub niedostępny.",
                viewModel.uiState.value.errorMessage,
            )
        }

    @Test
    fun retryReloadsTripAfterFailure() =
        runTest(dispatcher) {
            repository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.NETWORK)
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()
            assertEquals("Brak połączenia z internetem.", viewModel.uiState.value.errorMessage)

            repository.tripsResultProvider = {
                PublicTripsResult.Success(listOf(trip("trip-1", "Silent Disco", 12.0)))
            }
            viewModel.retry()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertNotNull(state.trip)
            assertEquals("Silent Disco", state.trip?.draft?.title)
            assertEquals(2, repository.tripsCalls.size)
        }

    @Test
    fun exposesRouteGeometryForMapRendering() =
        runTest(dispatcher) {
            repository.tripsResultProvider = {
                PublicTripsResult.Success(
                    listOf(
                        trip(
                            id = "trip-1",
                            title = "Silent Disco",
                            distanceKm = 301.84,
                            coordinates =
                                listOf(
                                    GeoPoint(51.1079, 17.0385),
                                    GeoPoint(52.2297, 21.0122),
                                ),
                        ),
                    ),
                )
            }

            val viewModel = createViewModel()
            viewModel.loadTrip("user-1", "trip-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            val route = state.routeSegments.single()
            assertEquals("public-segment-0", route.segmentId)
            assertEquals(2, route.coordinates.size)
            assertEquals("Wrocław", route.originName)

            val draftSegment =
                state.trip
                    ?.draft
                    ?.segments
                    ?.single()
            assertNotNull(draftSegment)
            assertEquals("public-segment-0", draftSegment?.serverSegmentId)
            assertEquals("Wrocław", draftSegment?.origin?.name)
            assertEquals("Warszawa", draftSegment?.destination?.name)
        }

    private fun createViewModel() = PublicTripDetailsViewModel(PublicProfileSession(repository))

    private fun trip(
        id: String,
        title: String,
        distanceKm: Double,
        coordinates: List<GeoPoint> = emptyList(),
    ): PublicTrip =
        PublicTrip(
            id = id,
            title = title,
            startDateMillis = 0L,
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
