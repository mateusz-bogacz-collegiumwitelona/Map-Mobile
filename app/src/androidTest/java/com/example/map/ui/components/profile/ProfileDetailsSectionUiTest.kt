package com.example.map.ui.components.profile

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ProfileDetailsSectionUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun readOnlyModeShowsIdentityAndHidesEditableFields() {
        composeRule.setContent {
            ProfileDetailsSection(
                isReadOnly = true,
                firstName = "Jan",
                lastName = "Kowalski",
                bio = "Podróżnik",
            )
        }

        composeRule.onNodeWithText("Jan Kowalski").assertIsDisplayed()
        composeRule.onNodeWithText("Podróżnik").assertIsDisplayed()
        composeRule.onAllNodesWithTag("profile_first_name").assertCountEquals(0)
        composeRule.onAllNodesWithTag("profile_last_name").assertCountEquals(0)
    }

    @Test
    fun editableModeShowsFieldsAndForwardsChanges() {
        var changedFirstName: String? = null

        composeRule.setContent {
            ProfileDetailsSection(
                isReadOnly = false,
                firstName = "Jan",
                lastName = "Kowalski",
                onFirstNameChange = { changedFirstName = it },
            )
        }

        composeRule.onNodeWithTag("profile_first_name").assertIsDisplayed()
        composeRule.onNodeWithTag("profile_last_name").assertIsDisplayed()

        composeRule
            .onNodeWithTag("profile_first_name")
            .performTextReplacement("Anna")

        assertEquals("Anna", changedFirstName)
    }
}
