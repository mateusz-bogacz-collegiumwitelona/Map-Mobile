package com.example.map.ui.user

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.auth.AuthTokens
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import com.example.map.domain.session.AccountSession
import com.example.map.domain.session.AuthSession
import com.example.map.domain.session.PublicProfileSession
import com.example.map.domain.session.UserSession
import com.example.map.testing.FakeAccountRepository
import com.example.map.testing.FakeAuthRepository
import com.example.map.testing.FakeCountryShapesRepository
import com.example.map.testing.FakeProfileStorage
import com.example.map.testing.FakePublicProfileRepository
import com.example.map.testing.FakeTokenStorage
import com.example.map.testing.FakeTravelAnalyticsRepository
import com.example.map.testing.FakeTravelMapRepository
import com.example.map.testing.FakeUserRepository
import com.example.map.ui.navigation.AppNavigation
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsViewModel
import com.example.map.ui.viewmodels.auth.AuthViewModel
import com.example.map.ui.viewmodels.home.HomeViewModel
import com.example.map.ui.viewmodels.travelmap.TravelMapViewModel
import com.example.map.ui.viewmodels.user.PublicProfileViewModel
import com.example.map.ui.viewmodels.user.PublicTripDetailsViewModel
import com.example.map.ui.viewmodels.user.UserDiscoveryViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDiscoveryNavigationUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingUserCardOpensPublicProfileForSelectedUser() {
        val userRepository = createUserRepository()
        setUpNavigation(userRepository, FakePublicProfileRepository())

        navigateToPublicProfile()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("travel_analytics_section")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("public_profile_user-1").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Profil publiczny").assertIsDisplayed()
        composeRule.onNodeWithText("Jan Kowalski").assertIsDisplayed()
    }

    @Test
    fun submittingUserReportFromPublicProfileClosesDialogAndShowsConfirmation() {
        val userRepository = createUserRepository()
        setUpNavigation(userRepository, FakePublicProfileRepository())

        navigateToPublicProfile()

        composeRule.onNodeWithTag("public_profile_report_button").performClick()
        composeRule.onNodeWithTag("report_anonymity_note").assertIsDisplayed()

        composeRule
            .onNodeWithTag("report_reason_input")
            .performTextInput("Użytkownik zamieszcza obraźliwe treści")

        composeRule.onNodeWithTag("report_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("public_profile_report_success_banner")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onAllNodesWithTag("report_anonymity_note").assertCountEquals(0)
        composeRule.onNodeWithText("Zgłoszenie zostało wysłane.").assertIsDisplayed()
        assertEquals(1, userRepository.reportCalls.size)
        assertEquals("user-1", userRepository.reportCalls.single().userId)
        assertEquals(
            "Użytkownik zamieszcza obraźliwe treści",
            userRepository.reportCalls.single().reason,
        )
    }

    @Test
    fun tappingTripOnPublicProfileOpensReadOnlyTripDetails() {
        val userRepository = createUserRepository()
        setUpNavigation(
            userRepository,
            FakePublicProfileRepository(
                tripsResult = PublicTripsResult.Success(listOf(sampleTrip())),
            ),
        )

        navigateToPublicProfile()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            runCatching {
                composeRule.onNodeWithTag("trips_list").performScrollToNode(hasTestTag("trip_card_trip-1"))
            }.isSuccess
        }

        composeRule.onNodeWithTag("trip_card_trip-1").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("trip_details_screen")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Wrocław → Warszawa")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithText("Silent Disco").assertIsDisplayed()
        composeRule
            .onNodeWithText("Wrocław → Warszawa")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun privatePublicProfileShowsFriendlyUnavailableState() {
        val userRepository = createUserRepository()
        setUpNavigation(
            userRepository,
            FakePublicProfileRepository(
                profileResult =
                    PublicProfileResult.Failure(
                        PublicProfileError.UNAVAILABLE,
                    ),
                tripsResult =
                    PublicTripsResult.Failure(
                        PublicProfileError.UNAVAILABLE,
                    ),
            ),
        )

        navigateToPublicProfile()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("public_profile_unavailable")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule
            .onNodeWithText("Ten profil jest prywatny lub niedostępny.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_retry").assertIsDisplayed()
    }

    private fun createUserRepository(): FakeUserRepository =
        FakeUserRepository().apply {
            resultProvider = { _, _ ->
                UserSearchResult.Success(
                    PagedData(
                        items =
                            listOf(
                                UserSummary(
                                    id = "user-1",
                                    firstName = "Jan",
                                    lastName = "Kowalski",
                                ),
                            ),
                        pageNumber = 1,
                        pageSize = 20,
                        totalCount = 1,
                        totalPages = 1,
                        hasPreviousPage = false,
                        hasNextPage = false,
                    ),
                )
            }
        }

    private fun setUpNavigation(
        userRepository: FakeUserRepository,
        profileRepository: FakePublicProfileRepository,
    ) {
        val accountSession =
            AccountSession(
                accountRepository = FakeAccountRepository(),
                profileRepository = userRepository,
                profileStorage = FakeProfileStorage(),
            )

        val authViewModel =
            AuthViewModel(
                authSession =
                    AuthSession(
                        tokenStorage =
                            FakeTokenStorage(
                                initialTokens =
                                    AuthTokens(
                                        accessToken = "access-test",
                                        refreshToken = "refresh-test",
                                    ),
                            ),
                        authRepository = FakeAuthRepository(),
                    ),
                accountSession = accountSession,
            )

        val homeViewModel = HomeViewModel(accountSession)
        val homeAnalyticsViewModel = TravelAnalyticsViewModel(FakeTravelAnalyticsRepository())
        val userSession = UserSession(userRepository)
        val publicProfileSession = PublicProfileSession(profileRepository)
        val discoveryViewModel = UserDiscoveryViewModel(userSession)
        val publicProfileViewModel =
            PublicProfileViewModel(
                userReportSession = userSession,
                session = publicProfileSession,
            )
        val homeTravelMapViewModel = TravelMapViewModel(FakeTravelMapRepository(), FakeCountryShapesRepository())
        val publicProfileTravelMapViewModel = TravelMapViewModel(FakeTravelMapRepository(), FakeCountryShapesRepository())
        val publicProfileAnalyticsViewModel =
            TravelAnalyticsViewModel(FakeTravelAnalyticsRepository())
        val publicTripDetailsViewModel = PublicTripDetailsViewModel(publicProfileSession)

        composeRule.setContent {
            AppNavigation(
                viewModel = authViewModel,
                homeViewModelFactory = { homeViewModel },
                homeAnalyticsViewModelFactory = { homeAnalyticsViewModel },
                homeTravelMapViewModelFactory = { homeTravelMapViewModel },
                userDiscoveryViewModelFactory = { discoveryViewModel },
                publicProfileViewModelFactory = { publicProfileViewModel },
                publicProfileAnalyticsViewModelFactory = { publicProfileAnalyticsViewModel },
                publicProfileTravelMapViewModelFactory = { publicProfileTravelMapViewModel },
                publicTripDetailsViewModelFactory = { publicTripDetailsViewModel },
            )
        }
    }

    private fun navigateToPublicProfile() {
        composeRule.onNodeWithTag("home_discover_users_button").performClick()
        composeRule.onNodeWithText("Inni użytkownicy").assertIsDisplayed()

        composeRule.onNodeWithTag("user_search_input").performTextInput("jan")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("user_card_user-1")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("user_card_user-1").performClick()
    }

    private fun sampleTrip() =
        PublicTrip(
            id = "trip-1",
            title = "Silent Disco",
            startDateMillis = 0L,
            endDateMillis = null,
            totalDistanceKm = 301.84,
            transportTypes = listOf(TransportType.TRAIN),
            segments =
                listOf(
                    TripRouteSegment(
                        segmentId = "public-segment-0",
                        orderIndex = 0,
                        originName = "Wrocław",
                        destinationName = "Warszawa",
                        transportType = TripTransportType.TRAIN,
                        distanceKm = 301.84,
                        isFallbackRoute = false,
                        coordinates = emptyList(),
                    ),
                ),
        )
}
