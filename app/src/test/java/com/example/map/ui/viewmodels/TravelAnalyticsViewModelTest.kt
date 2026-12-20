package com.example.map.ui.viewmodels

import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsError
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import com.example.map.testing.FakeTravelAnalyticsRepository
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsViewModel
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
class TravelAnalyticsViewModelTest {

    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeTravelAnalyticsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeTravelAnalyticsRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loadsAnalyticsAndYearsForCurrentUserAndSortsYears() = runTest(dispatcher) {
        repository.analyticsResult = TravelAnalyticsResult.Success(analytics(trips = 5))
        repository.yearsResult = AvailableYearsResult.Success(listOf(2023, 2025, 2024))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(null, state.userId)
        assertEquals(null, state.selectedYear)
        assertEquals(listOf(2025, 2024, 2023), state.availableYears)
        assertEquals(analytics(trips = 5), state.analytics)
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertNull(state.errorMessage)
        assertEquals(1, repository.yearsCalls.size)
        assertEquals(null, repository.yearsCalls.single())
        assertEquals(
            listOf("null:null"),
            repository.analyticsCalls.map { "${it.userId}:${it.year}" }
        )
    }

    @Test
    fun loadNormalizesAndForwardsPublicProfileUserId() = runTest(dispatcher) {
        repository.analyticsResult = TravelAnalyticsResult.Success(analytics(trips = 2))
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load("  user-42  ")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("user-42", state.userId)
        assertEquals("user-42", repository.yearsCalls.single())
        assertEquals("user-42", repository.analyticsCalls.single().userId)
    }

    @Test
    fun loadStartsInLoadingStateUntilRequestsComplete() = runTest(dispatcher) {
        val gate = CompletableDeferred<Unit>()
        repository.yearsGate = gate

        val viewModel = TravelAnalyticsViewModel(repository)
        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.load()
        runCurrent()

        assertTrue(viewModel.uiState.value.isLoading)
        assertNull(viewModel.uiState.value.analytics)
        assertNull(viewModel.uiState.value.error)

        gate.complete(Unit)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun selectingYearFetchesOnlyAnalyticsAndPreservesYears() = runTest(dispatcher) {
        repository.analyticsResultProvider = { _, year ->
            if (year == 2024) {
                TravelAnalyticsResult.Success(analytics(trips = 3, carKm = 40.0))
            } else {
                TravelAnalyticsResult.Success(analytics(trips = 9))
            }
        }
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024, 2023))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val gate = CompletableDeferred<Unit>()
        repository.analyticsGateProvider = { year -> if (year == 2024) gate else null }

        viewModel.selectYear(2024)
        runCurrent()

        val loadingState = viewModel.uiState.value
        assertEquals(2024, loadingState.selectedYear)
        assertTrue(loadingState.isLoading)
        assertNull(loadingState.analytics)
        assertEquals(listOf(2024, 2023), loadingState.availableYears)

