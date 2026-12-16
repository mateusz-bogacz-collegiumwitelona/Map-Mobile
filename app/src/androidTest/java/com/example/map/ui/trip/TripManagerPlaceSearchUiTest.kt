package com.example.map.ui.trip

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.ui.screens.trip.TripManagerScreen
import com.example.map.ui.viewmodels.trip.TripManagerUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripManagerPlaceSearchUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val warsaw =
        PlaceOption(
            id = "N:1",
            name = "Warszawa",
            countryName = "Polska",
            countryCode = "PL",
            latitude = 52.2297,
            longitude = 21.0122,
        )

    private fun showScreen(
        state: TripManagerUiState,
        onPlaceSelected: (PlaceOption) -> Unit = {},
    ) {
        composeRule.setContent {
            TripManagerScreen(
                state = state,
                onBackClick = {},
                onPlaceSelected = onPlaceSelected,
            )
        }
    }

    private fun searchState(
        placeSearchError: PlaceSearchError? = null,
        isResolvingPlace: Boolean = false,
    ) = TripManagerUiState(
        activePlaceSegmentId = 1L,
        placeQuery = "War",
        placeResults = listOf(warsaw),
        isResolvingPlace = isResolvingPlace,
        placeSearchError = placeSearchError,
    )

    @Test
    fun displaysSuggestionAndReportsSelection() {
        var selected: PlaceOption? = null
        showScreen(searchState()) { selected = it }

        composeRule.onNodeWithText("Polska / Warszawa").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_place_result_N:1").performClick()

        assertEquals(warsaw, selected)
    }

    @Test
    fun displaysTimeoutErrorMessage() {
        showScreen(searchState(placeSearchError = PlaceSearchError.TIMEOUT))

        composeRule
            .onNodeWithText(
                "Przekroczono czas oczekiwania na odpowiedź. Spróbuj ponownie.",
            ).assertIsDisplayed()
    }

    @Test
    fun displaysRateLimitErrorMessage() {
        showScreen(searchState(placeSearchError = PlaceSearchError.RATE_LIMITED))

        composeRule
            .onNodeWithText(
                "Zbyt wiele wyszukiwań. Odczekaj chwilę i spróbuj ponownie.",
            ).assertIsDisplayed()
    }

    @Test
    fun displaysResolvingState() {
        showScreen(searchState(isResolvingPlace = true))

        composeRule.onNodeWithText("Wybieranie miejsca…").assertIsDisplayed()
    }

    @Test
    fun displaysEmptyStateMessage() {
        showScreen(
            searchState().copy(
                placeResults = emptyList(),
                isResolvingPlace = false,
            ),
        )

        composeRule.onNodeWithText("Brak pasujących miejsc.").assertIsDisplayed()
    }
}
