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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.user.toInitials
import com.example.map.ui.components.Header
import com.example.map.ui.components.dialog.ReportUserDialog
import com.example.map.ui.components.profile.ProfileDetailsSection
import com.example.map.ui.components.trip.TripListSection
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.DangerRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.user.PublicProfileUiState
import com.example.map.ui.viewmodels.user.toUserMessage
import kotlinx.coroutines.delay
import java.util.Locale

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
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .testTag("public_profile_stats"),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            StatCard(
                label = "Podróże",
                value = uiState.tripCount?.toString() ?: "—",
                tag = "public_profile_trip_count",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "Dystans",
                value = uiState.totalDistanceKm?.let(::formatDistance) ?: "—",
                tag = "public_profile_distance",
                modifier = Modifier.weight(1f),
            )
            StatCard(
                label = "Kraje",
                value = uiState.countryCount?.toString() ?: "—",
                tag = "public_profile_country_count",
                modifier = Modifier.weight(1f),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Podróże użytkownika",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium,
        )

        Spacer(modifier = Modifier.height(10.dp))

        TripListSection(
            uiState = uiState.tripsUiState,
            isReadOnly = true,
            onRefresh = onRefresh,
            onLoadMore = {},
            onRetry = onRetryClick,
            onViewOnMapClick = onViewTripClick,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceGray)
                .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(tag),
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = TextGray,
            fontSize = 12.sp,
            textAlign = TextAlign.Center,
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

private fun formatDistance(distanceKm: Double): String = String.format(Locale.forLanguageTag("pl-PL"), "%.1f km", distanceKm)
