package com.example.map.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.map.domain.model.user.UserProfile
import com.example.map.domain.model.user.initialsOf
import com.example.map.ui.screens.HomeScreen
import com.example.map.ui.screens.auth.ChangeEmailScreen
import com.example.map.ui.screens.auth.ConfirmEmailScreen
import com.example.map.ui.screens.auth.LoginScreen
import com.example.map.ui.screens.auth.RegisterScreen
import com.example.map.ui.screens.settings.ProfilePrivacySettingsScreen
import com.example.map.ui.screens.settings.SettingsScreen
import com.example.map.ui.screens.travelmap.TravelMapScreen
import com.example.map.ui.screens.trip.TripDetailsScreen
import com.example.map.ui.screens.trip.TripManagerScreen
import com.example.map.ui.screens.trip.TripsScreen
import com.example.map.ui.screens.user.PublicProfileScreen
import com.example.map.ui.screens.user.UserDiscoveryScreen
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsViewModel
import com.example.map.ui.viewmodels.auth.AuthViewModel
import com.example.map.ui.viewmodels.auth.ChangeEmailViewModel
import com.example.map.ui.viewmodels.auth.ConfirmEmailViewModel
import com.example.map.ui.viewmodels.auth.RegisterViewModel
import com.example.map.ui.viewmodels.home.HomeViewModel
import com.example.map.ui.viewmodels.settings.ProfilePrivacySettingsViewModel
import com.example.map.ui.viewmodels.settings.SettingsViewModel
import com.example.map.ui.viewmodels.travelmap.TravelMapViewModel
import com.example.map.ui.viewmodels.trip.TripDetailsViewModel
import com.example.map.ui.viewmodels.trip.TripManagerViewModel
import com.example.map.ui.viewmodels.trip.TripsViewModel
import com.example.map.ui.viewmodels.user.PublicProfileViewModel
import com.example.map.ui.viewmodels.user.PublicTripDetailsViewModel
import com.example.map.ui.viewmodels.user.UserDiscoveryViewModel
import kotlinx.coroutines.delay

private const val LOGIN_ROUTE = "login"
private const val HOME_ROUTE = "home"
private const val SETTINGS_ROUTE = "settings"
private const val CHANGE_EMAIL_ROUTE = "change_email"
private const val PROFILE_PRIVACY_ROUTE = "profile_privacy"
private const val REGISTER_ROUTE = "register"
private const val CONFIRM_EMAIL_ROUTE = "confirm_email"
private const val TRIP_LIST_ROUTE = "trip_list"
private const val TRIP_MANAGER_ROUTE = "trip_manager"
private const val TRIP_DETAILS_ROUTE = "trip_details"
private const val USER_DISCOVERY_ROUTE = "user_discovery"
private const val PUBLIC_PROFILE_ROUTE = "public_profile"
private const val PUBLIC_TRIP_DETAILS_ROUTE = "public_trip_details"
private const val TRAVEL_MAP_ROUTE = "travel_map"

