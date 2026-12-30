package com.example.map.ui.viewmodels.travelmap

import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapCountry
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.domain.model.travelmap.TravelMapResult
import com.example.map.domain.model.travelmap.TravelMapTrip
import com.example.map.testing.FakeCountryShapesRepository
import com.example.map.testing.FakeTravelMapRepository
import com.example.map.testing.RecordedTravelMapCall
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TravelMapViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private val repository = FakeTravelMapRepository()
    private val shapes = FakeCountryShapesRepository()
    private lateinit var viewModel: TravelMapViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        viewModel = TravelMapViewModel(repository, shapes)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsTheOwnMapWithTheShapesOfItsCountries() =
        runTest(dispatcher) {
            repository.result = success(map(countries = listOf("PL", "DE"), years = listOf(2024)))

            viewModel.load()
            assertTrue(viewModel.uiState.value.isLoading)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isLoading)
            assertNull(state.error)
            assertEquals(map(countries = listOf("PL", "DE"), years = listOf(2024)), state.travelMap)
            assertEquals(listOf("PL", "DE"), state.countryShapes.map { it.isoCode })
            assertEquals(listOf(listOf("PL", "DE")), shapes.requests)
            assertEquals(listOf(RecordedTravelMapCall(userId = null, year = null)), repository.calls)
        }

    @Test
    fun loadsAnotherUsersMapForTheChosenYear() =
        runTest(dispatcher) {
            viewModel.load(userId = "  user-2  ", year = 2023)
            advanceUntilIdle()

            assertEquals(listOf(RecordedTravelMapCall(userId = "user-2", year = 2023)), repository.calls)
            assertEquals("user-2", viewModel.uiState.value.userId)
            assertEquals(2023, viewModel.uiState.value.year)
        }

    @Test
    fun takesTheYearsFromTheAllYearsMap() =
        runTest(dispatcher) {
            repository.result = success(map(years = listOf(2022, 2024, 2024, 2023)))

            viewModel.load(includeYears = true)
            advanceUntilIdle()

            assertEquals(listOf(2024, 2023, 2022), viewModel.uiState.value.availableYears)
            assertEquals(1, repository.calls.size)
        }

    @Test
    fun asksForTheAllYearsMapToKnowTheYearsWhenItOpensOnAYear() =
        runTest(dispatcher) {
            repository.resultProvider = { _, year ->
                success(map(years = if (year == null) listOf(2024, 2023) else listOf(2023)))
            }

            viewModel.load(year = 2023, includeYears = true)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(2023, state.year)
            assertEquals(map(years = listOf(2023)), state.travelMap)
            assertEquals(listOf(2024, 2023), state.availableYears)
            assertEquals(
                setOf(RecordedTravelMapCall(null, 2023), RecordedTravelMapCall(null, null)),
                repository.calls.toSet(),
            )
        }

    @Test
    fun whenTheYearsCannotBeLoadedTheOpenYearAndAllYearsStayReachable() =
        runTest(dispatcher) {
            repository.resultProvider = { _, year ->
                if (year == null) TravelMapResult.Failure(TravelMapError.NETWORK) else success(map(years = listOf(year)))
            }

            viewModel.open(userId = null, initialYear = 2023)
            advanceUntilIdle()

            assertEquals(listOf(2023), viewModel.uiState.value.availableYears)

            repository.resultProvider = { _, year -> success(map(years = if (year == null) listOf(2024, 2023) else listOf(year))) }
            viewModel.selectYear(null)
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.year)
            assertEquals(listOf(2024, 2023), viewModel.uiState.value.availableYears)
        }

    @Test
    fun doesNotAskForYearsUnlessTheScreenShowsThem() =
        runTest(dispatcher) {
            viewModel.load(year = 2023)
            advanceUntilIdle()

            assertEquals(listOf(RecordedTravelMapCall(null, 2023)), repository.calls)
            assertEquals(emptyList<Int>(), viewModel.uiState.value.availableYears)
        }

    @Test
    fun choosingAYearLoadsItsMap() =
        runTest(dispatcher) {
            repository.resultProvider = { _, year -> success(map(years = if (year == null) listOf(2024, 2023) else listOf(year))) }
            viewModel.load(includeYears = true)
            advanceUntilIdle()

            viewModel.selectYear(2023)
            assertEquals(2023, viewModel.uiState.value.year)
            advanceUntilIdle()

            assertEquals(map(years = listOf(2023)), viewModel.uiState.value.travelMap)
            assertEquals(RecordedTravelMapCall(null, 2023), repository.calls.last())
        }

    @Test
    fun ignoresYearsWithoutTrips() =
        runTest(dispatcher) {
            repository.result = success(map(years = listOf(2024)))
            viewModel.load(includeYears = true)
            advanceUntilIdle()

            viewModel.selectYear(1999)
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.year)
            assertEquals(1, repository.calls.size)
        }

    @Test
    fun keepsShowingTheMapWhileItRefreshes() =
        runTest(dispatcher) {
            repository.result = success(map(years = listOf(2024)))
            viewModel.load()
            advanceUntilIdle()

            val gate = CompletableDeferred<Unit>()
            repository.gateProvider = { _, _ -> gate }
            repository.result = success(map(years = listOf(2024, 2025)))
            viewModel.load()
            runCurrent()

            assertTrue(viewModel.uiState.value.isLoading)
            assertEquals(map(years = listOf(2024)), viewModel.uiState.value.travelMap)

            gate.complete(Unit)
            advanceUntilIdle()

            assertEquals(map(years = listOf(2024, 2025)), viewModel.uiState.value.travelMap)
        }

    @Test
    fun aFailedRefreshKeepsTheMapThatIsShown() =
        runTest(dispatcher) {
            repository.result = success(map(years = listOf(2024)))
            viewModel.load()
            advanceUntilIdle()

            repository.result = TravelMapResult.Failure(TravelMapError.NETWORK)
            viewModel.load()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(map(years = listOf(2024)), state.travelMap)
            assertNull(state.error)
            assertFalse(state.isLoading)
        }

    @Test
    fun aFailedLoadShowsTheErrorAndRetryLoadsAgain() =
        runTest(dispatcher) {
            repository.result = TravelMapResult.Failure(TravelMapError.NETWORK, "offline")
            viewModel.load(year = 2024)
            advanceUntilIdle()

            assertEquals(TravelMapError.NETWORK, viewModel.uiState.value.error)
            assertEquals("offline", viewModel.uiState.value.errorMessage)
            assertNull(viewModel.uiState.value.travelMap)

            repository.result = success(map(years = listOf(2024)))
            viewModel.retry()
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.error)
            assertEquals(map(years = listOf(2024)), viewModel.uiState.value.travelMap)
            assertEquals(listOf(RecordedTravelMapCall(null, 2024), RecordedTravelMapCall(null, 2024)), repository.calls)
        }

    @Test
    fun aFailedYearChangeDoesNotLeaveTheOtherYearsMapOnScreen() =
        runTest(dispatcher) {
            repository.result = success(map(years = listOf(2024)))
            viewModel.load(year = 2024)
            advanceUntilIdle()

            repository.result = TravelMapResult.Failure(TravelMapError.UNKNOWN)
            viewModel.load(year = 2023)
            advanceUntilIdle()

            assertNull(viewModel.uiState.value.travelMap)
            assertEquals(TravelMapError.UNKNOWN, viewModel.uiState.value.error)
        }

    @Test
    fun anOlderAnswerDoesNotReplaceANewerOne() =
        runTest(dispatcher) {
            val slow = CompletableDeferred<Unit>()
            repository.gateProvider = { _, year -> if (year == 2023) slow else null }
            repository.resultProvider = { _, year -> success(map(years = listOfNotNull(year))) }

            viewModel.load(year = 2023)
            runCurrent()
            viewModel.load(year = 2024)
            advanceUntilIdle()
            slow.complete(Unit)
            advanceUntilIdle()

            assertEquals(2024, viewModel.uiState.value.year)
            assertEquals(map(years = listOf(2024)), viewModel.uiState.value.travelMap)
        }

    @Test
    fun switchingProfilesStartsFromAnEmptyMap() =
        runTest(dispatcher) {
            repository.result = success(map(countries = listOf("PL"), years = listOf(2024)))
            viewModel.load(userId = "user-1")
            advanceUntilIdle()

            val gate = CompletableDeferred<Unit>()
            repository.gateProvider = { _, _ -> gate }
            viewModel.load(userId = "user-2")
            runCurrent()

            val state = viewModel.uiState.value
            assertEquals("user-2", state.userId)
            assertNull(state.travelMap)
            assertEquals(emptyList<String>(), state.countryShapes.map { it.isoCode })
            assertTrue(state.isLoading)
            gate.complete(Unit)
        }

    @Test
    fun loadingTheSameMapTwiceWhileItLoadsAsksOnce() =
        runTest(dispatcher) {
            viewModel.load(year = 2024)
            viewModel.load(year = 2024)
            advanceUntilIdle()

            assertEquals(1, repository.calls.size)
        }

    @Test
    fun openingTheFullMapStartsOnTheYearItWasOpenedWith() =
        runTest(dispatcher) {
            repository.resultProvider = { _, year -> success(map(years = listOfNotNull(year ?: 2024))) }

            viewModel.open(userId = "user-2", initialYear = 2023)
            advanceUntilIdle()

            assertEquals(2023, viewModel.uiState.value.year)
            assertEquals(listOf(2024), viewModel.uiState.value.availableYears)
        }

    @Test
    fun comingBackToTheFullMapKeepsTheYearChosenThere() =
        runTest(dispatcher) {
            repository.resultProvider = { _, year -> success(map(years = if (year == null) listOf(2024, 2023) else listOf(year))) }
            viewModel.open(userId = null, initialYear = null)
            advanceUntilIdle()
            viewModel.selectYear(2023)
            advanceUntilIdle()

            viewModel.open(userId = null, initialYear = null)
            advanceUntilIdle()

            assertEquals(2023, viewModel.uiState.value.year)
            assertEquals(RecordedTravelMapCall(null, 2023), repository.calls.last())
        }

    private fun success(map: TravelMap): TravelMapResult = TravelMapResult.Success(map)

    private fun map(
        countries: List<String> = emptyList(),
        years: List<Int> = emptyList(),
    ): TravelMap =
        TravelMap(
            countries = countries.map { TravelMapCountry(isoCode = it, tripCount = 1, firstVisitedAt = null, lastVisitedAt = null) },
            trips =
                years.mapIndexed { index, year ->
                    TravelMapTrip(
                        tripId = "trip-$index",
                        title = "Trip $index",
                        startDate = "$year-06-01T00:00:00",
                        endDate = null,
                        totalDistanceKm = 100.0,
                        segments = emptyList(),
                    )
                },
        )
}
