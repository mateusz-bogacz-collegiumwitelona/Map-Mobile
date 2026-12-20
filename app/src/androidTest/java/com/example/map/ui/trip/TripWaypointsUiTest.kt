package com.example.map.ui.trip

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.model.trip.TripWaypoint
import com.example.map.ui.screens.trip.TripManagerScreen
import com.example.map.ui.viewmodels.trip.TripManagerUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TripWaypointsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val added = mutableListOf<Long>()
    private val removed = mutableListOf<Pair<Long, Long>>()

    private fun showSegment(
        transportType: TripTransportType,
        waypoints: List<TripWaypoint> = emptyList(),
    ) {
        composeRule.setContent {
            TripManagerScreen(
                state =
                    TripManagerUiState(
                        segments =
                            listOf(
                                TripSegmentDraft(
                                    id = 1L,
                                    transportType = transportType,
                                    waypoints = waypoints,
                                ),
                            ),
                    ),
                onBackClick = {},
                onAddWaypoint = { added += it },
                onRemoveWaypoint = { segmentId, waypointId -> removed += segmentId to waypointId },
            )
        }
    }

    private fun waypoint(
        id: Long,
        name: String? = null,
    ) = TripWaypoint(id = id, point = GeoPoint(50.0, 20.0), name = name)

    @Test
    fun carSegmentListsWaypointsAndReportsActions() {
        showSegment(TripTransportType.CAR, listOf(waypoint(1L, "Kraków"), waypoint(2L)))

        composeRule.onNodeWithText("Kraków").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Przystanek 2").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("trip_remove_waypoint_1_2").performScrollTo().performClick()
        composeRule.onNodeWithTag("trip_add_waypoint_1").performScrollTo().performClick()

        assertEquals(listOf(1L to 2L), removed)
        assertEquals(listOf(1L), added)
    }

    @Test
    fun otherTransportTypesHideWaypointControls() {
        showSegment(TripTransportType.TRAIN)

        composeRule.onNodeWithTag("trip_add_waypoint_1").assertDoesNotExist()
    }

    @Test
    fun limitReplacesTheAddButtonWithAMessage() {
        showSegment(
            TripTransportType.CAR,
            (1L..TripSegmentDraft.MAX_WAYPOINTS).map { waypoint(it) },
        )

        composeRule.onNodeWithText("Osiągnięto limit 10 przystanków.").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("trip_add_waypoint_1").assertDoesNotExist()
    }
}
