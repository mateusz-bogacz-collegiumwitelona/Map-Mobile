package com.example.map.ui.analytics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsError
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import com.example.map.testing.FakeTravelAnalyticsRepository
import com.example.map.ui.components.analytics.TravelAnalyticsSection
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class TravelAnalyticsSectionUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun rendersSummaryMetricsAndTransportBreakdown() {
        val state =
            TravelAnalyticsUiState(
                availableYears = listOf(2025, 2024),
                selectedYear = null,
                analytics = sampleAnalytics(),
                isLoading = false,
            )

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState = state,
                onYearSelected = {},
                onRetry = {},
            )
        }

        composeRule.onNodeWithTag("travel_analytics_section").assertIsDisplayed()
        composeRule.onNodeWithText("Statystyki podróży").assertIsDisplayed()
        composeRule.onNodeWithText("Ukończone podróże").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_total_trips_value").assertTextEquals("7")
        composeRule
            .onNodeWithTag("analytics_total_distance_value")
            .assertTextEquals(kilometers(1234.5))
        composeRule.onNodeWithTag("analytics_visited_countries_value").assertTextEquals("4")
        composeRule.onNodeWithTag("analytics_unique_places_value").assertTextEquals("12")

        composeRule.onNodeWithTag("analytics_distance_car").assertTextEquals(kilometers(100.25))
        composeRule.onNodeWithTag("analytics_distance_plane").assertTextEquals(kilometers(900.5))
        composeRule.onNodeWithTag("analytics_distance_train").assertTextEquals(kilometers(50.0))
        composeRule.onNodeWithTag("analytics_distance_other").assertTextEquals(kilometers(183.75))
        composeRule.onNodeWithContentDescription("Samochód").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Samolot").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pociąg").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Inny").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_scope_all").assertIsSelected()
        composeRule.onNodeWithTag("analytics_scope_2025").assertIsNotSelected()
    }

    @Test
    fun loadingStateShowsInlineSkeletonPlaceholders() {
        val state =
            TravelAnalyticsUiState(
                availableYears = listOf(2025, 2024),
                selectedYear = 2025,
                analytics = null,
                isLoading = true,
            )

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState = state,
                onYearSelected = {},
                onRetry = {},
            )
        }

        composeRule.onNodeWithTag("analytics_loading").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_skeleton_metric_0").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_skeleton_metric_3").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_skeleton_bar_0").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_skeleton_bar_3").assertIsDisplayed()
        composeRule.onAllNodesWithTag("analytics_data").assertCountEquals(0)
        composeRule.onAllNodesWithTag("analytics_error_banner").assertCountEquals(0)
        composeRule.onAllNodesWithTag("analytics_empty").assertCountEquals(0)
        composeRule.onNodeWithTag("analytics_scope_2025").assertIsSelected()
    }

    @Test
    fun networkErrorShowsBannerAndRetryCallback() {
        var retryClicks = 0

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        isLoading = false,
                        error = TravelAnalyticsError.NETWORK,
                    ),
                onYearSelected = {},
                onRetry = { retryClicks++ },
            )
        }

        composeRule.onNodeWithTag("analytics_error_banner").assertIsDisplayed()
        composeRule.onNodeWithText("Brak połączenia z internetem.").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_retry").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun unknownErrorUsesBackendMessageOrFallback() {
        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        isLoading = false,
                        error = TravelAnalyticsError.UNKNOWN,
                        errorMessage = "Serwer chwilowo niedostępny",
                    ),
                onYearSelected = {},
                onRetry = {},
            )
        }

        composeRule.onNodeWithText("Serwer chwilowo niedostępny").assertIsDisplayed()
    }

    @Test
    fun notFoundErrorShowsUnavailableMessage() {
        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        isLoading = false,
                        error = TravelAnalyticsError.NOT_FOUND,
                    ),
                onYearSelected = {},
                onRetry = {},
            )
        }

        composeRule
            .onNodeWithText("Statystyki są niedostępne dla tego profilu.")
            .assertIsDisplayed()
    }

    @Test
    fun yearsErrorKeepsAnalyticsVisibleAndRetriesYearsSeparately() {
        var retryClicks = 0
        var yearsRetryClicks = 0

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        analytics = sampleAnalytics(),
                        availableYears = emptyList(),
                        isLoading = false,
                        yearsError = TravelAnalyticsError.NETWORK,
                    ),
                onYearSelected = {},
                onRetry = { retryClicks++ },
                onRetryYears = { yearsRetryClicks++ },
            )
        }

        composeRule.onNodeWithTag("analytics_data").assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_total_trips_value").assertTextEquals("7")
        composeRule.onNodeWithTag("analytics_years_error_banner").assertIsDisplayed()
        composeRule
            .onNodeWithText("Brak połączenia z internetem. Nie udało się pobrać lat.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithTag("analytics_error_banner").assertCountEquals(0)

        composeRule.onNodeWithTag("analytics_years_retry").performClick()

        assertEquals(1, yearsRetryClicks)
        assertEquals(0, retryClicks)
    }

    @Test
    fun ownerEmptyStateShowsGuidanceAndHidesTimelineWhenNoYears() {
        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        analytics = zeroAnalytics(),
                        availableYears = emptyList(),
                        isLoading = false,
                    ),
                onYearSelected = {},
                onRetry = {},
                isReadOnly = false,
            )
        }

        composeRule.onNodeWithTag("analytics_empty").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Nie masz jeszcze żadnych podróży. Dodaj pierwszą podróż, aby zobaczyć statystyki.",
            ).assertIsDisplayed()
        composeRule.onAllNodesWithTag("analytics_timeline").assertCountEquals(0)
    }

    @Test
    fun readOnlyEmptyStateShowsProfileSpecificMessage() {
        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        analytics = zeroAnalytics(),
                        isLoading = false,
                    ),
                onYearSelected = {},
                onRetry = {},
                isReadOnly = true,
            )
        }

        composeRule
            .onNodeWithText("Ten użytkownik nie ma jeszcze żadnych podróży.")
            .assertIsDisplayed()
    }

    @Test
    fun emptySelectedYearShowsYearSpecificMessage() {
        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        availableYears = listOf(2025, 2024),
                        selectedYear = 2024,
                        analytics = zeroAnalytics(),
                        isLoading = false,
                    ),
                onYearSelected = {},
                onRetry = {},
            )
        }

        composeRule.onNodeWithTag("analytics_empty").assertIsDisplayed()
        composeRule
            .onNodeWithText("Brak podróży w wybranym roku (2024).")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("analytics_scope_2024").assertIsSelected()
    }

    @Test
    fun selectingAllTimeAndYearChipsEmitsCallbacks() {
        var selectedYear: Int? = -1

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        availableYears = listOf(2025, 2024, 2023),
                        selectedYear = 2024,
                        analytics = sampleAnalytics(),
                        isLoading = false,
                    ),
                onYearSelected = { selectedYear = it },
                onRetry = {},
            )
        }

        composeRule.onNodeWithTag("analytics_scope_2024").assertIsSelected()
        composeRule.onNodeWithTag("analytics_scope_2025").assertIsNotSelected().performClick()
        assertEquals(2025, selectedYear)

        composeRule.onNodeWithTag("analytics_scope_all").performClick()
        assertEquals(null, selectedYear)
    }

    @Test
    fun manyYearsAreHorizontallyScrollableAndClickable() {
        var selectedYear: Int? = -1
        val years = (2025 downTo 2010).toList()

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState =
                    TravelAnalyticsUiState(
                        availableYears = years,
                        selectedYear = null,
                        analytics = sampleAnalytics(),
                        isLoading = false,
                    ),
                onYearSelected = { selectedYear = it },
                onRetry = {},
            )
        }

        composeRule.onNodeWithTag("analytics_timeline").assertIsDisplayed()
        composeRule
            .onNodeWithTag("analytics_scope_2010")
            .performScrollTo()
            .performClick()

        assertEquals(2010, selectedYear)
    }

    @Test
    fun zeroDistanceWithRecordedTripRendersTransportRows() {
        val state =
            TravelAnalyticsUiState(
                availableYears = listOf(2025),
                analytics =
                    TravelAnalytics(
                        totalTrips = 1,
                        totalDistanceKm = 0.0,
                        transportDistances = TransportDistances(),
                        visitedCountriesCount = 0,
                        uniquePlacesCount = 0,
                    ),
                isLoading = false,
            )

        composeRule.setContent {
            TravelAnalyticsSection(
                uiState = state,
                onYearSelected = {},
                onRetry = {},
            )
        }

        composeRule.onNodeWithTag("analytics_data").assertIsDisplayed()
        composeRule
            .onNodeWithTag("analytics_total_distance_value")
            .assertTextEquals(kilometers(0.0))
        composeRule.onNodeWithTag("analytics_distance_car").assertTextEquals(kilometers(0.0))
        composeRule.onNodeWithTag("analytics_distance_plane").assertTextEquals(kilometers(0.0))
        composeRule.onNodeWithTag("analytics_distance_train").assertTextEquals(kilometers(0.0))
        composeRule.onNodeWithTag("analytics_distance_other").assertTextEquals(kilometers(0.0))
        composeRule.onNodeWithTag("analytics_bar_car").assertExists()
        composeRule.onNodeWithTag("analytics_bar_plane").assertExists()
    }

    @Test
    fun componentEmbedsInsideScrollableCardWithoutBreakingHost() {
        composeRule.setContent {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
            ) {
                Text(text = "Nagłówek profilu", modifier = Modifier.testTag("host_header"))
                Card(
                    modifier =
                        Modifier
                            .padding(vertical = 12.dp)
                            .testTag("host_card"),
                ) {
                    TravelAnalyticsSection(
                        uiState =
                            TravelAnalyticsUiState(
                                availableYears = (2025 downTo 2015).toList(),
                                analytics = sampleAnalytics(),
                                isLoading = false,
                            ),
                        onYearSelected = {},
                        onRetry = {},
                    )
                }
                Text(text = "Treść pod kartą", modifier = Modifier.testTag("host_footer"))
            }
        }

        composeRule.onNodeWithTag("host_header").assertIsDisplayed()
        composeRule.onNodeWithTag("host_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("travel_analytics_section").assertIsDisplayed()
        composeRule
            .onNodeWithTag("analytics_scope_2015")
            .performScrollTo()
            .performClick()
        composeRule.onNodeWithTag("host_footer").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun viewModelRefreshesMetricsWhenYearChipIsSelected() {
        val repository =
            FakeTravelAnalyticsRepository().apply {
                yearsResult = AvailableYearsResult.Success(listOf(2025, 2024))
                analyticsResultProvider = { _, year ->
                    TravelAnalyticsResult.Success(
                        when (year) {
                            null ->
                                TravelAnalytics(
                                    totalTrips = 9,
                                    totalDistanceKm = 100.0,
                                    transportDistances = TransportDistances(carKm = 100.0),
                                    visitedCountriesCount = 2,
                                    uniquePlacesCount = 5,
                                )

                            2024 ->
                                TravelAnalytics(
                                    totalTrips = 3,
                                    totalDistanceKm = 42.0,
                                    transportDistances = TransportDistances(planeKm = 42.0),
                                    visitedCountriesCount = 8,
                                    uniquePlacesCount = 11,
                                )

                            else ->
                                TravelAnalytics(
                                    totalTrips = 5,
                                    totalDistanceKm = 55.0,
                                    transportDistances = TransportDistances(trainKm = 55.0),
                                    visitedCountriesCount = 6,
                                    uniquePlacesCount = 7,
                                )
                        },
                    )
                }
            }
        val viewModel =
            com.example.map.ui.viewmodels.analytics.TravelAnalyticsViewModel(
                repository,
            )

        composeRule.setContent {
            val state by viewModel.uiState.collectAsState()
            LaunchedEffect(Unit) {
                viewModel.load("user-1")
            }
            TravelAnalyticsSection(
                uiState = state,
                onYearSelected = viewModel::selectYear,
                onRetry = viewModel::retry,
                onRetryYears = viewModel::retryYears,
            )
        }

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("analytics_total_trips_value")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeRule.onNodeWithTag("analytics_total_trips_value").assertTextEquals("9")
        composeRule.onNodeWithTag("analytics_scope_all").assertIsSelected()

        composeRule.onNodeWithTag("analytics_scope_2024").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithText("3").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("analytics_total_trips_value").assertTextEquals("3")
        composeRule.onNodeWithTag("analytics_visited_countries_value").assertTextEquals("8")
        composeRule.onNodeWithTag("analytics_unique_places_value").assertTextEquals("11")
        composeRule.onNodeWithTag("analytics_scope_2024").assertIsSelected()
        composeRule.onNodeWithTag("analytics_scope_all").assertIsNotSelected()

        assertTrue(repository.yearsCalls == listOf("user-1"))
        assertEquals(
            listOf<Int?>(null, 2024),
            repository.analyticsCalls.map { it.year },
        )
        assertTrue(repository.analyticsCalls.all { it.userId == "user-1" })
    }

    private fun sampleAnalytics() =
        TravelAnalytics(
            totalTrips = 7,
            totalDistanceKm = 1234.5,
            transportDistances =
                TransportDistances(
                    carKm = 100.25,
                    planeKm = 900.5,
                    trainKm = 50.0,
                    otherKm = 183.75,
                ),
            visitedCountriesCount = 4,
            uniquePlacesCount = 12,
        )

    private fun zeroAnalytics() =
        TravelAnalytics(
            totalTrips = 0,
            totalDistanceKm = 0.0,
            transportDistances = TransportDistances(),
            visitedCountriesCount = 0,
            uniquePlacesCount = 0,
        )

    private fun kilometers(distanceKm: Double): String = String.format(Locale.getDefault(), "%.1f km", distanceKm)
}
