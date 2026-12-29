package com.example.map.ui.trip

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.ui.components.trip.TripRouteSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

@RunWith(AndroidJUnit4::class)
class TripRouteSheetUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val trip =
        TripDetails(
            id = "trip-1",
            draft =
                TripDraft(
                    title = "Objazd Europy",
                    description = null,
                    startDateMillis = Instant.parse("2026-06-21T10:00:00Z").toEpochMilli(),
                    endDateMillis = Instant.parse("2026-06-30T10:00:00Z").toEpochMilli(),
                    segments = emptyList(),
                ),
            segmentDetails =
                listOf(
                    stage("Wrocław", "Warszawa", TripTransportType.CAR, 350.0),
                    stage("Warszawa", "Berlin", TripTransportType.TRAIN, 573.0),
                    stage("Berlin", "Paryż", TripTransportType.PLANE, 878.0),
                ),
        )

    private fun showSheet(
        selectedStageIndex: Int = 1,
        onStageClick: (Int) -> Unit = {},
    ) {
        composeRule.setContent {
            TripRouteSheet(
                trip = trip,
                selectedStageIndex = selectedStageIndex,
                onStageClick = onStageClick,
                onDismiss = {},
            )
        }
    }

    @Test
    fun showsTheWholeTrip() {
        showSheet()

        composeRule.onNodeWithText("Objazd Europy").assertIsDisplayed()
        composeRule.onNodeWithText("21.06.26 – 30.06.26 · 1801,00 km").assertIsDisplayed()
        composeRule.onNodeWithText("Odcinek 1 · Samochód · 350,00 km").assertIsDisplayed()
        composeRule.onNodeWithText("Odcinek 2 · Pociąg · 573,00 km").assertIsDisplayed()
        composeRule.onNodeWithText("Odcinek 3 · Samolot · 878,00 km").assertIsDisplayed()
    }

    @Test
    fun marksOnlyTheSelectedStage() {
        showSheet(selectedStageIndex = 1)

        composeRule.onNodeWithTag("trip_route_sheet_stage_1").assertIsSelected()
        composeRule.onNodeWithTag("trip_route_sheet_stage_0").assertIsNotSelected()
        composeRule.onNodeWithTag("trip_route_sheet_stage_2").assertIsNotSelected()
    }

    @Test
    fun choosingAnotherStageReportsIt() {
        var clickedStage: Int? = null
        showSheet(onStageClick = { clickedStage = it })

        composeRule.onNodeWithTag("trip_route_sheet_stage_2").performClick()

        assertEquals(2, clickedStage)
    }

    @Test
    fun approximateCarRoadHasAShortNoteAndNoDistanceNote() {
        composeRule.setContent {
            TripRouteSheet(
                trip =
                    trip.copy(
                        segmentDetails =
                            listOf(
                                stage("Wrocław", "Warszawa", TripTransportType.CAR, 350.0).copy(isFallbackRoute = true),
                                stage("Warszawa", "Berlin", TripTransportType.TRAIN, 573.0).copy(isFallbackRoute = true),
                            ),
                    ),
                selectedStageIndex = 0,
                onStageClick = {},
                onDismiss = {},
            )
        }

        composeRule.onNodeWithText("Trasa przybliżona").assertIsDisplayed()
        composeRule.onNodeWithText("Dystans orientacyjny").assertDoesNotExist()
    }

    private fun stage(
        origin: String,
        destination: String,
        transportType: TripTransportType,
        distanceKm: Double,
    ) = TripSegmentDetails(
        orderIndex = 0,
        originName = origin,
        destinationName = destination,
        transportType = transportType,
        distanceKm = distanceKm,
        isFallbackRoute = false,
    )
}
