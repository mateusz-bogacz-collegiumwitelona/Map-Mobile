package com.example.map.ui.trip

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.trip.TripSummary
import com.example.map.ui.screens.trip.TripsScreen
import com.example.map.ui.viewmodels.trip.TripsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripsScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val trip =
        TripSummary(
            id = "trip-1",
            title = "Weekend",
            description = null,
            startDate = "2026-07-01T10:00:00Z",
            endDate = "2026-07-02T10:00:00Z",
            totalDistance = 226.0,
            transportTypes = emptyList(),
        )

    private fun showScreen(onDeleteTrip: (String) -> Unit = {}) {
        composeRule.setContent {
            TripsScreen(
                uiState = TripsUiState(items = listOf(trip)),
                onSearchChanged = {},
                onSortChange = { _, _ -> },
                onRefresh = {},
                onLoadMore = {},
                onRetry = {},
                onViewOnMapClick = {},
                onBackClick = {},
                onDeleteTripClick = onDeleteTrip,
            )
        }
    }

    @Test
    fun cancelingDeleteKeepsTripAndDoesNotCallDelete() {
        var deletedTripId: String? = null
        showScreen(onDeleteTrip = { deletedTripId = it })

        composeRule.onNodeWithTag("trip_delete_trip-1").performClick()
        composeRule.onNodeWithText("Usunąć podróż?").assertIsDisplayed()
        composeRule.onNodeWithText("Anuluj").performClick()

        composeRule.onNodeWithTag("trip_card_trip-1").assertIsDisplayed()
        assertNull(deletedTripId)
    }

    @Test
    fun confirmingDeleteCallsCallbackWithTripId() {
        var deletedTripId: String? = null
        showScreen(onDeleteTrip = { deletedTripId = it })

        composeRule.onNodeWithTag("trip_delete_trip-1").performClick()
        composeRule.onNodeWithText("Usuń").performClick()

        assertEquals("trip-1", deletedTripId)
    }
}
