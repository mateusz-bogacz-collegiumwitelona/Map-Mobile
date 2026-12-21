package com.example.map.ui.trip

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.ui.screens.trip.TripDetailsScreen
import com.example.map.ui.viewmodels.trip.TripDetailsUiState
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripDetailsScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val trip =
        TripDetails(
            id = "trip-1",
            draft =
                TripDraft(
                    title = "Silent Disco",
                    description = "Wyjazd do Warszawy",
                    startDateMillis = 1_000L,
                    endDateMillis = 2_000L,
                    segments = emptyList(),
                ),
            segmentDetails =
                listOf(
                    TripSegmentDetails(
                        orderIndex = 0,
                        originName = "Wrocław",
                        destinationName = "Warszawa",
                        transportType = TripTransportType.TRAIN,
                        distanceKm = 301.84,
                        isFallbackRoute = true,
                    ),
                ),
        )

    private fun showScreen(
        shownTrip: TripDetails = trip,
        state: TripDetailsUiState = TripDetailsUiState(trip = shownTrip, totalDistanceKm = 603.68),
        onBackClick: () -> Unit = {},
        isReadOnly: Boolean = false,
    ) {
        composeRule.setContent {
            TripDetailsScreen(
                state = state,
                onBackClick = onBackClick,
                onSettingsClick = {},
                onLogoutClick = {},
                onRetryClick = {},
                isReadOnly = isReadOnly,
            )
        }
    }

    @Test
    fun displaysTripDescriptionDistanceAndSegment() {
        showScreen()

        composeRule.onNodeWithText("Silent Disco").assertIsDisplayed()
        composeRule.onNodeWithText("Wyjazd do Warszawy").assertIsDisplayed()
        composeRule.onNodeWithText("Całkowity dystans").assertIsDisplayed()
        composeRule.onNodeWithText("603,68 km").assertIsDisplayed()
        composeRule
            .onNodeWithText("Wrocław → Warszawa")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Transport: Pociąg")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Dystans: 301,84 km")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Dystans orientacyjny")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun failedRouteLoadIsExplainedUnderTheMap() {
        val carTrip = trip.copy(draft = trip.draft.copy(segments = listOf(TripSegmentDraft(id = 1L))))
        showScreen(state = TripDetailsUiState(trip = carTrip, isRouteLoadFailed = true))

        composeRule.onNodeWithTag("trip_missing_route_note").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun loadedRouteHasNoMissingRouteNote() {
        showScreen()

        composeRule.onNodeWithTag("trip_missing_route_note").assertDoesNotExist()
    }

    @Test
    fun readOnlyHidesMissingDescriptionPlaceholder() {
        showScreen(
            isReadOnly = true,
            shownTrip =
                trip.copy(
                    draft = trip.draft.copy(description = null),
                ),
        )

        composeRule
            .onAllNodesWithText("Brak opisu podróży.")
            .assertCountEquals(0)
    }

    @Test
    fun editableDetailsShowMissingDescriptionPlaceholder() {
        showScreen(
            shownTrip =
                trip.copy(
                    draft = trip.draft.copy(description = null),
                ),
        )

        composeRule
            .onNodeWithText("Brak opisu podróży.")
            .assertIsDisplayed()
    }

    @Test
    fun backButtonCallsCallback() {
        var wentBack = false
        showScreen(onBackClick = { wentBack = true })

        composeRule
            .onNodeWithTag("trip_details_back_button")
            .performClick()

        assertTrue(wentBack)
    }
}
