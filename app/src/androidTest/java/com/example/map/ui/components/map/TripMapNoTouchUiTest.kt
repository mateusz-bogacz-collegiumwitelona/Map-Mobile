package com.example.map.ui.components.map

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

private const val NO_TOUCH_STYLE_JSON = """{"version":8,"sources":{},"layers":[]}"""
private const val MAP_TAG = "trip_map_container"

@RunWith(AndroidJUnit4::class)
class TripMapNoTouchUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val route =
        TripMapPolyline(
            id = "route",
            points = listOf(GeoPoint(52.2297, 21.0122), GeoPoint(52.52, 13.405)),
            color = Color.Blue,
        )

    @Test
    fun aMapWithoutTouchHasNoButtons() {
        composeRule.setContent {
            TripMap(modifier = Modifier.size(320.dp), polylines = listOf(route), isInteractive = false, styleUri = styleUri())
        }

        composeRule.onAllNodesWithContentDescription("Powiększ mapę").assertCountEquals(0)
    }

    @Test
    fun aNormalMapStillHasItsButtons() {
        composeRule.setContent {
            TripMap(modifier = Modifier.size(320.dp), polylines = listOf(route), styleUri = styleUri())
        }

        composeRule.onNodeWithContentDescription("Powiększ mapę").assertExists()
    }

    @Test
    fun swipingAMapWithoutTouchScrollsThePage() {
        lateinit var scrollState: ScrollState
        composeRule.setContent {
            scrollState = rememberScrollState()
            Column(modifier = Modifier.height(400.dp).verticalScroll(scrollState)) {
                TripMap(
                    modifier = Modifier.fillMaxWidth().height(300.dp),
                    polylines = listOf(route),
                    isInteractive = false,
                    styleUri = styleUri(),
                )
                Spacer(modifier = Modifier.height(1000.dp))
            }
        }

        composeRule.onNodeWithTag(MAP_TAG).performTouchInput { swipeUp() }
        composeRule.waitForIdle()

        assertTrue("page did not scroll", scrollState.value > 0)
    }

    @Test
    fun tappingAMapWithoutTouchReachesWhatHoldsIt() {
        var clicks = 0
        composeRule.setContent {
            Box(modifier = Modifier.clickable { clicks++ }) {
                TripMap(modifier = Modifier.size(320.dp), polylines = listOf(route), isInteractive = false, styleUri = styleUri())
            }
        }

        composeRule.onNodeWithTag(MAP_TAG, useUnmergedTree = true).performClick()
        composeRule.waitForIdle()

        assertEquals(1, clicks)
    }

    private fun styleUri(): String {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val file = File(context.cacheDir, "trip_map_no_touch_style.json")
        file.writeText(NO_TOUCH_STYLE_JSON)
        return "file://${file.absolutePath}"
    }
}
