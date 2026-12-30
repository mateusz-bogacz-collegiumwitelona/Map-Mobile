package com.example.map.ui.account.home

import FakePlaceSearchRepository
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.map.domain.model.auth.AuthTokens
import com.example.map.domain.session.AccountSession
import com.example.map.domain.session.AuthSession
import com.example.map.domain.session.TripSession
import com.example.map.testing.FakeAccountRepository
import com.example.map.testing.FakeAuthRepository
import com.example.map.testing.FakeCountryShapesRepository
import com.example.map.testing.FakeProfileStorage
import com.example.map.testing.FakeTokenStorage
import com.example.map.testing.FakeTravelAnalyticsRepository
import com.example.map.testing.FakeTravelMapRepository
import com.example.map.testing.FakeTripRepository
import com.example.map.testing.FakeUserRepository
import com.example.map.ui.navigation.AppNavigation
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsViewModel
import com.example.map.ui.viewmodels.auth.AuthViewModel
import com.example.map.ui.viewmodels.home.HomeViewModel
import com.example.map.ui.viewmodels.travelmap.TravelMapViewModel
import com.example.map.ui.viewmodels.trip.TripManagerViewModel
import com.example.map.ui.viewmodels.trip.TripsViewModel
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeNavigationUiTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun homeButtonsOpenTripListAndTripManagerScreens() {
        val accountRepository = FakeAccountRepository()
        val profileStorage = FakeProfileStorage()

        val accountSession =
            AccountSession(
                accountRepository = accountRepository,
                profileRepository = FakeUserRepository(),
                profileStorage = profileStorage,
            )

        val homeViewModel = HomeViewModel(accountSession)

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

        val tripsViewModel =
            TripsViewModel(
                TripSession(FakeTripRepository(), FakePlaceSearchRepository()),
            )
        val tripManagerViewModel =
            TripManagerViewModel(
                TripSession(FakeTripRepository(), FakePlaceSearchRepository()),
            )
        val travelMapViewModel = TravelMapViewModel(FakeTravelMapRepository(), FakeCountryShapesRepository())
        val analyticsViewModel = TravelAnalyticsViewModel(FakeTravelAnalyticsRepository())

        composeRule.setContent {
            AppNavigation(
                viewModel = authViewModel,
                homeViewModelFactory = { homeViewModel },
                homeAnalyticsViewModelFactory = { analyticsViewModel },
                homeTravelMapViewModelFactory = { travelMapViewModel },
                tripsViewModelFactory = { tripsViewModel },
                tripManagerViewModelFactory = { tripManagerViewModel },
            )
        }

        composeRule.onNodeWithTag("home_my_trips_button").performClick()
        composeRule.onNodeWithText("Moje podróże").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Wróć").performClick()

        composeRule.onNodeWithTag("home_new_trip_button").performClick()
        composeRule.onNodeWithText("Dodawanie podróży").assertIsDisplayed()
    }
}
