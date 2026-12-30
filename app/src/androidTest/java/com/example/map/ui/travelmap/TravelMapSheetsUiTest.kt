package com.example.map.ui.travelmap

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.ui.components.travelmap.TravelMapCountrySheet
import com.example.map.ui.components.travelmap.TravelMapTripSheet
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TravelMapSheetsUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tripSheetShowsTheTripAndOpensIt() {
        var opened = 0
        composeRule.setContent {
            TravelMapTripSheet(trip = berlinTrip, onOpenTrip = { opened++ }, onDismiss = {})
        }

        composeRule.onNodeWithText("Majówka w Berlinie").assertIsDisplayed()
        composeRule.onNodeWithText("01.05.24 – 05.05.24 · 573,40 km").assertIsDisplayed()
        composeRule.onNodeWithTag("travel_map_open_trip").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun countrySheetShowsTheCountryInPolishWithItsTrips() {
        composeRule.setContent {
            TravelMapCountrySheet(country = polandAndGermany.first(), onDismiss = {})
        }

        composeRule.onNodeWithText("Polska").assertIsDisplayed()
        composeRule.onNodeWithText("3 podróże").assertIsDisplayed()
        composeRule.onNodeWithText("Pierwsza wizyta: 10.02.23 · Ostatnia: 05.05.24").assertIsDisplayed()
    }
}
