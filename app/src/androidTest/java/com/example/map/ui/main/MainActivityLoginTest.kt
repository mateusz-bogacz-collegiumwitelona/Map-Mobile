package com.example.map.ui.main

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.auth.AuthException
import com.example.map.domain.model.auth.AuthFailure
import com.example.map.domain.model.auth.AuthTokens
import com.example.map.domain.model.auth.AuthenticatedAccount
import com.example.map.domain.model.user.UserProfile
import com.example.map.domain.session.AccountSession
import com.example.map.domain.session.AuthSession
import com.example.map.testing.FakeAccountRepository
import com.example.map.testing.FakeAuthRepository
import com.example.map.testing.FakeCountryShapesRepository
import com.example.map.testing.FakeProfileStorage
import com.example.map.testing.FakeTokenStorage
import com.example.map.testing.FakeTravelAnalyticsRepository
import com.example.map.testing.FakeTravelMapRepository
import com.example.map.testing.FakeUserRepository
import com.example.map.ui.navigation.AppNavigation
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsViewModel
import com.example.map.ui.viewmodels.auth.AuthViewModel
import com.example.map.ui.viewmodels.home.HomeViewModel
import com.example.map.ui.viewmodels.travelmap.TravelMapViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityLoginTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun successfulUserLoginStoresTokensHydratesProfileAndOpensHome() {
        val tokenStorage = FakeTokenStorage()
        val profileStorage = FakeProfileStorage()
        val accountRepository = FakeAccountRepository()
        val profileRepository =
            FakeUserRepository().apply {
                remoteProfile =
                    UserProfile(
                        firstName = "Jan",
                        lastName = "Kowalski",
                    )
            }

        val authRepository =
            FakeAuthRepository().apply {
                loginResult =
                    AuthenticatedAccount(
                        tokens =
                            AuthTokens(
                                accessToken = "access-user",
                                refreshToken = "refresh-user",
                            ),
                        roles = listOf("User"),
                    )
            }

        val accountSession =
            AccountSession(
                accountRepository = accountRepository,
                profileRepository = profileRepository,
                profileStorage = profileStorage,
            )
        val homeViewModel = HomeViewModel(accountSession)
        val travelMapViewModel = TravelMapViewModel(FakeTravelMapRepository(), FakeCountryShapesRepository())
        val analyticsViewModel = TravelAnalyticsViewModel(FakeTravelAnalyticsRepository())
        val viewModel =
            AuthViewModel(
                authSession = AuthSession(tokenStorage, authRepository),
                accountSession = accountSession,
            )

        composeRule.setContent {
            AppNavigation(
                viewModel = viewModel,
                homeViewModelFactory = { homeViewModel },
                homeAnalyticsViewModelFactory = { analyticsViewModel },
                homeTravelMapViewModelFactory = { travelMapViewModel },
            )
        }

        composeRule
            .onNodeWithText("E-mail")
            .performTextInput("user@example.com")
        composeRule
            .onNodeWithText("Hasło")
            .performTextInput("Password123!")
        composeRule
            .onNodeWithText("Zaloguj się")
            .performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule
                .onAllNodesWithText("Jan Kowalski")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeRule.onNodeWithText("Jan Kowalski").assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals("access-user", tokenStorage.getAccessToken())
            assertEquals("refresh-user", tokenStorage.getRefreshToken())
            assertEquals("user@example.com", profileStorage.getEmail())
            assertEquals("Jan", profileStorage.getProfile()?.firstName)
            assertEquals(1, profileRepository.getProfileCalls)
        }
    }

    @Test
    fun invalidEmailShowsValidationErrorWithoutCallingBackend() {
        val repository = FakeAuthRepository()
        val viewModel =
            AuthViewModel(
                authSession = AuthSession(FakeTokenStorage(), repository),
                accountSession = testAccountSession(FakeProfileStorage()),
            )

        composeRule.setContent {
            AppNavigation(viewModel = viewModel)
        }

        composeRule
            .onNodeWithText("E-mail")
            .performTextInput("to-nie-jest-email")
        composeRule
            .onNodeWithText("Hasło")
            .performTextInput("Password123!")
        composeRule
            .onNodeWithText("Zaloguj się")
            .performClick()

        composeRule
            .onNodeWithText("Wpisz poprawny adres e-mail.")
            .assertIsDisplayed()

        composeRule.runOnIdle {
            assertEquals(0, repository.loginCalls)
        }
    }

    @Test
    fun networkFailureFromRepositoryIsShownOnLoginScreen() {
        val repository =
            FakeAuthRepository().apply {
                loginError = AuthException(AuthFailure.NETWORK_ERROR)
            }
        val viewModel =
            AuthViewModel(
                authSession = AuthSession(FakeTokenStorage(), repository),
                accountSession = testAccountSession(FakeProfileStorage()),
            )

        composeRule.setContent {
            AppNavigation(viewModel = viewModel)
        }

        composeRule
            .onNodeWithText("E-mail")
            .performTextInput("user@example.com")
        composeRule
            .onNodeWithText("Hasło")
            .performTextInput("Password123!")
        composeRule
            .onNodeWithText("Zaloguj się")
            .performClick()

        composeRule
            .onNodeWithText(
                "Brak połączenia z serwerem. Sprawdź internet i spróbuj ponownie.",
            ).assertIsDisplayed()

        composeRule.runOnIdle {
            assertTrue(repository.loginCalls > 0)
        }
    }

    private fun testAccountSession(profileStorage: FakeProfileStorage): AccountSession =
        AccountSession(
            accountRepository = FakeAccountRepository(),
            profileRepository = FakeUserRepository(),
            profileStorage = profileStorage,
        )
}
