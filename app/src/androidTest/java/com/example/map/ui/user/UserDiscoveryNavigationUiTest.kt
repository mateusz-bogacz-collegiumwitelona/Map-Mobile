package com.example.map.ui.user

import androidx.compose.ui.test.assertCountEquals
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
import com.example.map.domain.session.AccountSession
import com.example.map.domain.session.AuthSession
import com.example.map.domain.session.UserSession
import com.example.map.testing.FakeAccountRepository
import com.example.map.testing.FakeAuthRepository
import com.example.map.testing.FakeProfileStorage
import com.example.map.testing.FakeTokenStorage
import com.example.map.testing.FakeUserRepository
import com.example.map.ui.navigation.AppNavigation
import com.example.map.ui.viewmodels.auth.AuthViewModel
import com.example.map.ui.viewmodels.home.HomeViewModel
import com.example.map.ui.viewmodels.user.PublicProfileViewModel
import com.example.map.ui.viewmodels.user.UserDiscoveryViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UserDiscoveryNavigationUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun tappingUserCardOpensPublicProfileForSelectedUser() {
        val repository = createUserRepository()
        setUpNavigation(repository)

        navigateToPublicProfile()

        composeRule.onNodeWithTag("public_profile_user-1").assertIsDisplayed()
        composeRule.onNodeWithTag("public_profile_screen").assertIsDisplayed()
        composeRule.onNodeWithText("Profil publiczny").assertIsDisplayed()
    }

    @Test
    fun submittingUserReportFromPublicProfileClosesDialogAndShowsConfirmation() {
        val repository = createUserRepository()
        setUpNavigation(repository)

        navigateToPublicProfile()

        composeRule.onNodeWithTag("public_profile_report_button").performClick()
        composeRule.onNodeWithTag("report_anonymity_note").assertIsDisplayed()

        composeRule
            .onNodeWithTag("report_reason_input")
            .performTextInput("Użytkownik zamieszcza obraźliwe treści")

        composeRule.onNodeWithTag("report_submit_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithTag("public_profile_report_success_banner")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onAllNodesWithTag("report_anonymity_note").assertCountEquals(0)
        composeRule.onNodeWithText("Zgłoszenie zostało wysłane.").assertIsDisplayed()
        assertEquals(1, repository.reportCalls.size)
        assertEquals("user-1", repository.reportCalls.single().userId)
        assertEquals(
            "Użytkownik zamieszcza obraźliwe treści",
            repository.reportCalls.single().reason,
        )
    }

    private fun createUserRepository(): FakeUserRepository =
        FakeUserRepository().apply {
            resultProvider = { _, _ ->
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
        }

    private fun setUpNavigation(repository: FakeUserRepository) {
        val accountSession =
            AccountSession(
                accountRepository = FakeAccountRepository(),
                profileRepository = repository,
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
        val userSession = UserSession(repository)
        val discoveryViewModel = UserDiscoveryViewModel(userSession)
        val publicProfileViewModel = PublicProfileViewModel(userSession)

        composeRule.setContent {
            AppNavigation(
                viewModel = authViewModel,
                homeViewModelFactory = { homeViewModel },
                userDiscoveryViewModelFactory = { discoveryViewModel },
                publicProfileViewModelFactory = { publicProfileViewModel },
            )
        }
    }

    private fun navigateToPublicProfile() {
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
    }
}
