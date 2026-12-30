package com.example.map.ui.travelmap

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.ui.screens.travelmap.TravelMapScreen
import com.example.map.ui.viewmodels.travelmap.TravelMapUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TravelMapScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val pickedYears = mutableListOf<Int?>()
    private var closed = 0
    private var retried = 0

    @Test
    fun showsTheYearsAndReportsTheChosenOne() {
        showScreen(TravelMapUiState(year = 2024, availableYears = listOf(2024, 2023), travelMap = berlinMap, isLoading = false))

        composeRule.onNodeWithTag("travel_map_scope_2024").assertIsSelected()
        composeRule.onNodeWithTag("travel_map_scope_2023").performClick()
        composeRule.onNodeWithTag("travel_map_scope_all").performClick()

        assertEquals(listOf(2023, null), pickedYears)
    }

    @Test
    fun hidesTheYearChipsUntilTheYearsAreKnown() {
        showScreen(TravelMapUiState(travelMap = berlinMap, isLoading = false))

        composeRule.onAllNodesWithTag("travel_map_timeline").assertCountEquals(0)
    }

    @Test
    fun summarisesTheMap() {
        showScreen(TravelMapUiState(travelMap = berlinMap, isLoading = false))

        composeRule.onNodeWithTag("travel_map_screen_summary").assertIsDisplayed()
    }

    @Test
    fun saysWhenTheChosenYearIsEmpty() {
        showScreen(TravelMapUiState(year = 2022, availableYears = listOf(2024, 2022), travelMap = emptyMap, isLoading = false))

        composeRule.onNodeWithTag("travel_map_screen_summary").assertIsDisplayed()
    }

    @Test
    fun showsAnErrorThatCanBeRetried() {
        showScreen(TravelMapUiState(isLoading = false, error = TravelMapError.RATE_LIMITED))

        composeRule.onNodeWithTag("travel_map_screen_error").assertIsDisplayed()
        composeRule.onNodeWithTag("travel_map_screen_retry").performClick()

        assertEquals(1, retried)
    }

    @Test
    fun showsASpinnerWhileTheMapLoads() {
        showScreen(TravelMapUiState(isLoading = true))

        composeRule.onNodeWithTag("travel_map_screen_loading").assertIsDisplayed()
    }

    @Test
    fun theCloseButtonLeavesTheScreen() {
        showScreen(TravelMapUiState(travelMap = berlinMap, isLoading = false))

        composeRule.onNodeWithContentDescription("Zamknij pełny ekran").performClick()

        assertEquals(1, closed)
    }

    private fun showScreen(state: TravelMapUiState) {
        composeRule.setContent {
            TravelMapScreen(
                uiState = state,
                onBackClick = { closed++ },
                onYearSelected = { pickedYears += it },
                onRetry = { retried++ },
                onOpenTrip = {},
                styleUri = emptyTestStyle(),
            )
        }
    }
}
