package com.example.map.ui.user

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.auth.AuthTokens
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import com.example.map.domain.repository.UserDiscoveryRepository
import com.example.map.domain.session.AccountSession
import com.example.map.domain.session.AuthSession
import com.example.map.domain.session.UserDiscoverySession
import com.example.map.testing.FakeAccountRepository
import com.example.map.testing.FakeAuthRepository
import com.example.map.testing.FakeProfileStorage
import com.example.map.testing.FakeTokenStorage
import com.example.map.testing.FakeUserProfileRepository
import com.example.map.ui.navigation.AppNavigation
import com.example.map.ui.viewmodels.auth.AuthViewModel
import com.example.map.ui.viewmodels.home.HomeViewModel
import com.example.map.ui.viewmodels.user.UserDiscoveryViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDiscoveryNavigationUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingUserCardOpensPublicProfileForSelectedUser() {
        val accountSession =
            AccountSession(
                accountRepository = FakeAccountRepository(),
                profileRepository = FakeUserProfileRepository(),
                profileStorage = FakeProfileStorage(),
            )

        val authViewModel =
            AuthViewModel(
                authSession =
                    AuthSession(
                        tokenStorage =
                            FakeTokenStorage(
                                initialTokens =
                                    AuthTokens(
                                        accessToken = "access-test",
                                        refreshToken = "refresh-test",
                                    ),
                            ),
                        authRepository = FakeAuthRepository(),
                    ),
                accountSession = accountSession,
            )

        val homeViewModel = HomeViewModel(accountSession)
        val discoveryViewModel =
            UserDiscoveryViewModel(
                UserDiscoverySession(FakeDiscoveryRepository()),
            )

        composeRule.setContent {
            AppNavigation(
                viewModel = authViewModel,
                homeViewModelFactory = { homeViewModel },
                userDiscoveryViewModelFactory = { discoveryViewModel },
            )
        }

        composeRule.onNodeWithTag("home_discover_users_button").performClick()
        composeRule.onNodeWithText("Inni użytkownicy").assertIsDisplayed()

        composeRule.onNodeWithTag("user_search_input").performTextInput("jan")
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("user_card_user-1")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithTag("user_card_user-1").performClick()

        composeRule.onNodeWithTag("public_profile_user-1").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Profil publiczny").assertIsDisplayed()
    }
}

private class FakeDiscoveryRepository : UserDiscoveryRepository {
    override suspend fun searchUsers(
        searchTerm: String,
        pageNumber: Int?,
        pageSize: Int?,
    ): UserSearchResult =
        UserSearchResult.Success(
            PagedData(
                items =
                    listOf(
                        UserSummary(
                            id = "user-1",
                            firstName = "Jan",
                            lastName = "Kowalski",
                        ),
                    ),
                pageNumber = 1,
                pageSize = 20,
                totalCount = 1,
                totalPages = 1,
                hasPreviousPage = false,
                hasNextPage = false,
            ),
        )
}
