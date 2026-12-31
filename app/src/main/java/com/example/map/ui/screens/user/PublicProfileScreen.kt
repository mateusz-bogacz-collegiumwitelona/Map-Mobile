package com.example.map.ui.screens.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.user.toInitials
import com.example.map.ui.components.Header
import com.example.map.ui.components.analytics.TravelAnalyticsSection
import com.example.map.ui.components.dialog.ReportUserDialog
import com.example.map.ui.components.profile.ProfileDetailsSection
import com.example.map.ui.components.travelmap.TravelMapCard
import com.example.map.ui.components.trip.TripListSection
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.DangerRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsUiState
import com.example.map.ui.viewmodels.travelmap.TravelMapUiState
import com.example.map.ui.viewmodels.user.PublicProfileUiState
import com.example.map.ui.viewmodels.user.toUserMessage
import kotlinx.coroutines.delay

@Composable
fun PublicProfileScreen(
    userId: String,
    fallbackDisplayName: String,
    uiState: PublicProfileUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onRefresh: () -> Unit = {},
    onViewTripClick: (tripId: String) -> Unit,
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
    onOpenReportDialog: () -> Unit = {},
    onDismissReportDialog: () -> Unit = {},
    onReportReasonChange: (String) -> Unit = {},
    onSubmitReport: () -> Unit = {},
    onConsumeSuccessMessage: () -> Unit = {},
    analyticsState: TravelAnalyticsUiState = TravelAnalyticsUiState(),
    onAnalyticsYearSelected: (Int?) -> Unit = {},
    onAnalyticsRetry: () -> Unit = {},
    onAnalyticsRetryYears: () -> Unit = {},
    travelMapState: TravelMapUiState = TravelMapUiState(),
    onOpenTravelMap: () -> Unit = {},
    onTravelMapRetry: () -> Unit = {},
) {
    val displayName =
        uiState.profile
            ?.displayName
            ?.takeIf { it.isNotBlank() }
            ?: fallbackDisplayName.ifBlank { "Użytkownik" }
    val initials = uiState.profile?.initials ?: displayName.toInitials()

    LaunchedEffect(uiState.reportSuccessMessage) {
        if (uiState.reportSuccessMessage != null) {
            delay(4_000L)
            onConsumeSuccessMessage()
        }
    }

    if (uiState.isReportDialogVisible) {
        ReportUserDialog(
            uiState = uiState,
            onReasonChange = onReportReasonChange,
            onDismiss = onDismissReportDialog,
            onConfirm = onSubmitReport,
        )
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .testTag("public_profile_$userId"),
    ) {
        Header(
            title = "Map",
            onProfileClick = onProfileClick,
            onSettingsClick = onSettingsClick,
            onLogoutClick = onLogoutClick,
        )

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Profil publiczny",
                color = TextGray,
                fontSize = 26.sp,
                modifier = Modifier.weight(1f),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onOpenReportDialog)
                            .testTag("public_profile_report_button"),
                    color = SurfaceGray,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = "Zgłoś użytkownika",
                        tint = DangerRed,
                        modifier = Modifier.padding(9.dp),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBackClick)
                            .testTag("public_profile_back_button"),
                    color = ButtonLight,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Wróć",
                        tint = TextGray,
                        modifier = Modifier.padding(9.dp),
                    )
                }
            }
        }

        if (uiState.reportSuccessMessage != null) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceGray)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("public_profile_report_success_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = uiState.reportSuccessMessage,
                    color = ButtonLight,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = onConsumeSuccessMessage,
                    modifier = Modifier.testTag("public_profile_report_success_dismiss"),
                ) {
                    Text(text = "OK", color = ButtonLight)
                }
            }
        }

        if (!uiState.isUnavailable) {
            ProfileDetailsSection(
                isReadOnly = true,
                displayName = displayName,
                initials = initials,
                bio = uiState.profile?.bio,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .testTag("public_profile_screen"),
        ) {
            when {
                uiState.isUnavailable ->
                    UnavailableState(
                        message = "Ten profil jest prywatny lub niedostępny.",
                        onRetryClick = onRetryClick,
                    )

                uiState.profile == null && uiState.isLoadingProfile -> LoadingState()

                uiState.profile == null && uiState.profileError != null ->
                    UnavailableState(
                        message =
                            uiState.profileError.toUserMessage(
                                uiState.profileErrorMessage,
                            ),
                        onRetryClick = onRetryClick,
                    )

                uiState.profile == null -> LoadingState()

                else ->
                    ProfileContent(
                        uiState = uiState,
                        onRetryClick = onRetryClick,
                        onRefresh = onRefresh,
                        onViewTripClick = onViewTripClick,
                        analyticsState = analyticsState,
                        onAnalyticsYearSelected = onAnalyticsYearSelected,
                        onAnalyticsRetry = onAnalyticsRetry,
                        onAnalyticsRetryYears = onAnalyticsRetryYears,
                        travelMapState = travelMapState,
                        onOpenTravelMap = onOpenTravelMap,
                        onTravelMapRetry = onTravelMapRetry,
                    )
            }
        }
    }
}

@Composable
private fun ProfileContent(
    uiState: PublicProfileUiState,
    onRetryClick: () -> Unit,
    onRefresh: () -> Unit,
    onViewTripClick: (tripId: String) -> Unit,
    analyticsState: TravelAnalyticsUiState,
    onAnalyticsYearSelected: (Int?) -> Unit,
    onAnalyticsRetry: () -> Unit,
    onAnalyticsRetryYears: () -> Unit,
    travelMapState: TravelMapUiState,
    onOpenTravelMap: () -> Unit,
    onTravelMapRetry: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        TripListSection(
            uiState = uiState.tripsUiState,
            isReadOnly = true,
            onRefresh = onRefresh,
            onLoadMore = {},
            onRetry = onRetryClick,
            onViewOnMapClick = onViewTripClick,
            modifier = Modifier.weight(1f),
            headerContent = {
                TravelMapCard(
                    uiState = travelMapState,
                    onOpen = onOpenTravelMap,
                    onRetry = onTravelMapRetry,
                    isReadOnly = true,
                )

                Spacer(modifier = Modifier.height(16.dp))

                TravelAnalyticsSection(
                    uiState = analyticsState,
                    onYearSelected = onAnalyticsYearSelected,
                    onRetry = onAnalyticsRetry,
                    onRetryYears = onAnalyticsRetryYears,
                    isReadOnly = true,
                )

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Podróże użytkownika",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                )
            },
        )
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .testTag("public_profile_loading"),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(color = ButtonLight)
    }
}

@Composable
private fun UnavailableState(
    message: String,
    onRetryClick: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("public_profile_unavailable"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = TextGray,
            modifier = Modifier.size(40.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = message,
            color = TextGray,
            fontSize = 16.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onRetryClick,
            modifier = Modifier.testTag("public_profile_retry"),
        ) {
            Text(text = "Spróbuj ponownie", color = ButtonLight)
        }
    }
}