        gate.complete(Unit)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2024, state.selectedYear)
        assertFalse(state.isLoading)
        assertEquals(analytics(trips = 3, carKm = 40.0), state.analytics)
        assertEquals(listOf(2024, 2023), state.availableYears)
        assertEquals(1, repository.yearsCalls.size)
        assertEquals(
            listOf<Int?>(null, 2024),
            repository.analyticsCalls.map { it.year }
        )
    }

    @Test
    fun selectingAllTimeAfterYearFetchesAllTimeAnalytics() = runTest(dispatcher) {
        repository.analyticsResultProvider = { _, year ->
            TravelAnalyticsResult.Success(analytics(trips = year ?: 0))
        }
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        viewModel.selectYear(2024)
        advanceUntilIdle()
        assertEquals(2024, viewModel.uiState.value.selectedYear)

        viewModel.selectYear(null)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.selectedYear)
        assertEquals(analytics(trips = 0), state.analytics)
        assertEquals(listOf<Int?>(null, 2024, null), repository.analyticsCalls.map { it.year })
    }

    @Test
    fun selectingSameLoadedYearDoesNotRefetch() = runTest(dispatcher) {
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024))
        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        viewModel.selectYear(2024)
        advanceUntilIdle()
        viewModel.selectYear(2024)
        advanceUntilIdle()

        assertEquals(listOf<Int?>(null, 2024), repository.analyticsCalls.map { it.year })
    }

    @Test
    fun selectingUnknownYearIsIgnored() = runTest(dispatcher) {
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024))
        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        viewModel.selectYear(1999)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.selectedYear)
        assertEquals(listOf<Int?>(null), repository.analyticsCalls.map { it.year })
    }

    @Test
    fun selectingYearBeforeYearsLoadedIsIgnored() = runTest(dispatcher) {
        val viewModel = TravelAnalyticsViewModel(repository)

        viewModel.selectYear(2024)
        advanceUntilIdle()

        assertTrue(repository.analyticsCalls.isEmpty())
        assertNull(viewModel.uiState.value.selectedYear)
    }

    @Test
    fun rapidYearSwitchesCancelPreviousRequestAndApplyLatestResult() = runTest(dispatcher) {
        repository.analyticsResultProvider = { _, year ->
            TravelAnalyticsResult.Success(analytics(trips = year ?: 0))
        }
        repository.yearsResult = AvailableYearsResult.Success(listOf(2025, 2024))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val gate2024 = CompletableDeferred<Unit>()
        val gate2025 = CompletableDeferred<Unit>()
        repository.analyticsGateProvider = { year ->
            when (year) {
                2024 -> gate2024
                2025 -> gate2025
                else -> null
            }
        }

        viewModel.selectYear(2024)
        runCurrent()
        viewModel.selectYear(2025)
        runCurrent()

        gate2024.complete(Unit)
        gate2025.complete(Unit)
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(2025, state.selectedYear)
        assertEquals(analytics(trips = 2025), state.analytics)
        assertFalse(state.isLoading)
        assertTrue(repository.cancelledAnalyticsCalls >= 1)
    }

    @Test
    fun initialLoadFailureShowsInlineErrorAndRetryReloadsEverything() = runTest(dispatcher) {
        repository.yearsResult = AvailableYearsResult.Failure(
            TravelAnalyticsError.NETWORK
        )
        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val failedState = viewModel.uiState.value
        assertEquals(TravelAnalyticsError.NETWORK, failedState.error)
        assertFalse(failedState.isLoading)
        assertNull(failedState.analytics)
        assertTrue(failedState.availableYears.isEmpty())

        repository.yearsResult = AvailableYearsResult.Success(listOf(2024))
        repository.analyticsResult = TravelAnalyticsResult.Success(analytics(trips = 1))
        viewModel.retry()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.error)
        assertEquals(listOf(2024), state.availableYears)
        assertEquals(analytics(trips = 1), state.analytics)
        assertEquals(2, repository.yearsCalls.size)
        assertEquals(2, repository.analyticsCalls.size)
    }

    @Test
    fun analyticsFailureDuringInitialLoadShowsErrorWithBackendMessage() = runTest(dispatcher) {
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024))
        repository.analyticsResult = TravelAnalyticsResult.Failure(
            error = TravelAnalyticsError.UNKNOWN,
            message = "Backend failure"
        )
        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(TravelAnalyticsError.UNKNOWN, state.error)
        assertEquals("Backend failure", state.errorMessage)
        assertFalse(state.isLoading)
    }

    @Test
    fun yearFetchFailureKeepsYearsAndRetryRefetchesSelectedYearOnly() = runTest(dispatcher) {
        repository.analyticsResultProvider = { _, year ->
            if (year == 2024) {
                TravelAnalyticsResult.Failure(TravelAnalyticsError.NOT_FOUND)
            } else {
                TravelAnalyticsResult.Success(analytics(trips = 6))
            }
        }
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024, 2023))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        viewModel.selectYear(2024)
        advanceUntilIdle()

        val failedState = viewModel.uiState.value
        assertEquals(2024, failedState.selectedYear)
        assertEquals(TravelAnalyticsError.NOT_FOUND, failedState.error)
        assertFalse(failedState.isLoading)
        assertNull(failedState.analytics)
        assertEquals(listOf(2024, 2023), failedState.availableYears)

        repository.analyticsResultProvider = { _, year ->
            TravelAnalyticsResult.Success(analytics(trips = if (year == 2024) 4 else 6))
        }
        viewModel.retry()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertNull(state.error)
        assertEquals(2024, state.selectedYear)
        assertEquals(analytics(trips = 4), state.analytics)
        assertEquals(1, repository.yearsCalls.size)
        assertEquals(listOf<Int?>(null, 2024, 2024), repository.analyticsCalls.map { it.year })
    }

    @Test
    fun loadResetsPreviousSelectionAndYears() = runTest(dispatcher) {
        repository.analyticsResultProvider = { _, year ->
            TravelAnalyticsResult.Success(analytics(trips = year ?: 1))
        }
        repository.yearsResult = AvailableYearsResult.Success(listOf(2024, 2023))

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()
        viewModel.selectYear(2023)
        advanceUntilIdle()
        assertEquals(2023, viewModel.uiState.value.selectedYear)

        repository.yearsResult = AvailableYearsResult.Success(listOf(2025))
        repository.analyticsResultProvider = null
        repository.analyticsResult = TravelAnalyticsResult.Success(analytics(trips = 11))
        viewModel.load("user-9")
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("user-9", state.userId)
        assertNull(state.selectedYear)
        assertEquals(listOf(2025), state.availableYears)
        assertEquals(analytics(trips = 11), state.analytics)
    }

    @Test
    fun unexpectedRepositoryExceptionShowsUnknownError() = runTest(dispatcher) {
        repository.yearsException = IllegalStateException("Boom")

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(TravelAnalyticsError.UNKNOWN, state.error)
        assertEquals("Boom", state.errorMessage)
        assertFalse(state.isLoading)
    }

    @Test
    fun emptyAnalyticsAreExposedAsSuccessfulState() = runTest(dispatcher) {
        repository.analyticsResult = TravelAnalyticsResult.Success(analytics(trips = 0))
        repository.yearsResult = AvailableYearsResult.Success(emptyList())

        val viewModel = TravelAnalyticsViewModel(repository)
        viewModel.load()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNull(state.error)
        assertEquals(analytics(trips = 0), state.analytics)
        assertFalse(state.analytics!!.hasData)
    }

    private fun analytics(
        trips: Int,
        carKm: Double = 0.0
    ) = TravelAnalytics(
        totalTrips = trips,
        totalDistanceKm = carKm,
        transportDistances = TransportDistances(carKm = carKm),
        visitedCountriesCount = if (trips > 0) 1 else 0,
        uniquePlacesCount = if (trips > 0) 2 else 0
    )
}