@Composable
fun AppNavigation(
    viewModel: AuthViewModel,
    modifier: Modifier = Modifier,
    homeViewModelFactory: @Composable () -> HomeViewModel = { hiltViewModel() },
    homeAnalyticsViewModelFactory: @Composable () -> TravelAnalyticsViewModel = {
        hiltViewModel()
    },
    settingsViewModelFactory: @Composable () -> SettingsViewModel = { hiltViewModel() },
    changeEmailViewModelFactory: @Composable () -> ChangeEmailViewModel = { hiltViewModel() },
    tripsViewModelFactory: @Composable () -> TripsViewModel = { hiltViewModel() },
    tripManagerViewModelFactory: @Composable () -> TripManagerViewModel = { hiltViewModel() },
    tripDetailsViewModelFactory: @Composable () -> TripDetailsViewModel = { hiltViewModel() },
    userDiscoveryViewModelFactory: @Composable () -> UserDiscoveryViewModel = { hiltViewModel() },
    publicProfileViewModelFactory: @Composable () -> PublicProfileViewModel = { hiltViewModel() },
    publicProfileAnalyticsViewModelFactory: @Composable () -> TravelAnalyticsViewModel = {
        hiltViewModel()
    },
    publicTripDetailsViewModelFactory: @Composable () -> PublicTripDetailsViewModel = {
        hiltViewModel()
    },
    homeTravelMapViewModelFactory: @Composable () -> TravelMapViewModel = { hiltViewModel() },
    publicProfileTravelMapViewModelFactory: @Composable () -> TravelMapViewModel = { hiltViewModel() },
    travelMapViewModelFactory: @Composable () -> TravelMapViewModel = { hiltViewModel() },
    profileViewModelFactory: @Composable () -> ProfilePrivacySettingsViewModel = {
        hiltViewModel()
    },
    registerViewModelFactory: @Composable () -> RegisterViewModel = { hiltViewModel() },
    confirmEmailViewModelFactory: @Composable () -> ConfirmEmailViewModel = { hiltViewModel() },
) {
    val uiState by viewModel.uiState.collectAsState()
    val navController = rememberNavController()
    val currentBackStackEntry by navController.currentBackStackEntryAsState()

    val destination =
        if (uiState.isAuthenticated) HOME_ROUTE else LOGIN_ROUTE

    LaunchedEffect(destination) {
        val currentRoute =
            navController.currentBackStackEntry
                ?.destination
                ?.route

        if (currentRoute != null && currentRoute != destination) {
            navController.navigate(destination) {
                popUpTo(navController.graph.id) {
                    inclusive = true
                }
                launchSingleTop = true
            }
        }
    }

    Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = destination,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            composable(LOGIN_ROUTE) {
                LaunchedEffect(uiState.requiresEmailVerification) {
                    if (uiState.requiresEmailVerification) {
                        viewModel.consumeEmailVerificationNavigation()
                        navController.navigate(CONFIRM_EMAIL_ROUTE) {
                            launchSingleTop = true
                        }
                    }
                }

                LoginScreen(
                    state = uiState,
                    onLoginClick = viewModel::login,
                    onInputsChanged = viewModel::clearErrors,
                    onRegisterClick = {
                        navController.navigate(REGISTER_ROUTE)
                    },
                )
            }

            composable(REGISTER_ROUTE) {
                val registerViewModel = registerViewModelFactory()

                RegisterScreen(
                    onRegisterSuccess = { _ ->
                        navController.navigate(CONFIRM_EMAIL_ROUTE) {
                            popUpTo(LOGIN_ROUTE) {
                                inclusive = false
                            }
                            launchSingleTop = true
                        }
                    },
                    onNavigateBackToLogin = {
                        navController.popBackStack()
                    },
                    viewModel = registerViewModel,
                )
            }

            composable(CONFIRM_EMAIL_ROUTE) {
                val confirmEmailViewModel = confirmEmailViewModelFactory()
                val confirmEmailState by confirmEmailViewModel.uiState.collectAsState()

                LaunchedEffect(confirmEmailState.isVerified) {
                    if (confirmEmailState.isVerified) {
                        delay(3_000L)
                        navController.popBackStack(LOGIN_ROUTE, inclusive = false)
                    }
                }

                ConfirmEmailScreen(
                    uiState = confirmEmailState,
                    onCodeChange = confirmEmailViewModel::onCodeChange,
                    onConfirmClick = confirmEmailViewModel::confirmEmail,
                    onResendClick = confirmEmailViewModel::resendCode,
                    onBackClick = {
                        confirmEmailViewModel.leaveScreen()
                        navController.popBackStack(LOGIN_ROUTE, inclusive = false)
                    },
                )
            }

            composable(HOME_ROUTE) {
                val homeViewModel = homeViewModelFactory()
                val homeState by homeViewModel.uiState.collectAsState()
                val analyticsViewModel = homeAnalyticsViewModelFactory()
                val analyticsState by analyticsViewModel.uiState.collectAsState()
                val travelMapViewModel = homeTravelMapViewModelFactory()
                val travelMapState by travelMapViewModel.uiState.collectAsState()

                LaunchedEffect(Unit) {
                    analyticsViewModel.load()
                }

                LaunchedEffect(analyticsState.selectedYear) {
                    travelMapViewModel.load(year = analyticsState.selectedYear)
                }

                HomeScreen(
                    uiState = homeState,
                    onProfileClick = {
                        navController.navigate(PROFILE_PRIVACY_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onMyTripsClick = {
                        navController.navigate(TRIP_LIST_ROUTE)
                    },
                    onNewTripClick = {
                        navController.navigate(TRIP_MANAGER_ROUTE)
                    },
                    onDiscoverUsersClick = {
                        navController.navigate(USER_DISCOVERY_ROUTE)
                    },
                    onRetryProfileClick = homeViewModel::loadProfile,
                    analyticsState = analyticsState,
                    onAnalyticsYearSelected = analyticsViewModel::selectYear,
                    onAnalyticsRetry = analyticsViewModel::retry,
                    onAnalyticsRetryYears = analyticsViewModel::retryYears,
                    travelMapState = travelMapState,
                    onOpenTravelMap = {
                        navController.navigate(travelMapRoute(userId = null, year = analyticsState.selectedYear))
                    },
                    onTravelMapRetry = travelMapViewModel::retry,
                )
            }

            composable(USER_DISCOVERY_ROUTE) {
                val userDiscoveryViewModel = userDiscoveryViewModelFactory()
                val userDiscoveryState by userDiscoveryViewModel.uiState.collectAsState()

                UserDiscoveryScreen(
                    uiState = userDiscoveryState,
                    onSearchTermChange =
                        userDiscoveryViewModel::onSearchTermChange,
                    onClearSearch = userDiscoveryViewModel::clearSearch,
                    onLoadMore = userDiscoveryViewModel::loadNextPage,
                    onRetry = userDiscoveryViewModel::retry,
                    onUserClick = { user ->
                        navController.navigate(
                            "$PUBLIC_PROFILE_ROUTE/${Uri.encode(user.id)}" +
                                "?displayName=${Uri.encode(user.displayName)}",
                        )
                    },
                    onBackClick = { navController.popBackStack() },
                    onProfileClick = {
                        navController.navigate(PROFILE_PRIVACY_ROUTE)
                    },
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                )
            }

            composable(
                route = "$PUBLIC_PROFILE_ROUTE/{userId}?displayName={displayName}",
                arguments =
                    listOf(
                        navArgument("userId") {
                            type = NavType.StringType
                        },
                        navArgument("displayName") {
                            type = NavType.StringType
                            defaultValue = ""
                        },
                    ),
            ) { backStackEntry ->
                val userId =
                    backStackEntry.arguments
                        ?.getString("userId")
                        .orEmpty()
                val displayName =
                    backStackEntry.arguments
                        ?.getString("displayName")
                        .orEmpty()

                val publicProfileViewModel = publicProfileViewModelFactory()
                val publicProfileState by publicProfileViewModel.uiState.collectAsState()
                val analyticsViewModel = publicProfileAnalyticsViewModelFactory()
                val analyticsState by analyticsViewModel.uiState.collectAsState()
                val travelMapViewModel = publicProfileTravelMapViewModelFactory()
                val travelMapState by travelMapViewModel.uiState.collectAsState()

                LaunchedEffect(userId) {
                    publicProfileViewModel.loadProfile(userId)
                    analyticsViewModel.load(userId)
                }

                LaunchedEffect(userId, analyticsState.selectedYear) {
                    travelMapViewModel.load(userId = userId, year = analyticsState.selectedYear)
                }

                PublicProfileScreen(
                    userId = userId,
                    fallbackDisplayName = displayName,
                    uiState = publicProfileState,
                    onBackClick = { navController.popBackStack() },
                    onRetryClick = publicProfileViewModel::retry,
                    onRefresh = publicProfileViewModel::refresh,
                    onViewTripClick = { tripId ->
                        navController.navigate(
                            "$PUBLIC_TRIP_DETAILS_ROUTE/${Uri.encode(userId)}/" +
                                Uri.encode(tripId),
                        )
                    },
                    onProfileClick = {
                        navController.navigate(PROFILE_PRIVACY_ROUTE)
                    },
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                    onOpenReportDialog = publicProfileViewModel::openReportDialog,
                    onDismissReportDialog = publicProfileViewModel::dismissReportDialog,
                    onReportReasonChange = publicProfileViewModel::onReportReasonChange,
                    onSubmitReport = { publicProfileViewModel.submitReport(userId) },
                    onConsumeSuccessMessage = publicProfileViewModel::consumeSuccessMessage,
                    analyticsState = analyticsState,
                    onAnalyticsYearSelected = analyticsViewModel::selectYear,
                    onAnalyticsRetry = analyticsViewModel::retry,
                    onAnalyticsRetryYears = analyticsViewModel::retryYears,
                    travelMapState = travelMapState,
                    onOpenTravelMap = {
                        navController.navigate(travelMapRoute(userId = userId, year = analyticsState.selectedYear))
                    },
                    onTravelMapRetry = travelMapViewModel::retry,
                )
            }

            composable(
                route = "$TRAVEL_MAP_ROUTE?userId={userId}&year={year}",
                arguments =
                    listOf(
                        navArgument("userId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                        navArgument("year") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { backStackEntry ->
                val userId =
                    backStackEntry.arguments
                        ?.getString("userId")
                        ?.takeIf { it.isNotBlank() }
                val initialYear =
                    backStackEntry.arguments
                        ?.getString("year")
                        ?.toIntOrNull()

                val travelMapViewModel = travelMapViewModelFactory()
                val travelMapState by travelMapViewModel.uiState.collectAsState()

                LaunchedEffect(userId) {
                    travelMapViewModel.open(userId = userId, initialYear = initialYear)
                }

                TravelMapScreen(
                    uiState = travelMapState,
                    onBackClick = { navController.popBackStack() },
                    onYearSelected = travelMapViewModel::selectYear,
                    onRetry = travelMapViewModel::retry,
                    onOpenTrip = { tripId ->
                        if (userId == null) {
                            navController.navigate("$TRIP_DETAILS_ROUTE/${Uri.encode(tripId)}")
                        } else {
                            navController.navigate(
                                "$PUBLIC_TRIP_DETAILS_ROUTE/${Uri.encode(userId)}/" + Uri.encode(tripId),
                            )
                        }
                    },
                    isReadOnly = userId != null,
                )
            }

            composable(
                route = "$PUBLIC_TRIP_DETAILS_ROUTE/{userId}/{tripId}",
                arguments =
                    listOf(
                        navArgument("userId") {
                            type = NavType.StringType
                        },
                        navArgument("tripId") {
                            type = NavType.StringType
                        },
                    ),
            ) { backStackEntry ->
                val userId =
                    backStackEntry.arguments
                        ?.getString("userId")
                        .orEmpty()
                val tripId =
                    backStackEntry.arguments
                        ?.getString("tripId")
                        .orEmpty()

                val publicTripDetailsViewModel =
                    publicTripDetailsViewModelFactory()
                val publicTripDetailsState by
                    publicTripDetailsViewModel.uiState.collectAsState()

                LaunchedEffect(userId, tripId) {
                    publicTripDetailsViewModel.loadTrip(userId, tripId)
                }

                TripDetailsScreen(
                    state = publicTripDetailsState,
                    onBackClick = { navController.popBackStack() },
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                    onRetryClick = publicTripDetailsViewModel::retry,
                    isReadOnly = true,
                )
            }

            composable(TRIP_LIST_ROUTE) {
                val tripsViewModel = tripsViewModelFactory()
                val tripsState by tripsViewModel.uiState.collectAsState()

                LaunchedEffect(currentBackStackEntry) {
                    if (currentBackStackEntry?.destination?.route == TRIP_LIST_ROUTE) {
                        tripsViewModel.refresh()
                    }
                }

                TripsScreen(
                    uiState = tripsState,
                    onSearchChanged = tripsViewModel::onSearchChange,
                    onSortChange = tripsViewModel::onSortChange,
                    onRefresh = tripsViewModel::refresh,
                    onLoadMore = tripsViewModel::loadNextPage,
                    onRetry = tripsViewModel::retry,
                    onViewOnMapClick = { tripId ->
                        navController.navigate("$TRIP_DETAILS_ROUTE/${Uri.encode(tripId)}")
                    },
                    onBackClick = { navController.popBackStack() },
                    onProfileClick = {
                        navController.navigate(PROFILE_PRIVACY_ROUTE)
                    },
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                    onEditTripClick = { tripId ->
                        navController.navigate("$TRIP_MANAGER_ROUTE?tripId=$tripId")
                    },
                    onDeleteTripClick = tripsViewModel::deleteTrip,
                    onCreateTripClick = {
                        navController.navigate(TRIP_MANAGER_ROUTE)
                    },
                )
            }

            composable(
                route = "$TRIP_DETAILS_ROUTE/{tripId}",
                arguments =
                    listOf(
                        navArgument("tripId") {
                            type = NavType.StringType
                        },
                    ),
            ) { backStackEntry ->
                val tripId =
                    backStackEntry.arguments
                        ?.getString("tripId")
                        .orEmpty()

                val tripDetailsViewModel = tripDetailsViewModelFactory()
                val tripDetailsState by tripDetailsViewModel.uiState.collectAsState()

                LaunchedEffect(tripId) {
                    tripDetailsViewModel.loadTrip(tripId)
                }

                LaunchedEffect(currentBackStackEntry) {
                    if (currentBackStackEntry == backStackEntry) {
                        tripDetailsViewModel.refresh()
                    }
                }

                LaunchedEffect(tripDetailsState.isDeleted, currentBackStackEntry) {
                    if (tripDetailsState.isDeleted && currentBackStackEntry == backStackEntry) {
                        navController.popBackStack()
                    }
                }

                TripDetailsScreen(
                    state = tripDetailsState,
                    onBackClick = { navController.popBackStack() },
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                    onRetryClick = {
                        tripDetailsViewModel.loadTrip(tripId)
                    },
                    onEditClick = {
                        navController.navigate("$TRIP_MANAGER_ROUTE?tripId=${Uri.encode(tripId)}")
                    },
                    onDeleteConfirm = tripDetailsViewModel::deleteTrip,
                    onDeleteDialogDismiss = tripDetailsViewModel::dismissDeleteError,
                )
            }

            composable(
                route = "$TRIP_MANAGER_ROUTE?tripId={tripId}",
                arguments =
                    listOf(
                        navArgument("tripId") {
                            type = NavType.StringType
                            nullable = true
                            defaultValue = null
                        },
                    ),
            ) { backStackEntry ->
                val tripId = backStackEntry.arguments?.getString("tripId")
                val tripManagerViewModel = tripManagerViewModelFactory()
                val tripManagerState by tripManagerViewModel.uiState.collectAsState()

                LaunchedEffect(tripId) {
                    tripManagerViewModel.loadTrip(tripId)
                }

                TripManagerScreen(
                    state = tripManagerState,
                    onBackClick = { navController.popBackStack() },
                    onTitleChange = tripManagerViewModel::onTitleChange,
                    onProfileClick = {
                        navController.navigate(PROFILE_PRIVACY_ROUTE)
                    },
                    onDescriptionChange = tripManagerViewModel::onDescriptionChange,
                    onStartDateSelected =
                        tripManagerViewModel::onStartDateSelected,
                    onEndDateEnabledChange =
                        tripManagerViewModel::onEndDateEnabledChange,
                    onEndDateSelected =
                        tripManagerViewModel::onEndDateSelected,
                    onAddSegment = tripManagerViewModel::addSegment,
                    onRemoveSegment = tripManagerViewModel::removeSegment,
                    onMoveSegment = tripManagerViewModel::moveSegment,
                    onTransportTypeChange =
                        tripManagerViewModel::onTransportTypeChange,
                    onOpenPlacePicker =
                        tripManagerViewModel::openPlacePicker,
                    onAddWaypoint = tripManagerViewModel::openWaypointPicker,
                    onRemoveWaypoint = tripManagerViewModel::removeWaypoint,
                    onMoveWaypoint = tripManagerViewModel::moveWaypoint,
                    onClosePlacePicker =
                        tripManagerViewModel::closePlacePicker,
                    onPlaceQueryChange =
                        tripManagerViewModel::onPlaceQueryChange,
                    onPlaceSelected =
                        tripManagerViewModel::selectPlace,
                    onSaveTrip = tripManagerViewModel::saveTrip,
                    onTripCreated = { navController.popBackStack() },
                    onSettingsClick = {
                        navController.navigate(SETTINGS_ROUTE)
                    },
                    onLogoutClick = viewModel::logout,
                )
            }

            composable(PROFILE_PRIVACY_ROUTE) {
                val profileViewModel = profileViewModelFactory()
                val profileState by profileViewModel.uiState.collectAsState()

                ProfilePrivacySettingsScreen(
                    uiState = profileState,
                    onFirstNameChange = profileViewModel::onFirstNameChange,
                    onLastNameChange = profileViewModel::onLastNameChange,
                    onVisibilityChange = profileViewModel::onVisibilityChange,
                    onSaveClick = profileViewModel::save,
                    onBackClick = {
                        navController.popBackStack()
                    },
                )
            }

            composable(SETTINGS_ROUTE) {
                val settingsViewModel = settingsViewModelFactory()
                val settingsState by settingsViewModel.uiState.collectAsState()

                LaunchedEffect(settingsState.isAccountDeleted) {
                    if (settingsState.isAccountDeleted) {
                        viewModel.onAccountDeleted()
                    }
                }

                SettingsScreen(
                    uiState = settingsState,
                    onBackClick = { navController.popBackStack() },
                    onChangeEmailClick = {
                        navController.navigate(CHANGE_EMAIL_ROUTE)
                    },
                    onDeleteAccountClick =
                        settingsViewModel::showDeleteDialog,
                    onDismissDeleteDialog =
                        settingsViewModel::dismissDeleteDialog,
                    onConfirmDeleteAccount =
                        settingsViewModel::deleteAccount,
                )
            }

            composable(CHANGE_EMAIL_ROUTE) {
                val changeEmailViewModel = changeEmailViewModelFactory()
                val changeEmailState by changeEmailViewModel.uiState.collectAsState()

                ChangeEmailScreen(
                    uiState = changeEmailState,
                    onNewEmailChange =
                        changeEmailViewModel::onNewEmailChange,
                    onCodeChange =
                        changeEmailViewModel::onCodeChange,
                    onSubmitEmail =
                        changeEmailViewModel::submitNewEmail,
                    onSubmitCode =
                        changeEmailViewModel::submitCode,
                    onBackToEmail =
                        changeEmailViewModel::backToEmailEntry,
                    onDone = {
                        navController.popBackStack(
                            SETTINGS_ROUTE,
                            inclusive = false,
                        )
                    },
                    onBackClick = { navController.popBackStack() },
                )
            }
        }
    }
}

private fun UserProfile.displayName(): String =
    listOf(firstName.trim(), lastName.trim())
        .filter { it.isNotEmpty() }
        .joinToString(" ")
        .ifEmpty { "Użytkownik" }

private fun UserProfile.displayInitials(): String = initialsOf(firstName, lastName)

private fun travelMapRoute(
    userId: String?,
    year: Int?,
): String {
    val arguments =
        listOfNotNull(
            userId?.let { "userId=${Uri.encode(it)}" },
            year?.let { "year=$it" },
        )
    return if (arguments.isEmpty()) TRAVEL_MAP_ROUTE else "$TRAVEL_MAP_ROUTE?${arguments.joinToString("&")}"
}
