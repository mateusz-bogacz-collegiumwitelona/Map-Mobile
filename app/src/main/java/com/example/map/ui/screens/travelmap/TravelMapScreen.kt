package com.example.map.ui.screens.travelmap

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.ui.components.map.OPENFREEMAP_STYLE
import com.example.map.ui.components.map.TripMap
import com.example.map.ui.components.timeline.TimelineSelector
import com.example.map.ui.components.travelmap.TravelMapCountrySheet
import com.example.map.ui.components.travelmap.TravelMapTripSheet
import com.example.map.ui.components.travelmap.formatTravelMapSummary
import com.example.map.ui.components.travelmap.travelMapErrorMessage
import com.example.map.ui.components.travelmap.travelMapLines
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.ErrorRed
import com.example.map.ui.viewmodels.travelmap.TravelMapUiState
import kotlin.math.roundToInt

private val PANEL_SHAPE = RoundedCornerShape(12.dp)
private val PANEL_COLOR = BackgroundDark.copy(alpha = 0.9f)
private val CLOSE_BUTTON_SPACE = 76.dp

@Composable
fun TravelMapScreen(
    uiState: TravelMapUiState,
    onBackClick: () -> Unit,
    onYearSelected: (Int?) -> Unit,
    onRetry: () -> Unit,
    onOpenTrip: (tripId: String) -> Unit,
    isReadOnly: Boolean = false,
    styleUri: String = OPENFREEMAP_STYLE,
) {
    var selectedTripId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedCountryCode by rememberSaveable { mutableStateOf<String?>(null) }
    var panelBottomPx by remember { mutableIntStateOf(0) }
    var sheetCoveredHeight by remember { mutableIntStateOf(0) }
    val statusBarHeight = WindowInsets.statusBars.getTop(LocalDensity.current)

    val travelMap = uiState.travelMap
    val selectedTrip = travelMap?.trips?.firstOrNull { it.tripId == selectedTripId }
    val selectedCountry = travelMap?.countries?.firstOrNull { it.isoCode == selectedCountryCode }
    val mapLines = remember(travelMap?.trips, selectedTrip?.tripId) { travelMapLines(travelMap?.trips.orEmpty(), selectedTrip?.tripId) }
    val focusedLineIds =
        remember(mapLines, selectedTrip?.tripId, sheetCoveredHeight) {
            val tripId = selectedTrip?.tripId
            if (tripId == null || sheetCoveredHeight == 0) {
                emptySet()
            } else {
                mapLines.tripIdByLineId.filterValues { it == tripId }.keys
            }
        }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .testTag("travel_map_screen"),
    ) {
        TripMap(
            modifier = Modifier.fillMaxSize(),
            isFullscreen = true,
            onFullscreenChange = { isFullscreen -> if (!isFullscreen) onBackClick() },
            polylines = mapLines.lines,
            countries = uiState.countryShapes,
            highlightedCountryCode = selectedCountry?.isoCode,
            onCountryClick = { isoCode ->
                selectedCountryCode = isoCode
                selectedTripId = null
                sheetCoveredHeight = 0
            },
            onRouteClick = { lineId ->
                mapLines.tripIdByLineId[lineId]?.let { tripId ->
                    selectedTripId = tripId
                    selectedCountryCode = null
                }
            },
            focusedRouteIds = focusedLineIds,
            focusBottomInsetPx = sheetCoveredHeight,
            overlayTopInsetPx = (panelBottomPx - statusBarHeight).coerceAtLeast(0),
            styleUri = styleUri,
        )

        Column(
            modifier =
                Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 12.dp, top = 12.dp, end = CLOSE_BUTTON_SPACE)
                    .onGloballyPositioned { panelBottomPx = it.boundsInParent().bottom.roundToInt() },
        ) {
            if (uiState.availableYears.isNotEmpty()) {
                TimelineSelector(
                    selectedYear = uiState.year,
                    availableYears = uiState.availableYears,
                    onYearSelected = { year ->
                        selectedTripId = null
                        selectedCountryCode = null
                        sheetCoveredHeight = 0
                        onYearSelected(year)
                    },
                    testTagPrefix = "travel_map",
                    modifier =
                        Modifier
                            .clip(PANEL_SHAPE)
                            .background(PANEL_COLOR)
                            .padding(10.dp),
                )
                Spacer(modifier = Modifier.height(8.dp))
            }

            if (travelMap != null) {
                StatusPill(
                    text =
                        if (travelMap.trips.isEmpty()) {
                            emptyMessage(isReadOnly = isReadOnly, year = uiState.year)
                        } else {
                            formatTravelMapSummary(travelMap.countries.size, travelMap.totalDistanceKm)
                        },
                    isLoading = uiState.isLoading,
                )
            }
        }

        when {
            travelMap == null && uiState.error != null ->
                ErrorPanel(
                    message = travelMapErrorMessage(uiState.error, uiState.errorMessage),
                    onRetry = onRetry,
                    modifier = Modifier.align(Alignment.Center),
                )

            travelMap == null ->
                CircularProgressIndicator(
                    color = ButtonLight,
                    modifier =
                        Modifier
                            .align(Alignment.Center)
                            .testTag("travel_map_screen_loading"),
                )
        }

        selectedTrip?.let { trip ->
            TravelMapTripSheet(
                trip = trip,
                onOpenTrip = { onOpenTrip(trip.tripId) },
                onDismiss = {
                    selectedTripId = null
                    sheetCoveredHeight = 0
                },
                onCoveredHeightChange = { sheetCoveredHeight = it },
            )
        }

        selectedCountry?.let { country ->
            TravelMapCountrySheet(
                country = country,
                onDismiss = { selectedCountryCode = null },
            )
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    isLoading: Boolean,
) {
    Row(
        modifier =
            Modifier
                .clip(RoundedCornerShape(50))
                .background(PANEL_COLOR)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("travel_map_screen_summary"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        if (isLoading) {
            Spacer(modifier = Modifier.width(8.dp))
            CircularProgressIndicator(color = ButtonLight, strokeWidth = 2.dp, modifier = Modifier.size(14.dp))
        }
    }
}

@Composable
private fun ErrorPanel(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clip(PANEL_SHAPE)
                .background(PANEL_COLOR)
                .padding(16.dp)
                .testTag("travel_map_screen_error"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(text = message, color = ErrorRed, fontSize = 14.sp, textAlign = TextAlign.Center)
        TextButton(onClick = onRetry, modifier = Modifier.testTag("travel_map_screen_retry")) {
            Text(text = "Ponów", color = ButtonLight)
        }
    }
}

private fun emptyMessage(
    isReadOnly: Boolean,
    year: Int?,
): String =
    when {
        year != null -> "Brak podróży w wybranym roku ($year)."
        isReadOnly -> "Ten użytkownik nie ma jeszcze żadnych podróży."
        else -> "Nie masz jeszcze żadnych podróży."
    }
