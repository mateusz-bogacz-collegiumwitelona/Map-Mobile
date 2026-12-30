package com.example.map.ui.travelmap

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.ui.components.travelmap.TravelMapCard
import com.example.map.ui.viewmodels.travelmap.TravelMapUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TravelMapCardUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var opened = 0
    private var retried = 0

    @Test
    fun showsAPlaceholderWhileTheFirstMapLoads() {
        showCard(TravelMapUiState(isLoading = true))

        composeRule.onNodeWithTag("travel_map_loading", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("travel_map_card").assertHasNoClickAction()
    }

    @Test
    fun showsTheCountriesAndDistanceAndOpensTheFullMap() {
        showCard(TravelMapUiState(travelMap = berlinMap, isLoading = false))

        composeRule.onNodeWithTag("travel_map_summary", useUnmergedTree = true).assertTextEquals("2 kraje • 573 km")
        composeRule.onNodeWithTag("travel_map_card").assertHasClickAction().performClick()

        assertEquals(1, opened)
    }

    @Test
    fun keepsTheMapWithASmallSpinnerWhileItRefreshes() {
        showCard(TravelMapUiState(travelMap = berlinMap, isLoading = true))

        composeRule.onNodeWithTag("travel_map_summary", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("travel_map_refreshing", useUnmergedTree = true).assertIsDisplayed()
    }

    @Test
    fun invitesTheOwnerToAddTheFirstTrip() {
        showCard(TravelMapUiState(travelMap = emptyMap, isLoading = false))

        composeRule
            .onNodeWithTag("travel_map_empty", useUnmergedTree = true)
            .assertTextEquals("Nie masz jeszcze żadnych podróży. Dodaj pierwszą podróż, aby zobaczyć ją na mapie.")
        composeRule.onNodeWithTag("travel_map_card").assertHasNoClickAction()
    }

    @Test
    fun tellsVisitorsThatTheUserHasNoTrips() {
        showCard(TravelMapUiState(travelMap = emptyMap, isLoading = false), isReadOnly = true)

        composeRule
            .onNodeWithTag(
                "travel_map_empty",
                useUnmergedTree = true,
            ).assertTextEquals("Ten użytkownik nie ma jeszcze żadnych podróży.")
    }

    @Test
    fun saysWhenTheChosenYearHasNoTrips() {
        showCard(TravelMapUiState(year = 2021, travelMap = emptyMap, isLoading = false))

        composeRule.onNodeWithTag("travel_map_empty", useUnmergedTree = true).assertTextEquals("Brak podróży w wybranym roku (2021).")
    }

    @Test
    fun showsAnErrorThatCanBeRetried() {
        showCard(TravelMapUiState(isLoading = false, error = TravelMapError.NETWORK))

        composeRule.onNodeWithTag("travel_map_error", useUnmergedTree = true).assertIsDisplayed()
        composeRule.onNodeWithTag("travel_map_retry", useUnmergedTree = true).performClick()

        assertEquals(1, retried)
        assertEquals(0, opened)
    }

    private fun showCard(
        state: TravelMapUiState,
        isReadOnly: Boolean = false,
    ) {
        composeRule.setContent {
            TravelMapCard(
                uiState = state,
                onOpen = { opened++ },
                onRetry = { retried++ },
                isReadOnly = isReadOnly,
                styleUri = emptyTestStyle(),
            )
        }
    }
}
