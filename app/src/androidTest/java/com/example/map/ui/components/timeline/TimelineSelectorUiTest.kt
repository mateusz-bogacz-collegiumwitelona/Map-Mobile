package com.example.map.ui.components.timeline

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimelineSelectorUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var selectedYear by mutableStateOf<Int?>(null)
    private val picked = mutableListOf<Int?>()

    @Test
    fun allYearsIsSelectedWhenNoYearIsChosen() {
        showSelector()

        composeRule.onNodeWithTag("test_scope_all").assertIsSelected()
        composeRule.onNodeWithTag("test_scope_2024").assertIsNotSelected()
    }

    @Test
    fun tappingAYearOrAllYearsReportsIt() {
        showSelector()

        composeRule.onNodeWithTag("test_scope_2023").performClick()
        selectedYear = 2023
        composeRule.onNodeWithTag("test_scope_all").performClick()

        assertEquals(listOf(2023, null), picked)
    }

    @Test
    fun marksTheChosenYear() {
        selectedYear = 2024
        showSelector()

        composeRule.onNodeWithTag("test_scope_2024").assertIsSelected()
        composeRule.onNodeWithTag("test_scope_all").assertIsNotSelected()
    }

    private fun showSelector() {
        composeRule.setContent {
            TimelineSelector(
                selectedYear = selectedYear,
                availableYears = listOf(2024, 2023),
                onYearSelected = { picked += it },
                testTagPrefix = "test",
            )
        }
    }
}
