package com.example.map.ui.components.travelmap

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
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
import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.ui.components.map.OPENFREEMAP_STYLE
import com.example.map.ui.components.map.TripMap
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.ErrorRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.viewmodels.travelmap.TravelMapUiState

private val MAP_PREVIEW_HEIGHT = 200.dp
private val MAP_PREVIEW_SHAPE = RoundedCornerShape(10.dp)

@Composable
fun TravelMapCard(
    uiState: TravelMapUiState,
    onOpen: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    isReadOnly: Boolean = false,
    styleUri: String = OPENFREEMAP_STYLE,
) {
    val travelMap = uiState.travelMap
    val canOpen = travelMap != null && travelMap.trips.isNotEmpty()

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceGray)
                .then(
                    if (canOpen) {
                        Modifier.clickable(onClickLabel = "Otwórz mapę podróży", role = Role.Button, onClick = onOpen)
                    } else {
                        Modifier
                    },
                ).padding(16.dp)
                .testTag("travel_map_card"),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Mapa podróży",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            if (canOpen) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = null,
                    tint = ButtonLight,
                    modifier = Modifier.size(18.dp),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(MAP_PREVIEW_HEIGHT)
                    .clip(MAP_PREVIEW_SHAPE),
        ) {
            when {
                travelMap != null -> MapPreview(uiState = uiState, travelMap = travelMap, isReadOnly = isReadOnly, styleUri = styleUri)
                uiState.error != null -> ErrorState(error = uiState.error, backendMessage = uiState.errorMessage, onRetry = onRetry)
                else -> LoadingSkeleton()
            }
        }
    }
}

@Composable
private fun MapPreview(
    uiState: TravelMapUiState,
    travelMap: TravelMap,
    isReadOnly: Boolean,
    styleUri: String,
) {
    val lines = remember(travelMap.trips) { travelMapLines(travelMap.trips).lines }

    Box(modifier = Modifier.fillMaxSize()) {
        TripMap(
            modifier = Modifier.fillMaxSize(),
            polylines = lines,
            countries = uiState.countryShapes,
            isInteractive = false,
            styleUri = styleUri,
        )

        if (travelMap.trips.isEmpty()) {
            EmptyPrompt(isReadOnly = isReadOnly, year = uiState.year)
        } else {
            Text(
                text = formatTravelMapSummary(travelMap.countries.size, travelMap.totalDistanceKm),
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(BackgroundDark.copy(alpha = 0.85f))
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("travel_map_summary"),
            )
        }

        if (uiState.isLoading) {
            CircularProgressIndicator(
                color = ButtonLight,
                strokeWidth = 2.dp,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(18.dp)
                        .testTag("travel_map_refreshing"),
            )
        }
    }
}

@Composable
private fun EmptyPrompt(
    isReadOnly: Boolean,
    year: Int?,
) {
    val message =
        when {
            year != null -> "Brak podróży w wybranym roku ($year)."
            isReadOnly -> "Ten użytkownik nie ma jeszcze żadnych podróży."
            else -> "Nie masz jeszcze żadnych podróży. Dodaj pierwszą podróż, aby zobaczyć ją na mapie."
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark.copy(alpha = 0.55f))
                .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            color = Color.White,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("travel_map_empty"),
        )
    }
}

@Composable
private fun ErrorState(
    error: TravelMapError,
    backendMessage: String?,
    onRetry: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .padding(16.dp)
                .testTag("travel_map_error"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = travelMapErrorMessage(error, backendMessage),
            color = ErrorRed,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetry, modifier = Modifier.testTag("travel_map_retry")) {
            Text(text = "Ponów", color = ButtonLight)
        }
    }
}

@Composable
private fun LoadingSkeleton() {
    val transition = rememberInfiniteTransition(label = "travel_map_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(animation = tween(durationMillis = 700), repeatMode = RepeatMode.Reverse),
        label = "travel_map_skeleton_alpha",
    )

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark.copy(alpha = alpha))
                .testTag("travel_map_loading"),
    )
}

internal fun travelMapErrorMessage(
    error: TravelMapError,
    backendMessage: String?,
): String =
    when (error) {
        TravelMapError.NETWORK -> "Brak połączenia z internetem."
        TravelMapError.UNAUTHORIZED -> "Sesja wygasła. Zaloguj się ponownie."
        TravelMapError.NOT_FOUND -> "Mapa podróży jest niedostępna dla tego profilu."
        TravelMapError.RATE_LIMITED -> "Zbyt wiele żądań. Odczekaj chwilę."
        TravelMapError.UNKNOWN -> backendMessage?.takeIf { it.isNotBlank() } ?: "Nie udało się pobrać mapy podróży."
    }
