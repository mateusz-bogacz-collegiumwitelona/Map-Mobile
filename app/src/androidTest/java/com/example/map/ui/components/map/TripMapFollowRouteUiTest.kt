package com.example.map.ui.components.map

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.map.domain.model.geo.GeoPoint
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

private const val EMPTY_STYLE_JSON = """{"version":8,"sources":{},"layers":[]}"""
private const val FIT_ROUTE_BUTTON = "trip_map_fit_route_button"
private const val WAIT_MILLIS = 10_000L
private const val RETRY_DELAY_MILLIS = 300L

@RunWith(AndroidJUnit4::class)
class TripMapFollowRouteUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val warsaw = GeoPoint(52.2297, 21.0122)
    private val berlin = GeoPoint(52.52, 13.405)
    private val paris = GeoPoint(48.8566, 2.3522)

    private var polylines by mutableStateOf(listOf(route(warsaw, berlin)))

    @Test
    fun showWholeRouteButtonAppearsAfterMovingTheMap() {
        showMap()
        composeRule.onAllNodesWithTag(FIT_ROUTE_BUTTON).assertCountEquals(0)

        moveMap()

        composeRule.onNodeWithTag(FIT_ROUTE_BUTTON).assertIsDisplayed()
    }

    @Test
    fun routeChangesDoNotMoveTheMapAfterTheUserMovedIt() {
        showReadyMap()
        moveMap()

        polylines = listOf(route(warsaw, paris))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(FIT_ROUTE_BUTTON).assertIsDisplayed()
    }

    @Test
    fun showWholeRouteButtonIsHiddenWhenThereIsNoRoute() {
        showReadyMap()
        moveMap()

        polylines = emptyList()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag(FIT_ROUTE_BUTTON).assertCountEquals(0)
    }

    @Test
    fun firstRouteOnAnEmptyMapIsShownEvenAfterTheUserMovedTheMap() {
        showReadyMap()
        moveMap()
        polylines = emptyList()
        composeRule.waitForIdle()

        polylines = listOf(route(warsaw, paris))
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag(FIT_ROUTE_BUTTON).assertCountEquals(0)
    }

    private fun showMap() {
        val styleFile =
            File(InstrumentationRegistry.getInstrumentation().targetContext.cacheDir, "trip_map_test_style.json")
                .apply { writeText(EMPTY_STYLE_JSON) }

        composeRule.setContent {
            TripMap(
                modifier = Modifier.size(320.dp),
                polylines = polylines,
                styleUri = "file://${styleFile.absolutePath}",
            )
        }
    }

    private fun showReadyMap() {
        showMap()
        moveMap()
        repeatUntil(
            failureMessage = "The map style did not load in time.",
            action = { composeRule.onNodeWithTag(FIT_ROUTE_BUTTON).performClick() },
            isDone = { !isFitRouteButtonShown() },
        )
    }

    private fun moveMap() {
        repeatUntil(
            failureMessage = "The map did not react to the swipe in time.",
            action = { composeRule.onNodeWithTag("trip_map_container").performTouchInput { swipeLeft() } },
            isDone = ::isFitRouteButtonShown,
        )
    }

    private fun isFitRouteButtonShown(): Boolean = composeRule.onAllNodesWithTag(FIT_ROUTE_BUTTON).fetchSemanticsNodes().isNotEmpty()

    private fun repeatUntil(
        failureMessage: String,
        action: () -> Unit,
        isDone: () -> Boolean,
    ) {
        val deadline = System.currentTimeMillis() + WAIT_MILLIS
        while (!isDone()) {
            check(System.currentTimeMillis() < deadline) { failureMessage }
            action()
            Thread.sleep(RETRY_DELAY_MILLIS)
        }
    }

    private fun route(
        from: GeoPoint,
        to: GeoPoint,
    ) = TripMapPolyline(id = "route", points = listOf(from, to), color = Color.Blue)
}
