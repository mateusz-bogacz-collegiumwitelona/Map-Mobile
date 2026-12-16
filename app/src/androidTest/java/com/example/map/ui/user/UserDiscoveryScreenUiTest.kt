package com.example.map.ui.user

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSummary
import com.example.map.ui.screens.user.UserDiscoveryScreen
import com.example.map.ui.viewmodels.user.UserDiscoveryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDiscoveryScreenUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun initialPromptIsShownWhenNoSearchWasPerformed() {
        setContent(UserDiscoveryUiState())

        composeRule.onNodeWithTag("user_discovery_initial").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Wpisz imię lub nazwisko, aby znaleźć innych użytkowników.",
            ).assertIsDisplayed()
    }

    @Test
    fun loadingSpinnerIsShownDuringInitialSearch() {
        setContent(
            UserDiscoveryUiState(
                searchTerm = "ala",
                isLoading = true,
                hasSearched = true,
            ),
        )

        composeRule.onNodeWithTag("user_discovery_loading").assertIsDisplayed()
    }

    @Test
    fun resultsRenderAndCardClickPassesSelectedUser() {
        var selectedUser: UserSummary? = null
        val user = user("user-1", "Jan", "Kowalski")

        setContent(
            state =
                UserDiscoveryUiState(
                    searchTerm = "jan",
                    users = listOf(user),
                    hasSearched = true,
                ),
            onUserClick = { selectedUser = it },
        )

        composeRule.onNodeWithText("Jan Kowalski").assertIsDisplayed()
        composeRule.onNodeWithText("JK").assertIsDisplayed()
        composeRule.onNodeWithTag("user_card_user-1").performClick()

        assertEquals("user-1", selectedUser?.id)
        assertEquals("Jan Kowalski", selectedUser?.displayName)
    }

    @Test
    fun emptyStateIsShownWhenNoUsersMatch() {
        setContent(
            UserDiscoveryUiState(
                searchTerm = "nieistniejacy",
                hasSearched = true,
            ),
        )

        composeRule.onNodeWithTag("user_discovery_empty").assertIsDisplayed()
        composeRule
            .onNodeWithText(
                "Brak użytkowników pasujących do wyszukiwania.",
            ).assertIsDisplayed()
    }

    @Test
    fun fullErrorStateShowsMessageAndTriggersRetry() {
        var retryClicks = 0

        setContent(
            state =
                UserDiscoveryUiState(
                    searchTerm = "ala",
                    hasSearched = true,
                    error = UserSearchError.NETWORK,
                ),
            onRetry = { retryClicks++ },
        )

        composeRule.onNodeWithTag("user_discovery_error").assertIsDisplayed()
        composeRule.onNodeWithText("Brak połączenia z internetem.").assertIsDisplayed()
        composeRule.onNodeWithTag("user_discovery_retry").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun nextPageErrorShowsBannerAboveExistingResultsAndTriggersRetry() {
        var retryClicks = 0

        setContent(
            state =
                UserDiscoveryUiState(
                    searchTerm = "ala",
                    users = listOf(user("user-1")),
                    hasSearched = true,
                    hasNextPage = true,
                    currentPage = 1,
                    error = UserSearchError.UNKNOWN,
                    errorMessage = "Nie udało się pobrać kolejnej strony.",
                ),
            onRetry = { retryClicks++ },
        )

        composeRule.onNodeWithTag("user_discovery_error_banner").assertIsDisplayed()
        composeRule
            .onNodeWithText("Nie udało się pobrać kolejnej strony.")
            .assertIsDisplayed()
        composeRule.onNodeWithTag("user_discovery_retry").performClick()

        assertEquals(1, retryClicks)
    }

    @Test
    fun typingEmitsSearchTermChanges() {
        var searchTerm: String? = null

        setContent(
            state = UserDiscoveryUiState(),
            onSearchTermChange = { searchTerm = it },
        )

        composeRule.onNodeWithTag("user_search_input").performTextInput("Ala")

        assertEquals("Ala", searchTerm)
    }

    @Test
    fun clearButtonInvokesCallback() {
        var clearClicks = 0

        setContent(
            state = UserDiscoveryUiState(searchTerm = "Ala"),
            onClearSearch = { clearClicks++ },
        )

        composeRule.onNodeWithTag("user_search_clear").performClick()

        assertEquals(1, clearClicks)
    }

    @Test
    fun loadingMoreFooterIsShownWhileFetchingNextPage() {
        setContent(
            UserDiscoveryUiState(
                searchTerm = "ala",
                users = listOf(user("user-1")),
                hasSearched = true,
                hasNextPage = true,
                isLoadingMore = true,
                currentPage = 1,
            ),
        )

        composeRule.onNodeWithTag("user_discovery_loading_more").assertIsDisplayed()
    }

    @Test
    fun endOfListHasNoLoadingFooter() {
        setContent(
            UserDiscoveryUiState(
                searchTerm = "ala",
                users = listOf(user("user-1")),
                hasSearched = true,
                hasNextPage = false,
                isLoadingMore = false,
                currentPage = 1,
            ),
        )

        composeRule
            .onAllNodesWithTag("user_discovery_loading_more")
            .assertCountEquals(0)
    }

    @Test
    fun scrollingToEndOfResultsInvokesLoadMore() {
        var loadMoreCalls = 0

        setContent(
            state =
                UserDiscoveryUiState(
                    searchTerm = "ala",
                    users = (1..30).map { user("user-$it") },
                    hasSearched = true,
                    hasNextPage = true,
                    isLoadingMore = false,
                    currentPage = 1,
                ),
            onLoadMore = { loadMoreCalls++ },
        )

        composeRule.onNodeWithTag("user_discovery_list").performScrollToIndex(29)

        composeRule.waitUntil(timeoutMillis = 5_000) { loadMoreCalls > 0 }
    }

    @Test
    fun scrollingToEndOfResultsDoesNotLoadMoreWhenNoNextPage() {
        var loadMoreCalls = 0

        setContent(
            state =
                UserDiscoveryUiState(
                    searchTerm = "ala",
                    users = (1..30).map { user("user-$it") },
                    hasSearched = true,
                    hasNextPage = false,
                    isLoadingMore = false,
                    currentPage = 1,
                ),
            onLoadMore = { loadMoreCalls++ },
        )

        composeRule.onNodeWithTag("user_discovery_list").performScrollToIndex(29)
        composeRule.waitForIdle()

        assertEquals(0, loadMoreCalls)
    }

    @Test
    fun backButtonInvokesCallback() {
        var backClicks = 0

        setContent(
            state = UserDiscoveryUiState(),
            onBackClick = { backClicks++ },
        )

        composeRule.onNodeWithTag("user_discovery_back_button").performClick()

        assertEquals(1, backClicks)
    }

    private fun setContent(
        state: UserDiscoveryUiState,
        onSearchTermChange: (String) -> Unit = {},
        onClearSearch: () -> Unit = {},
        onLoadMore: () -> Unit = {},
        onRetry: () -> Unit = {},
        onUserClick: (UserSummary) -> Unit = {},
        onBackClick: () -> Unit = {},
    ) {
        composeRule.setContent {
            UserDiscoveryScreen(
                uiState = state,
                onSearchTermChange = onSearchTermChange,
                onClearSearch = onClearSearch,
                onLoadMore = onLoadMore,
                onRetry = onRetry,
                onUserClick = onUserClick,
                onBackClick = onBackClick,
            )
        }
    }

    private fun user(
        id: String,
        firstName: String = "Jan",
        lastName: String = "Kowalski",
    ) = UserSummary(
        id = id,
        firstName = firstName,
        lastName = lastName,
    )
}
