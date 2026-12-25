package com.example.map.ui.account.home

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.ui.screens.HomeScreen
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsUiState
import com.example.map.ui.viewmodels.home.HomeUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeDisplaysProfileAndCallsTripButtonCallbacks() {
        var tripsClicked = false
        var createTripClicked = false

        composeRule.setContent {
            HomeScreen(
                onProfileClick = {},
                onLogoutClick = {},
                uiState =
                    HomeUiState(
                        firstName = "Tomasz",
                        lastName = "Kot",
                        isLoading = false,
                    ),
                onMyTripsClick = { tripsClicked = true },
                onNewTripClick = { createTripClicked = true },
            )
        }

        composeRule.onNodeWithText("TK").assertIsDisplayed()
        composeRule.onNodeWithText("Tomasz Kot").assertIsDisplayed()

        composeRule.onNodeWithTag("home_my_trips_button").performClick()
        composeRule.onNodeWithTag("home_new_trip_button").performClick()

        composeRule.runOnIdle {
            assertTrue(tripsClicked)
            assertTrue(createTripClicked)
        }
    }

    @Test
    fun discoverUsersButtonCallsCallback() {
        var discoverClicked = false

        composeRule.setContent {
            HomeScreen(
                onProfileClick = {},
                onLogoutClick = {},
                uiState = HomeUiState(isLoading = false),
                onDiscoverUsersClick = { discoverClicked = true },
            )
        }

        composeRule.onNodeWithTag("home_discover_users_button").performClick()

        composeRule.runOnIdle {
            assertTrue(discoverClicked)
        }
    }

    @Test
    fun profileErrorRetryButtonCallsCallback() {
        var retryClicked = false

        composeRule.setContent {
            HomeScreen(
                onProfileClick = {},
                onLogoutClick = {},
                uiState =
                    HomeUiState(
                        isLoading = false,
                        errorMessage = "Nie udało się pobrać danych profilu.",
                    ),
                onRetryProfileClick = { retryClicked = true },
            )
        }

        composeRule.onNodeWithText("Spróbuj ponownie").performClick()

        composeRule.runOnIdle {
            assertTrue(retryClicked)
        }
    }

    @Test
    fun homeEmbedsTravelAnalyticsAndForwardsYearSelection() {
        var selectedYear: Int? = null

        composeRule.setContent {
            HomeScreen(
                onProfileClick = {},
                onLogoutClick = {},
                uiState =
                    HomeUiState(
                        firstName = "Tomasz",
                        lastName = "Kot",
                        isLoading = false,
                    ),
                analyticsState =
                    TravelAnalyticsUiState(
                        availableYears = listOf(2025, 2024),
                        selectedYear = null,
                        analytics =
                            TravelAnalytics(
                                totalTrips = 5,
                                totalDistanceKm = 250.0,
                                transportDistances = TransportDistances(carKm = 250.0),
                                visitedCountriesCount = 2,
                                uniquePlacesCount = 4,
                            ),
                        isLoading = false,
                    ),
                onAnalyticsYearSelected = { selectedYear = it },
            )
        }

        composeRule
            .onNodeWithTag("travel_analytics_section")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_total_trips_value").assertTextEquals("5")
        composeRule.onNodeWithTag("analytics_scope_all").assertIsSelected()

        composeRule
            .onNodeWithTag("analytics_scope_2024")
            .performScrollTo()
            .performClick()
        composeRule.runOnIdle {
            assertEquals(2024, selectedYear)
        }
    }
}
