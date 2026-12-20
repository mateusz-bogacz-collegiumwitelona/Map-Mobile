package com.example.map.ui.viewmodels

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.VisitedCountrySummary
import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.model.user.PublicUserProfile
import com.example.map.domain.session.PublicProfileSession
import com.example.map.testing.FakePublicProfileRepository
import com.example.map.ui.viewmodels.user.PublicProfileViewModel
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PublicProfileViewModelTest {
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
    fun loadProfileLoadsAllSectionsAndComputesStats() =
        runTest(dispatcher) {
            repository.profileResultProvider = {
                PublicProfileResult.Success(
                    PublicUserProfile(
                        id = it,
                        firstName = "Jan",
                        lastName = "Kowalski",
                        bio = "Podróżnik",
                        isPublic = true,
                    ),
                )
            }
            repository.tripsResultProvider = {
                PublicTripsResult.Success(
                    listOf(trip("trip-1", 120.0), trip("trip-2", 80.5)),
                )
            }
            repository.countriesResultProvider = {
                PublicCountriesResult.Success(
                    listOf(
                        VisitedCountrySummary("PL", "Polska"),
                        VisitedCountrySummary("DE", "Niemcy"),
                    ),
                )
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals("Jan Kowalski", state.profile?.displayName)
            assertEquals("Podróżnik", state.profile?.bio)
            assertEquals(2, state.tripCount)
            assertEquals(200.5, requireNotNull(state.totalDistanceKm), 0.0)
            assertEquals(2, state.countryCount)
            assertEquals(
                listOf("trip-1", "trip-2"),
                state.tripsUiState.items.map { it.id },
            )
            assertFalse(state.isLoading)
            assertFalse(state.isUnavailable)
            assertNull(state.profileError)
            assertNull(state.tripsError)
            assertEquals(listOf("user-1"), repository.profileCalls)
            assertEquals(listOf("user-1"), repository.tripsCalls)
            assertEquals(listOf("user-1"), repository.countriesCalls)
        }

    @Test
    fun privateProfileMarksStateUnavailable() =
        runTest(dispatcher) {
            repository.profileResultProvider = {
                PublicProfileResult.Failure(
                    PublicProfileError.UNAVAILABLE,
                    "User was not found.",
                )
            }
            repository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.UNAVAILABLE)
            }
            repository.countriesResultProvider = {
                PublicCountriesResult.Failure(PublicProfileError.UNAVAILABLE)
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isUnavailable)
            assertEquals(PublicProfileError.UNAVAILABLE, state.profileError)
            assertFalse(state.isLoading)
            assertTrue(repository.tripsCalls.isEmpty())
            assertTrue(repository.countriesCalls.isEmpty())
        }

    @Test
    fun privateProfileFromSuccessResponseIsUnavailableWithoutLoadingSections() =
        runTest(dispatcher) {
            repository.profileResultProvider = {
                PublicProfileResult.Success(
                    PublicUserProfile(
                        id = it,
                        firstName = "Jan",
                        lastName = "Kowalski",
                        bio = "Prywatny",
                        isPublic = false,
                    ),
                )
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isUnavailable)
            assertNull(state.profile)
            assertEquals(PublicProfileError.UNAVAILABLE, state.profileError)
            assertFalse(state.isLoading)
            assertTrue(repository.tripsCalls.isEmpty())
            assertTrue(repository.countriesCalls.isEmpty())
        }

    @Test
    fun profileIsFetchedBeforeTripsAndCountries() =
        runTest(dispatcher) {
            val profileGate = CompletableDeferred<Unit>()
            repository.profileGateProvider = { profileGate }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            runCurrent()

            assertEquals(listOf("user-1"), repository.profileCalls)
            assertTrue(repository.tripsCalls.isEmpty())
            assertTrue(repository.countriesCalls.isEmpty())
            assertTrue(viewModel.uiState.value.isLoadingProfile)

            profileGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf("user-1"), repository.tripsCalls)
            assertEquals(listOf("user-1"), repository.countriesCalls)
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun loadProfileWhileOnlyCountriesAreLoadingDoesNotRestartRequests() =
        runTest(dispatcher) {
            val countriesGate = CompletableDeferred<Unit>()
            repository.countriesGateProvider = { countriesGate }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            runCurrent()

            assertTrue(viewModel.uiState.value.isLoadingCountries)
            assertEquals(listOf("user-1"), repository.profileCalls)
            assertEquals(listOf("user-1"), repository.tripsCalls)
            assertEquals(listOf("user-1"), repository.countriesCalls)

            viewModel.loadProfile("user-1")
            runCurrent()

            assertEquals(1, repository.profileCalls.size)
            assertEquals(1, repository.tripsCalls.size)
            assertEquals(1, repository.countriesCalls.size)

            countriesGate.complete(Unit)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isLoadingCountries)
        }

    @Test
    fun loadProfileForAlreadyLoadedUserDoesNotReload() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            assertEquals(1, repository.profileCalls.size)
            assertEquals(1, repository.tripsCalls.size)
            assertEquals(1, repository.countriesCalls.size)

            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            assertEquals(
                "user-1",
                viewModel.uiState.value.profile
                    ?.id,
            )
            assertEquals(1, repository.profileCalls.size)
            assertEquals(1, repository.tripsCalls.size)
            assertEquals(1, repository.countriesCalls.size)
        }

    @Test
    fun refreshAfterSuccessfulLoadReloadsAllSections() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            assertEquals(1, repository.profileCalls.size)
            assertEquals(1, repository.tripsCalls.size)
            assertEquals(1, repository.countriesCalls.size)

            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(2, repository.profileCalls.size)
            assertEquals(2, repository.tripsCalls.size)
            assertEquals(2, repository.countriesCalls.size)
            assertFalse(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isRefreshing)
        }

    @Test
    fun tripsFailureKeepsProfileAndRetryReloadsOnlyFailedSection() =
        runTest(dispatcher) {
            repository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.NETWORK, "offline")
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val failedState = viewModel.uiState.value
            assertNotNull(failedState.profile)
            assertFalse(failedState.isUnavailable)
            assertEquals(PublicProfileError.NETWORK, failedState.tripsError)

            repository.tripsResultProvider = {
                PublicTripsResult.Success(listOf(trip("trip-1", 10.0)))
            }
            viewModel.retry()
            advanceUntilIdle()

            val recoveredState = viewModel.uiState.value
            assertNull(recoveredState.tripsError)
            assertEquals(1, recoveredState.tripCount)
            assertEquals(1, repository.profileCalls.size)
            assertEquals(2, repository.tripsCalls.size)
            assertEquals(1, repository.countriesCalls.size)
        }

    @Test
    fun ignoresStaleProfileResponseAfterAnotherUserWasRequested() =
        runTest(dispatcher) {
            val staleGate = CompletableDeferred<Unit>()
            repository.ignoreCancellation = true
            repository.profileGateProvider = { userId ->
                if (userId == "user-1") staleGate else null
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            runCurrent()

            viewModel.loadProfile("user-2")
            advanceUntilIdle()

            assertEquals(
                "user-2",
                viewModel.uiState.value.profile
                    ?.id,
            )

            staleGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(
                "user-2",
                viewModel.uiState.value.profile
                    ?.id,
            )
        }

    @Test
    fun blankUserIdMarksStateUnavailableWithoutCallingRepository() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            viewModel.loadProfile("   ")
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.isUnavailable)
            assertTrue(repository.profileCalls.isEmpty())
            assertTrue(repository.tripsCalls.isEmpty())
        }

    @Test
    fun networkFailureIsExposedThroughState() =
        runTest(dispatcher) {
            repository.profileResultProvider = {
                PublicProfileResult.Failure(PublicProfileError.NETWORK, "offline")
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(PublicProfileError.NETWORK, state.profileError)
            assertEquals("offline", state.profileErrorMessage)
            assertFalse(state.isLoading)
            assertTrue(repository.tripsCalls.isEmpty())
            assertTrue(repository.countriesCalls.isEmpty())
        }

    private fun createViewModel() = PublicProfileViewModel(PublicProfileSession(repository))

    private fun trip(
        id: String,
        distanceKm: Double,
    ): PublicTrip =
        PublicTrip(
            id = id,
            title = "Trip $id",
            startDateMillis = 0L,
            endDateMillis = null,
            totalDistanceKm = distanceKm,
            transportTypes = emptyList(),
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
                        coordinates = emptyList(),
                    ),
                ),
        )
}
