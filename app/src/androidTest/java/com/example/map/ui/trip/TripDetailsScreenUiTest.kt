package com.example.map.ui.trip

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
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
import org.junit.Assert.assertFalse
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
        state: TripDetailsUiState = TripDetailsUiState(trip = shownTrip),
        onBackClick: () -> Unit = {},
        isReadOnly: Boolean = false,
        onEditClick: () -> Unit = {},
        onDeleteConfirm: () -> Unit = {},
        onDeleteDialogDismiss: () -> Unit = {},
    ) {
        composeRule.setContent {
            TripDetailsScreen(
                state = state,
                onBackClick = onBackClick,
                onSettingsClick = {},
                onLogoutClick = {},
                onRetryClick = {},
                isReadOnly = isReadOnly,
                onEditClick = onEditClick,
                onDeleteConfirm = onDeleteConfirm,
                onDeleteDialogDismiss = onDeleteDialogDismiss,
            )
        }
    }

    @Test
    fun displaysTripDescriptionDistanceAndSegment() {
        showScreen()

        composeRule.onNodeWithText("Silent Disco").assertIsDisplayed()
        composeRule.onNodeWithText("Wyjazd do Warszawy").assertIsDisplayed()
        composeRule.onNodeWithText("Całkowity dystans").assertIsDisplayed()
        composeRule.onNodeWithText("301,84 km").assertIsDisplayed()
        composeRule
            .onNodeWithText("Wrocław → Warszawa")
            .performScrollTo()
            .assertIsDisplayed()

        composeRule
            .onNodeWithText("Odcinek 1 · Pociąg · 301,84 km")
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

    @Test
    fun menuEditsTheTrip() {
        var edited = false
        showScreen(onEditClick = { edited = true })

        composeRule.onNodeWithTag("trip_details_menu_button").performClick()
        composeRule.onNodeWithTag("trip_details_edit").performClick()

        assertTrue(edited)
    }

    @Test
    fun readOnlyTripHasNoMenu() {
        showScreen(isReadOnly = true)

        composeRule.onNodeWithTag("trip_details_menu_button").assertDoesNotExist()
    }

    @Test
    fun deleteAsksForConfirmationFirst() {
        var deleted = false
        showScreen(onDeleteConfirm = { deleted = true })

        composeRule.onNodeWithTag("trip_details_menu_button").performClick()
        composeRule.onNodeWithTag("trip_details_delete").performClick()

        composeRule.onNodeWithText("Czy na pewno chcesz usunąć podróż „Silent Disco”?").assertIsDisplayed()
        assertFalse(deleted)

        composeRule.onNodeWithTag("trip_details_delete_confirm").performClick()

        assertTrue(deleted)
    }

    @Test
    fun cancellingDeleteClosesTheDialog() {
        var dismissed = false
        showScreen(onDeleteDialogDismiss = { dismissed = true })

        composeRule.onNodeWithTag("trip_details_menu_button").performClick()
        composeRule.onNodeWithTag("trip_details_delete").performClick()
        composeRule.onNodeWithTag("trip_details_delete_cancel").performClick()

        composeRule.onNodeWithTag("trip_details_delete_confirm").assertDoesNotExist()
        assertTrue(dismissed)
    }

    @Test
    fun deleteDialogShowsProgressAndErrors() {
        var state by mutableStateOf(TripDetailsUiState(trip = trip))
        composeRule.setContent {
            TripDetailsScreen(
                state = state,
                onBackClick = {},
                onSettingsClick = {},
                onLogoutClick = {},
                onRetryClick = {},
            )
        }
        composeRule.onNodeWithTag("trip_details_menu_button").performClick()
        composeRule.onNodeWithTag("trip_details_delete").performClick()

        state = state.copy(isDeleting = true)

        composeRule.onNodeWithTag("trip_details_delete_confirm").assertIsNotEnabled()
        composeRule.onNodeWithTag("trip_details_delete_cancel").assertIsNotEnabled()

        state = state.copy(isDeleting = false, deleteErrorMessage = "Nie udało się usunąć podróży. Spróbuj ponownie.")

        composeRule.onNodeWithTag("trip_details_delete_error").assertIsDisplayed()
        composeRule.onNodeWithTag("trip_details_delete_confirm").assertIsEnabled()
    }

    @Test
    fun everyStageIsListedWithItsTransportAndDistance() {
        val twoStages =
            trip.copy(
                segmentDetails =
                    trip.segmentDetails +
                        TripSegmentDetails(
                            orderIndex = 1,
                            originName = "Warszawa",
                            destinationName = "Gdańsk",
                            transportType = TripTransportType.CAR,
                            distanceKm = 340.5,
                            isFallbackRoute = true,
                        ),
            )
        showScreen(shownTrip = twoStages)

        composeRule.onNodeWithTag("trip_details_stage_1").performScrollTo()
        composeRule.onNodeWithText("Odcinek 2 · Samochód · 340,50 km").assertIsDisplayed()
        composeRule.onNodeWithText("Trasa przybliżona, nie udało się wyznaczyć drogi").assertIsDisplayed()
    }
}
