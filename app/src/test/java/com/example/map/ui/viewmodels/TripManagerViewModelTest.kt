package com.example.map.ui.viewmodels

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.session.TripSession
import com.example.map.testing.FakePlaceSearchRepository
import com.example.map.testing.FakeTripRepository
import com.example.map.ui.viewmodels.trip.TripManagerViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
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
class TripManagerViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeTripRepository
    private lateinit var placeSearchRepository: FakePlaceSearchRepository
    private lateinit var viewModel: TripManagerViewModel

    private val warsaw =
        PlaceOption(
            id = "1",
            name = "Warszawa",
            countryName = "Polska",
            countryCode = "PL",
            latitude = 52.2297,
            longitude = 21.0122,
        )
    private val wroclaw =
        PlaceOption(
            id = "2",
            name = "Wrocław",
            countryName = "Polska",
            countryCode = "PL",
            latitude = 51.1079,
            longitude = 17.0385,
        )

    private val places = listOf(warsaw, wroclaw)

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeTripRepository()
        placeSearchRepository =
            FakePlaceSearchRepository().apply {
                searchHandler = { query ->
                    val matches = places.filter { it.name.contains(query, ignoreCase = true) }
                    if (matches.isEmpty()) {
                        PlaceSearchResult.Empty
                    } else {
                        PlaceSearchResult.Success(matches)
                    }
                }
            }
        viewModel =
            TripManagerViewModel(
                TripSession(repository, placeSearchRepository),
            )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsWithOneSegmentAndDoesNotAllowRemovingTheLastOne() {
        assertEquals(1, viewModel.uiState.value.segments.size)

        viewModel.removeSegment(
            viewModel.uiState.value.segments
                .single()
                .id,
        )

        assertEquals(1, viewModel.uiState.value.segments.size)
    }

    @Test
    fun addingSegmentStartsItAtPreviousDestination() =
        runTest(dispatcher) {
            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceUntilIdle()
            viewModel.selectPlace(warsaw)
            advanceUntilIdle()

            viewModel.openPlacePicker(1, isOrigin = false)
            viewModel.onPlaceQueryChange("Wro")
            advanceUntilIdle()
            viewModel.selectPlace(wroclaw)
            advanceUntilIdle()

            viewModel.addSegment()

            assertEquals(
                wroclaw,
                viewModel.uiState.value.segments[1]
                    .origin,
            )
        }

    @Test
    fun doesNotSubmitTripWithInvalidDateRange() =
        runTest(dispatcher) {
            viewModel.onTitleChange("Wyjazd")
            viewModel.onStartDateSelected(2_000L)
            viewModel.onEndDateEnabledChange(true)
            viewModel.onEndDateSelected(1_000L)

            viewModel.saveTrip()
            advanceUntilIdle()

            assertTrue(repository.createdTrips.isEmpty())
            assertEquals(
                "Data zakończenia nie może być wcześniejsza niż rozpoczęcia.",
                viewModel.uiState.value.errorMessage,
            )
        }

    @Test
    fun savesTripAfterSelectingBothPlaces() =
        runTest(dispatcher) {
            viewModel.onTitleChange("Weekend")
            viewModel.onDescriptionChange("Wyjazd do miasta")
            viewModel.onStartDateSelected(1_000L)

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceUntilIdle()
            viewModel.selectPlace(warsaw)
            advanceUntilIdle()

            viewModel.openPlacePicker(1, isOrigin = false)
            viewModel.onPlaceQueryChange("Wro")
            advanceUntilIdle()
            viewModel.selectPlace(wroclaw)
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.validationError)

            viewModel.saveTrip()
            advanceUntilIdle()

            assertEquals(1, repository.createdTrips.size)
            assertEquals("Weekend", repository.createdTrips.single().title)
            assertEquals(
                1,
                repository.createdTrips
                    .single()
                    .segments.size,
            )
            assertTrue(viewModel.uiState.value.isSaved)
            assertFalse(viewModel.uiState.value.isSaving)
        }

    @Test
    fun doesNotSaveWhenPlaceEndpointsAreMissing() {
        viewModel.onTitleChange("Weekend")
        viewModel.onStartDateSelected(1_000L)

        viewModel.saveTrip()

        assertTrue(repository.createdTrips.isEmpty())
        assertNotNull(viewModel.uiState.value.errorMessage)
    }

    @Test
    fun moveSegmentChangesItsPositionInTheList() {
        viewModel.addSegment()
        viewModel.addSegment()

        viewModel.moveSegment(fromIndex = 2, toIndex = 1)

        assertEquals(
            listOf(1L, 3L, 2L),
            viewModel.uiState.value.segments
                .map { it.id },
        )
    }

    @Test
    fun loadsTripAndUpdatesExistingTrip() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val draft =
                TripDraft(
                    title = "Weekend",
                    description = "Wyjazd do miasta",
                    startDateMillis = 1_000L,
                    endDateMillis = 2_000L,
                    segments =
                        listOf(
                            TripSegmentDraft(
                                id = 1L,
                                origin = warsaw,
                                destination = wroclaw,
                            ),
                        ),
                )
            repository.tripDetails[tripId] =
                TripDetails(
                    id = tripId,
                    draft = draft,
                )

            viewModel.loadTrip(tripId)
            advanceUntilIdle()

            assertEquals(tripId, viewModel.uiState.value.tripId)
            assertEquals("Weekend", viewModel.uiState.value.title)
            assertEquals("Wyjazd do miasta", viewModel.uiState.value.description)
            assertEquals(1, viewModel.uiState.value.segments.size)

            viewModel.onTitleChange("Weekend po edycji")
            viewModel.saveTrip()
            advanceUntilIdle()

            assertTrue(repository.createdTrips.isEmpty())
            assertEquals(tripId, repository.updatedTrips.single().first)
            assertEquals(
                "Weekend po edycji",
                repository.updatedTrips
                    .single()
                    .second.title,
            )
            assertTrue(viewModel.uiState.value.isSaved)
        }

    @Test
    fun loadsSavedRoutesAndRequestsTheTripYear() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val savedSegment = routeSegmentForTest("server-segment-1")
            repository.tripDetails[tripId] =
                TripDetails(
                    id = tripId,
                    draft =
                        TripDraft(
                            title = "Wyjazd",
                            description = null,
                            startDateMillis = Instant.parse("2026-05-01T00:00:00Z").toEpochMilli(),
                            endDateMillis = null,
                            segments =
                                listOf(
                                    TripSegmentDraft(
                                        id = 1L,
                                        serverSegmentId = "server-segment-1",
                                        origin = wroclaw,
                                        destination = warsaw,
                                    ),
                                ),
                        ),
                )
            repository.tripRoutes += TripRoute(tripId, listOf(savedSegment))

            viewModel.loadTrip(tripId)
            advanceUntilIdle()

            assertEquals(listOf(savedSegment), viewModel.uiState.value.routeSegments)
            assertEquals(listOf(2026), repository.requestedRouteYears)
            assertFalse(viewModel.uiState.value.isLoadingTrip)
        }

    @Test
    fun editingSegmentDropsOnlyItsStaleSavedRoute() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            val berlin =
                PlaceOption(
                    id = "berlin",
                    name = "Berlin",
                    countryName = "Niemcy",
                    countryCode = "DE",
                    latitude = 52.52,
                    longitude = 13.405,
                )
            val paris =
                PlaceOption(
                    id = "paris",
                    name = "Paryż",
                    countryName = "Francja",
                    countryCode = "FR",
                    latitude = 48.8566,
                    longitude = 2.3522,
                )
            val firstRoute = routeSegmentForTest("server-segment-1", orderIndex = 0)
            val secondRoute = routeSegmentForTest("server-segment-2", orderIndex = 1)

            repository.tripDetails[tripId] =
                TripDetails(
                    id = tripId,
                    draft =
                        TripDraft(
                            title = "Wyjazd",
                            description = null,
                            startDateMillis = Instant.parse("2026-05-01T00:00:00Z").toEpochMilli(),
                            endDateMillis = null,
                            segments =
                                listOf(
                                    TripSegmentDraft(
                                        id = 1L,
                                        serverSegmentId = "server-segment-1",
                                        origin = wroclaw,
                                        destination = warsaw,
                                    ),
                                    TripSegmentDraft(
                                        id = 2L,
                                        serverSegmentId = "server-segment-2",
                                        origin = warsaw,
                                        destination = berlin,
                                    ),
                                ),
                        ),
                )
            repository.tripRoutes += TripRoute(tripId, listOf(firstRoute, secondRoute))

            viewModel.loadTrip(tripId)
            advanceUntilIdle()

            assertEquals(
                listOf(firstRoute, secondRoute),
                viewModel.uiState.value.routeSegments,
            )

            viewModel.openPlacePicker(segmentId = 2L, isOrigin = false)
            viewModel.selectPlace(paris)
            advanceUntilIdle()

            assertEquals(listOf(firstRoute), viewModel.uiState.value.routeSegments)
        }

    @Test
    fun keepsEditorLoadedWhenSavedRouteFetchFails() =
        runTest(dispatcher) {
            val tripId = "trip-1"
            repository.tripDetails[tripId] =
                TripDetails(
                    id = tripId,
                    draft =
                        TripDraft(
                            title = "Wyjazd",
                            description = null,
                            startDateMillis = Instant.parse("2026-05-01T00:00:00Z").toEpochMilli(),
                            endDateMillis = null,
                            segments =
                                listOf(
                                    TripSegmentDraft(
                                        id = 1L,
                                        serverSegmentId = "server-segment-1",
                                        origin = wroclaw,
                                        destination = warsaw,
                                    ),
                                ),
                        ),
                )
            repository.getTripRoutesError = IOException("route fetch failed")

            viewModel.loadTrip(tripId)
            advanceUntilIdle()

            assertEquals(tripId, viewModel.uiState.value.tripId)
            assertTrue(
                viewModel.uiState.value.routeSegments
                    .isEmpty(),
            )
            assertNull(viewModel.uiState.value.errorMessage)
            assertFalse(viewModel.uiState.value.isLoadingTrip)
        }

    @Test
    fun debouncesRapidTypingIntoASingleRequest() =
        runTest(dispatcher) {
            viewModel.openPlacePicker(1, isOrigin = true)

            viewModel.onPlaceQueryChange("W")
            advanceTimeBy(100)
            viewModel.onPlaceQueryChange("Wa")
            advanceTimeBy(100)
            viewModel.onPlaceQueryChange("War")

            advanceTimeBy(299)
            runCurrent()
            assertTrue(placeSearchRepository.queries.isEmpty())

            advanceTimeBy(1)
            runCurrent()

            assertEquals(listOf("War"), placeSearchRepository.queries)
            assertEquals(
                listOf(warsaw),
                viewModel.uiState.value.placeResults,
            )
            assertFalse(viewModel.uiState.value.isSearchingPlaces)
        }

    @Test
    fun doesNotSearchQueriesShorterThanTwoCharacters() =
        runTest(dispatcher) {
            viewModel.openPlacePicker(1, isOrigin = true)

            viewModel.onPlaceQueryChange("W")
            advanceUntilIdle()

            assertTrue(placeSearchRepository.queries.isEmpty())
            assertTrue(
                viewModel.uiState.value.placeResults
                    .isEmpty(),
            )
            assertFalse(viewModel.uiState.value.isSearchingPlaces)
            assertNull(viewModel.uiState.value.placeSearchError)
        }

    @Test
    fun clearsResultsImmediatelyWhenTheQueryChanges() =
        runTest(dispatcher) {
            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceUntilIdle()
            assertEquals(listOf(warsaw), viewModel.uiState.value.placeResults)

            viewModel.onPlaceQueryChange("Wro")

            assertTrue(
                viewModel.uiState.value.placeResults
                    .isEmpty(),
            )
            assertFalse(viewModel.uiState.value.isSearchingPlaces)
        }

    @Test
    fun cancelsTheInFlightRequestWhenANewerQueryStarts() =
        runTest(dispatcher) {
            placeSearchRepository.searchHandler = { query ->
                when (query) {
                    "War" -> {
                        delay(5_000)
                        PlaceSearchResult.Success(listOf(warsaw))
                    }

                    else -> PlaceSearchResult.Success(listOf(wroclaw))
                }
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceTimeBy(300)
            runCurrent()
            assertTrue(viewModel.uiState.value.isSearchingPlaces)

            viewModel.onPlaceQueryChange("Wro")
            advanceTimeBy(300)
            runCurrent()
            advanceUntilIdle()

            assertEquals(listOf("War", "Wro"), placeSearchRepository.queries)
            assertEquals(listOf(wroclaw), viewModel.uiState.value.placeResults)
            assertFalse(viewModel.uiState.value.isSearchingPlaces)
        }

    @Test
    fun ignoresStaleResponseThatCompletesBeforeTheNextDebounce() =
        runTest(dispatcher) {
            placeSearchRepository.searchHandler = { query ->
                when (query) {
                    "War" -> {
                        delay(200)
                        PlaceSearchResult.Success(listOf(warsaw))
                    }

                    else -> PlaceSearchResult.Success(listOf(wroclaw))
                }
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceTimeBy(300)
            runCurrent()

            viewModel.onPlaceQueryChange("Wro")
            advanceTimeBy(200)
            runCurrent()

            assertTrue(
                viewModel.uiState.value.placeResults
                    .isEmpty(),
            )

            advanceUntilIdle()

            assertEquals(listOf(wroclaw), viewModel.uiState.value.placeResults)
        }

    @Test
    fun showsTimeoutErrorAndRecoversOnTheNextSearch() =
        runTest(dispatcher) {
            placeSearchRepository.searchHandler = {
                PlaceSearchResult.Failure(PlaceSearchError.TIMEOUT)
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceUntilIdle()

            assertEquals(
                PlaceSearchError.TIMEOUT,
                viewModel.uiState.value.placeSearchError,
            )
            assertFalse(viewModel.uiState.value.isSearchingPlaces)

            placeSearchRepository.searchHandler = {
                PlaceSearchResult.Success(listOf(warsaw))
            }
            viewModel.onPlaceQueryChange("Wro")
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.placeSearchError)
            assertEquals(listOf(warsaw), viewModel.uiState.value.placeResults)
        }

    @Test
    fun showsRateLimitError() =
        runTest(dispatcher) {
            placeSearchRepository.searchHandler = {
                PlaceSearchResult.Failure(PlaceSearchError.RATE_LIMITED)
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("War")
            advanceUntilIdle()

            assertEquals(
                PlaceSearchError.RATE_LIMITED,
                viewModel.uiState.value.placeSearchError,
            )
            assertFalse(viewModel.uiState.value.isSearchingPlaces)
        }

    @Test
    fun showsEmptyStateWhenProviderHasNoMatches() =
        runTest(dispatcher) {
            placeSearchRepository.searchHandler = {
                PlaceSearchResult.Empty
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.onPlaceQueryChange("Xyz")
            advanceUntilIdle()

            assertTrue(
                viewModel.uiState.value.placeResults
                    .isEmpty(),
            )
            assertNull(viewModel.uiState.value.placeSearchError)
            assertFalse(viewModel.uiState.value.isSearchingPlaces)
        }

    @Test
    fun rejectsQueriesLongerThanOneHundredCharacters() =
        runTest(dispatcher) {
            viewModel.openPlacePicker(1, isOrigin = true)

            viewModel.onPlaceQueryChange("a".repeat(101))
            advanceUntilIdle()

            assertEquals(
                PlaceSearchError.INVALID_QUERY,
                viewModel.uiState.value.placeSearchError,
            )
            assertTrue(placeSearchRepository.queries.isEmpty())
        }

    @Test
    fun resolvesSelectedPlaceIntoBackendIdentifier() =
        runTest(dispatcher) {
            val resolved = warsaw.copy(id = "6c1c6a9e-1b4a-4f4e-9a43-1f6f2b0e5a11")
            placeSearchRepository.resolveHandler = {
                PlaceResolutionResult.Success(resolved)
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.selectPlace(warsaw)
            advanceUntilIdle()

            assertEquals(
                resolved,
                viewModel.uiState.value.segments
                    .single()
                    .origin,
            )
            assertNull(viewModel.uiState.value.activePlaceSegmentId)
            assertFalse(viewModel.uiState.value.isResolvingPlace)
        }

    @Test
    fun keepsPickerOpenWhenResolutionFails() =
        runTest(dispatcher) {
            placeSearchRepository.resolveHandler = {
                PlaceResolutionResult.Failure(PlaceSearchError.NETWORK)
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.selectPlace(warsaw)
            advanceUntilIdle()

            assertEquals(
                PlaceSearchError.NETWORK,
                viewModel.uiState.value.placeSearchError,
            )
            assertEquals(1L, viewModel.uiState.value.activePlaceSegmentId)
            assertNull(
                viewModel.uiState.value.segments
                    .single()
                    .origin,
            )
            assertFalse(viewModel.uiState.value.isResolvingPlace)
        }

    @Test
    fun ignoresRepeatedSelectionWhileResolutionIsInProgress() =
        runTest(dispatcher) {
            placeSearchRepository.resolveHandler = {
                delay(1_000)
                PlaceResolutionResult.Success(it)
            }

            viewModel.openPlacePicker(1, isOrigin = true)
            viewModel.selectPlace(warsaw)
            viewModel.selectPlace(warsaw)
            advanceUntilIdle()

            assertEquals(1, placeSearchRepository.resolveCalls)
        }

    private fun routeSegmentForTest(
        segmentId: String,
        orderIndex: Int = 0,
    ) = TripRouteSegment(
        segmentId = segmentId,
        orderIndex = orderIndex,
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
