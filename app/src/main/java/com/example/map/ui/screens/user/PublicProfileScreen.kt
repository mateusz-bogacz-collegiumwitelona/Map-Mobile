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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.ui.components.Header
import com.example.map.ui.components.trip.TripListSection
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.user.PublicProfileUiState
import com.example.map.ui.viewmodels.user.toUserMessage
import java.util.Locale

@Composable
fun PublicProfileScreen(
    userId: String,
    fallbackDisplayName: String,
    uiState: PublicProfileUiState,
    onBackClick: () -> Unit,
    onRetryClick: () -> Unit,
    onViewTripClick: (tripId: String) -> Unit,
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {}
) {
    val displayName = uiState.profile?.displayName
        ?.takeIf { it.isNotBlank() }
        ?: fallbackDisplayName.ifBlank { "Użytkownik" }
    val initials = uiState.profile?.initials ?: displayName.toInitials()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundDark)
            .testTag("public_profile_$userId")
    ) {
        Header(
            title = "Map",
            onProfileClick = onProfileClick,
            onSettingsClick = onSettingsClick,
            onLogoutClick = onLogoutClick
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Profil publiczny",
                color = TextGray,
                fontSize = 26.sp,
                modifier = Modifier.weight(1f)
            )

            Surface(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onBackClick)
                    .testTag("public_profile_back_button"),
                color = ButtonLight,
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Wróć",
                    tint = TextGray,
                    modifier = Modifier.padding(9.dp)
                )
            }
        }

        ProfileIdentity(
            displayName = displayName,
            initials = initials,
            bio = uiState.profile?.bio
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("public_profile_screen")
        ) {
            when {
                uiState.isUnavailable -> UnavailableState(
                    message = "Ten profil jest prywatny lub niedostępny.",
                    onRetryClick = onRetryClick
                )

                uiState.profile == null && uiState.isLoadingProfile -> LoadingState()

                uiState.profile == null && uiState.profileError != null -> UnavailableState(
                    message = uiState.profileError.toUserMessage(
                        uiState.profileErrorMessage
                    ),
                    onRetryClick = onRetryClick
                )

                uiState.profile == null -> LoadingState()

                else -> ProfileContent(
                    uiState = uiState,
                    onRetryClick = onRetryClick,
                    onViewTripClick = onViewTripClick
                )
            }
        }
    }
}

@Composable
private fun ProfileIdentity(
    displayName: String,
    initials: String,
    bio: String?
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(SurfaceGray),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = initials,
                color = ButtonLight,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (bio.isNullOrBlank()) {
                Text(
                    text = "Podróże i statystyki użytkownika",
                    color = TextGray,
                    fontSize = 13.sp
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bio,
                    color = TextGray,
                    fontSize = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ProfileContent(
    uiState: PublicProfileUiState,
    onRetryClick: () -> Unit,
    onViewTripClick: (tripId: String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("public_profile_stats"),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StatCard(
                label = "Podróże",
                value = uiState.tripCount.toString(),
                tag = "public_profile_trip_count",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Dystans",
                value = formatDistance(uiState.totalDistanceKm),
                tag = "public_profile_distance",
                modifier = Modifier.weight(1f)
            )
            StatCard(
                label = "Kraje",
                value = uiState.countryCount?.toString() ?: "—",
                tag = "public_profile_country_count",
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Podróże użytkownika",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )

        Spacer(modifier = Modifier.height(10.dp))

        TripListSection(
            uiState = uiState.tripsUiState,
            isReadOnly = true,
            onRefresh = onRetryClick,
            onLoadMore = {},
            onRetry = onRetryClick,
            onViewOnMapClick = onViewTripClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun StatCard(
    label: String,
    value: String,
    tag: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(SurfaceGray)
            .padding(vertical = 12.dp, horizontal = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(tag)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            color = TextGray,
            fontSize = 12.sp,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun LoadingState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .testTag("public_profile_loading"),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator(color = ButtonLight)
    }
}

@Composable
private fun UnavailableState(
    message: String,
    onRetryClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .testTag("public_profile_unavailable"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.Lock,
            contentDescription = null,
            tint = TextGray,
            modifier = Modifier.size(40.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        Text(
            text = message,
            color = TextGray,
            fontSize = 16.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onRetryClick,
            modifier = Modifier.testTag("public_profile_retry")
        ) {
            Text(text = "Spróbuj ponownie", color = ButtonLight)
        }
    }
}

private fun formatDistance(distanceKm: Double): String =
    String.format(Locale("pl", "PL"), "%.1f km", distanceKm)

private fun String.toInitials(): String =
    split(" ")
        .filter { it.isNotBlank() }
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }
