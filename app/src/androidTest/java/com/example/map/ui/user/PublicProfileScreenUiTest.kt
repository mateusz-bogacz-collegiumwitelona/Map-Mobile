package com.example.map.ui.user

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.VisitedCountrySummary
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicUserProfile
import com.example.map.ui.screens.user.PublicProfileScreen
import com.example.map.ui.viewmodels.user.PublicProfileUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PublicProfileScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun displaysProfileStatsAndReadOnlyTrips() {
        var openedTripId: String? = null

        setContent(
            uiState =
                PublicProfileUiState(
                    profile = profile(),
                    trips = listOf(trip("trip-1"), trip("trip-2")),
                    visitedCountries =
                        listOf(
                            VisitedCountrySummary("PL", "Polska"),
                            VisitedCountrySummary("DE", "Niemcy"),
                        ),
                ),
            onViewTripClick = { openedTripId = it },
        )

        composeRule.onNodeWithTag("public_profile_user-1").assertIsDisplayed()
        composeRule.onNodeWithText("Jan Kowalski").assertIsDisplayed()
        composeRule.onNodeWithText("Podróżnik").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_stats").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_trip_count").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_distance").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_country_count").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_card_trip-1").assertIsDisplayed()

        composeRule.onAllNodesWithTag("trip_edit_trip-1").assertCountEquals(0)
        composeRule.onAllNodesWithTag("trip_delete_trip-1").assertCountEquals(0)
        composeRule.onAllNodesWithTag("trips_create_first").assertCountEquals(0)

        composeRule.onNodeWithTag("trip_card_trip-1").performClick()
        assertEquals("trip-1", openedTripId)
    }

    @Test
    fun privateOrMissingProfileShowsFriendlyMessageAndRetry() {
        var retried = false

        setContent(
            uiState =
                PublicProfileUiState(
                    profileError = PublicProfileError.UNAVAILABLE,
                ),
            onRetryClick = { retried = true },
        )

        composeRule.onNodeWithTag("public_profile_unavailable").assertIsDisplayed()
        composeRule
            .onNodeWithText("Ten profil jest prywatny lub niedostępny.")
            .assertIsDisplayed()

        composeRule.onNodeWithTag("public_profile_retry").performClick()
        assertTrue(retried)
    }

    @Test
    fun privateProfileFromSuccessStateShowsUnavailableWithoutDetails() {
        setContent(
            uiState =
                PublicProfileUiState(
                    profile = profile().copy(isPublic = false),
                ),
        )

        composeRule.onNodeWithTag("public_profile_unavailable").assertIsDisplayed()
        composeRule
            .onNodeWithText("Ten profil jest prywatny lub niedostępny.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Podróżnik").assertCountEquals(0)
    }

    @Test
    fun refreshGestureUsesSeparateRefreshAction() {
        var refreshed = false
        var retried = false

        setContent(
            uiState =
                PublicProfileUiState(
                    profile = profile(),
                    trips = listOf(trip("trip-1")),
                ),
            onRefresh = { refreshed = true },
            onRetryClick = { retried = true },
        )

        composeRule
            .onNodeWithTag("trips_pull_to_refresh")
            .performTouchInput { swipeDown() }

        assertTrue(refreshed)
        assertTrue(!retried)
    }

    @Test
    fun externalProfileExposesNoProfileEditingControls() {
        setContent(
            uiState = PublicProfileUiState(profile = profile()),
        )

        composeRule.onAllNodesWithTag("profile_first_name").assertCountEquals(0)
        composeRule.onAllNodesWithTag("profile_last_name").assertCountEquals(0)
        composeRule.onAllNodesWithTag("profile_visibility_toggle").assertCountEquals(0)
        composeRule.onAllNodesWithTag("profile_save").assertCountEquals(0)
    }

    @Test
    fun countryStatShowsPlaceholderWhenCountriesFail() {
        setContent(
            uiState =
                PublicProfileUiState(
                    profile = profile(),
                    countriesError = PublicProfileError.NETWORK,
                ),
        )

        composeRule.onNodeWithText("—").assertIsDisplayed()
    }

    @Test
    fun tripStatsShowPlaceholderWhenTripsFail() {
        setContent(
            uiState =
                PublicProfileUiState(
                    profile = profile(),
                    tripsError = PublicProfileError.NETWORK,
                ),
        )

        composeRule.onNodeWithTag("public_profile_trip_count").assertTextEquals("—")
        composeRule.onNodeWithTag("public_profile_distance").assertTextEquals("—")
    }

    @Test
    fun tripStatsShowPlaceholderWhileTripsAreLoading() {
        setContent(
            uiState =
                PublicProfileUiState(
                    profile = profile(),
                    isLoadingTrips = true,
                ),
        )

        composeRule.onNodeWithTag("public_profile_trip_count").assertTextEquals("—")
        composeRule.onNodeWithTag("public_profile_distance").assertTextEquals("—")
    }

    @Test
    fun loadingStateShowsSpinner() {
        setContent(
            uiState = PublicProfileUiState(isLoadingProfile = true),
        )

        composeRule.onNodeWithTag("public_profile_loading").assertIsDisplayed()
    }

    @Test
    fun emptyTripsShowReadOnlyMessageWithoutCreateButton() {
        setContent(
            uiState = PublicProfileUiState(profile = profile()),
        )

        composeRule
            .onNodeWithText("Ten użytkownik nie ma jeszcze żadnych podróży.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithTag("trips_create_first").assertCountEquals(0)
    }

    @Test
    fun backButtonCallsCallback() {
        var wentBack = false

        setContent(
            uiState = PublicProfileUiState(profile = profile()),
            onBackClick = { wentBack = true },
        )

        composeRule.onNodeWithTag("public_profile_back_button").performClick()
        assertTrue(wentBack)
    }

    private fun setContent(
        uiState: PublicProfileUiState,
        onBackClick: () -> Unit = {},
        onRetryClick: () -> Unit = {},
        onRefresh: () -> Unit = {},
        onViewTripClick: (String) -> Unit = {},
    ) {
        composeRule.setContent {
            PublicProfileScreen(
                userId = "user-1",
                fallbackDisplayName = "Jan Kowalski",
                uiState = uiState,
                onBackClick = onBackClick,
                onRetryClick = onRetryClick,
                onRefresh = onRefresh,
                onViewTripClick = onViewTripClick,
            )
        }
    }

    private fun profile() =
        PublicUserProfile(
            id = "user-1",
            firstName = "Jan",
            lastName = "Kowalski",
            bio = "Podróżnik",
            isPublic = true,
        )

    private fun trip(id: String) =
        PublicTrip(
            id = id,
            title = "Wycieczka $id",
            startDateMillis = 0L,
            endDateMillis = null,
            totalDistanceKm = 120.0,
            transportTypes = listOf(TransportType.TRAIN),
            segments =
                listOf(
                    TripRouteSegment(
                        segmentId = "public-segment-0",
                        orderIndex = 0,
                        originName = "Wrocław",
                        destinationName = "Warszawa",
                        transportType = TripTransportType.TRAIN,
                        distanceKm = 120.0,
                        isFallbackRoute = false,
                        coordinates = emptyList(),
                    ),
                ),
        )
}
