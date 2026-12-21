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
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.session.PublicProfileSession
import com.example.map.domain.session.UserSession
import com.example.map.domain.validation.ReportReasonValidator
import com.example.map.testing.FakePublicProfileRepository
import com.example.map.testing.FakeUserRepository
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
    private lateinit var userRepository: FakeUserRepository
    private lateinit var publicProfileRepository: FakePublicProfileRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        userRepository = FakeUserRepository()
        publicProfileRepository = FakePublicProfileRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsWithClosedDialogAndEmptyState() {
        val viewModel = createViewModel()
        val state = viewModel.uiState.value

        assertFalse(state.isReportDialogVisible)
        assertEquals("", state.reportReason)
        assertFalse(state.isSubmittingReport)
        assertFalse(state.canSubmitReport)
        assertNull(state.reportError)
        assertNull(state.reportSuccessMessage)
    }

    @Test
    fun openAndDismissReportDialogResetsFormState() {
        val viewModel = createViewModel()

        viewModel.openReportDialog()
        assertTrue(viewModel.uiState.value.isReportDialogVisible)

        viewModel.onReportReasonChange("Nieodpowiednie zachowanie")
        assertEquals("Nieodpowiednie zachowanie", viewModel.uiState.value.reportReason)

        viewModel.dismissReportDialog()
        assertFalse(viewModel.uiState.value.isReportDialogVisible)
        assertEquals("", viewModel.uiState.value.reportReason)
    }

    @Test
    fun validatesReasonLengthAfterTrimmingAndCapsAtMaxLength() {
        val viewModel = createViewModel()
        viewModel.openReportDialog()

        assertFalse(viewModel.uiState.value.canSubmitReport)
        assertFalse(viewModel.uiState.value.isReasonTooShort)

        viewModel.onReportReasonChange("   abcd   ")
        assertEquals(4, viewModel.uiState.value.trimmedLength)
        assertTrue(viewModel.uiState.value.isReasonTooShort)
        assertFalse(viewModel.uiState.value.canSubmitReport)

        viewModel.onReportReasonChange("  abcde  ")
        assertEquals(5, viewModel.uiState.value.trimmedLength)
        assertFalse(viewModel.uiState.value.isReasonTooShort)
        assertTrue(viewModel.uiState.value.canSubmitReport)

        viewModel.onReportReasonChange("x".repeat(550))
        assertEquals(ReportReasonValidator.MAX_LENGTH, viewModel.uiState.value.reportReason.length)
        assertTrue(viewModel.uiState.value.canSubmitReport)
    }

    @Test
    fun submitReportIgnoresInvalidReasonOrBlankUserId() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            viewModel.openReportDialog()
            viewModel.onReportReasonChange("abc")

            viewModel.submitReport("user-1")
            advanceUntilIdle()
            assertTrue(userRepository.reportCalls.isEmpty())

            viewModel.onReportReasonChange("Poprawny powód zgłoszenia")
            viewModel.submitReport("   ")
            advanceUntilIdle()
            assertTrue(userRepository.reportCalls.isEmpty())
        }

    @Test
    fun successfulSubmissionShowsLoadingThenClosesDialogAndSetsSuccessMessage() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            userRepository.reportGate = gate

            val viewModel = createViewModel()
            viewModel.openReportDialog()
            viewModel.onReportReasonChange("  Użytkownik publikuje spam  ")

            viewModel.submitReport("user-42")
            runCurrent()

            assertTrue(viewModel.uiState.value.isSubmittingReport)
            assertFalse(viewModel.uiState.value.canSubmitReport)

            viewModel.dismissReportDialog()
            assertTrue(viewModel.uiState.value.isReportDialogVisible)

            gate.complete(Unit)
            advanceUntilIdle()

            val finalState = viewModel.uiState.value
            assertFalse(finalState.isSubmittingReport)
            assertFalse(finalState.isReportDialogVisible)
            assertEquals("", finalState.reportReason)
            assertNull(finalState.reportError)
            assertEquals("Zgłoszenie zostało wysłane.", finalState.reportSuccessMessage)
            assertEquals(1, userRepository.reportCalls.size)
            assertEquals("user-42", userRepository.reportCalls.single().userId)
            assertEquals("Użytkownik publikuje spam", userRepository.reportCalls.single().reason)

            viewModel.consumeSuccessMessage()
            assertNull(viewModel.uiState.value.reportSuccessMessage)
        }

    @Test
    fun failedSubmissionKeepsDialogOpenWithErrorAndClearsErrorOnInputChange() =
        runTest(dispatcher) {
            userRepository.reportResult =
                ReportUserResult.Failure(
                    error = ReportUserError.NETWORK,
                    message = "Brak internetu",
                )

            val viewModel = createViewModel()
            viewModel.openReportDialog()
            viewModel.onReportReasonChange("Spam na profilu")

            viewModel.submitReport("user-42")
            advanceUntilIdle()

            val errorState = viewModel.uiState.value
            assertTrue(errorState.isReportDialogVisible)
            assertFalse(errorState.isSubmittingReport)
            assertEquals(ReportUserError.NETWORK, errorState.reportError)
            assertEquals("Brak internetu", errorState.reportErrorMessage)
            assertNull(errorState.reportSuccessMessage)

            viewModel.onReportReasonChange("Spam na profilu!")
            assertNull(viewModel.uiState.value.reportError)
            assertNull(viewModel.uiState.value.reportErrorMessage)
        }

    @Test
    fun loadProfileLoadsAllSectionsAndComputesStats() =
        runTest(dispatcher) {
            publicProfileRepository.profileResultProvider = {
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
            publicProfileRepository.tripsResultProvider = {
                PublicTripsResult.Success(
                    listOf(trip("trip-1", 120.0), trip("trip-2", 80.5)),
                )
            }
            publicProfileRepository.countriesResultProvider = {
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
            assertEquals(listOf("user-1"), publicProfileRepository.profileCalls)
            assertEquals(listOf("user-1"), publicProfileRepository.tripsCalls)
            assertEquals(listOf("user-1"), publicProfileRepository.countriesCalls)
        }

    @Test
    fun privateProfileMarksStateUnavailable() =
        runTest(dispatcher) {
            publicProfileRepository.profileResultProvider = {
                PublicProfileResult.Failure(
                    PublicProfileError.UNAVAILABLE,
                    "User was not found.",
                )
            }
            publicProfileRepository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.UNAVAILABLE)
            }
            publicProfileRepository.countriesResultProvider = {
                PublicCountriesResult.Failure(PublicProfileError.UNAVAILABLE)
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isUnavailable)
            assertEquals(PublicProfileError.UNAVAILABLE, state.profileError)
            assertFalse(state.isLoading)
            assertTrue(publicProfileRepository.tripsCalls.isEmpty())
            assertTrue(publicProfileRepository.countriesCalls.isEmpty())
        }

    @Test
    fun privateProfileFromSuccessResponseIsUnavailableWithoutLoadingSections() =
        runTest(dispatcher) {
            publicProfileRepository.profileResultProvider = {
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
            assertTrue(publicProfileRepository.tripsCalls.isEmpty())
            assertTrue(publicProfileRepository.countriesCalls.isEmpty())
        }

    @Test
    fun profileIsFetchedBeforeTripsAndCountries() =
        runTest(dispatcher) {
            val profileGate = CompletableDeferred<Unit>()
            publicProfileRepository.profileGateProvider = { profileGate }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            runCurrent()

            assertEquals(listOf("user-1"), publicProfileRepository.profileCalls)
            assertTrue(publicProfileRepository.tripsCalls.isEmpty())
            assertTrue(publicProfileRepository.countriesCalls.isEmpty())
            assertTrue(viewModel.uiState.value.isLoadingProfile)

            profileGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(listOf("user-1"), publicProfileRepository.tripsCalls)
            assertEquals(listOf("user-1"), publicProfileRepository.countriesCalls)
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun loadProfileWhileOnlyCountriesAreLoadingDoesNotRestartRequests() =
        runTest(dispatcher) {
            val countriesGate = CompletableDeferred<Unit>()
            publicProfileRepository.countriesGateProvider = { countriesGate }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            runCurrent()

            assertTrue(viewModel.uiState.value.isLoadingCountries)
            assertEquals(listOf("user-1"), publicProfileRepository.profileCalls)
            assertEquals(listOf("user-1"), publicProfileRepository.tripsCalls)
            assertEquals(listOf("user-1"), publicProfileRepository.countriesCalls)

            viewModel.loadProfile("user-1")
            runCurrent()

            assertEquals(1, publicProfileRepository.profileCalls.size)
            assertEquals(1, publicProfileRepository.tripsCalls.size)
            assertEquals(1, publicProfileRepository.countriesCalls.size)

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

            assertEquals(1, publicProfileRepository.profileCalls.size)
            assertEquals(1, publicProfileRepository.tripsCalls.size)
            assertEquals(1, publicProfileRepository.countriesCalls.size)

            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            assertEquals(
                "user-1",
                viewModel.uiState.value.profile
                    ?.id,
            )
            assertEquals(1, publicProfileRepository.profileCalls.size)
            assertEquals(1, publicProfileRepository.tripsCalls.size)
            assertEquals(1, publicProfileRepository.countriesCalls.size)
        }

    @Test
    fun refreshAfterSuccessfulLoadReloadsAllSections() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            assertEquals(1, publicProfileRepository.profileCalls.size)
            assertEquals(1, publicProfileRepository.tripsCalls.size)
            assertEquals(1, publicProfileRepository.countriesCalls.size)

            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(2, publicProfileRepository.profileCalls.size)
            assertEquals(2, publicProfileRepository.tripsCalls.size)
            assertEquals(2, publicProfileRepository.countriesCalls.size)
            assertFalse(viewModel.uiState.value.isLoading)
            assertFalse(viewModel.uiState.value.isRefreshing)
        }

    @Test
    fun tripsFailureKeepsProfileAndRetryReloadsOnlyFailedSection() =
        runTest(dispatcher) {
            publicProfileRepository.tripsResultProvider = {
                PublicTripsResult.Failure(PublicProfileError.NETWORK, "offline")
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val failedState = viewModel.uiState.value
            assertNotNull(failedState.profile)
            assertFalse(failedState.isUnavailable)
            assertEquals(PublicProfileError.NETWORK, failedState.tripsError)

            publicProfileRepository.tripsResultProvider = {
                PublicTripsResult.Success(listOf(trip("trip-1", 10.0)))
            }
            viewModel.retry()
            advanceUntilIdle()

            val recoveredState = viewModel.uiState.value
            assertNull(recoveredState.tripsError)
            assertEquals(1, recoveredState.tripCount)
            assertEquals(1, publicProfileRepository.profileCalls.size)
            assertEquals(2, publicProfileRepository.tripsCalls.size)
            assertEquals(1, publicProfileRepository.countriesCalls.size)
        }

    @Test
    fun ignoresStaleProfileResponseAfterAnotherUserWasRequested() =
        runTest(dispatcher) {
            val staleGate = CompletableDeferred<Unit>()
            publicProfileRepository.ignoreCancellation = true
            publicProfileRepository.profileGateProvider = { userId ->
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
            assertTrue(publicProfileRepository.profileCalls.isEmpty())
            assertTrue(publicProfileRepository.tripsCalls.isEmpty())
        }

    @Test
    fun networkFailureIsExposedThroughState() =
        runTest(dispatcher) {
            publicProfileRepository.profileResultProvider = {
                PublicProfileResult.Failure(PublicProfileError.NETWORK, "offline")
            }

            val viewModel = createViewModel()
            viewModel.loadProfile("user-1")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(PublicProfileError.NETWORK, state.profileError)
            assertEquals("offline", state.profileErrorMessage)
            assertFalse(state.isLoading)
            assertTrue(publicProfileRepository.tripsCalls.isEmpty())
            assertTrue(publicProfileRepository.countriesCalls.isEmpty())
        }

    private fun createViewModel() =
        PublicProfileViewModel(
            userReportSession = UserSession(userRepository),
            session = PublicProfileSession(publicProfileRepository),
        )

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
