package com.example.map.ui.screens.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.ui.components.Header
import com.example.map.ui.components.map.TripMap
import com.example.map.ui.components.map.tripSegmentsToMapLines
import com.example.map.ui.components.map.tripSegmentsToMapMarkers
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.DangerRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.trip.TripDetailsUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.roundToInt

@Composable
fun TripDetailsScreen(
    state: TripDetailsUiState,
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onLogoutClick: () -> Unit,
    onRetryClick: () -> Unit,
    isReadOnly: Boolean = false,
) {
    val trip = state.trip

    var isMapFullscreen by rememberSaveable { mutableStateOf(false) }
    var mapBounds by remember { mutableStateOf<Rect?>(null) }
    var rootPositionInWindow by remember { mutableStateOf(Offset.Zero) }
    var mapAnchorBoundsInWindow by remember { mutableStateOf<Rect?>(null) }
    val density = LocalDensity.current

    fun updateMapBounds() {
        val anchorBounds = mapAnchorBoundsInWindow ?: return

        mapBounds =
            Rect(
                left = anchorBounds.left - rootPositionInWindow.x,
                top = anchorBounds.top - rootPositionInWindow.y,
                right = anchorBounds.right - rootPositionInWindow.x,
                bottom = anchorBounds.bottom - rootPositionInWindow.y,
            )
    }

    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .testTag("trip_details_screen")
                .clipToBounds()
                .onGloballyPositioned { coordinates ->
                    rootPositionInWindow = coordinates.positionInWindow()
                    updateMapBounds()
                },
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(BackgroundDark),
        ) {
            Spacer(modifier = Modifier.height(64.dp))
            Spacer(modifier = Modifier.height(66.dp))
            when {
                state.isLoading -> {
                    CircularProgressIndicator(
                        modifier =
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .padding(24.dp),
                        color = ButtonLight,
                    )
                }

                state.errorMessage != null -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = state.errorMessage,
                            color = DangerRed,
                        )
                        TextButton(onClick = onRetryClick) {
                            Text("Spróbuj ponownie")
                        }
                    }
                }

                trip != null -> {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        val description =
                            trip.draft.description
                                ?.takeIf(String::isNotBlank)

                        if (description != null || !isReadOnly) {
                            Text(
                                text = description ?: "Brak opisu podróży.",
                                color = TextGray,
                                fontSize = 16.sp,
                            )
                        }

                        InfoCard(
                            title = "Całkowity dystans",
                            value = formatDistance(state.totalDistanceKm),
                        )

                        val dateRange =
                            "${formatDate(trip.draft.startDateMillis)} – " +
                                (trip.draft.endDateMillis?.let(::formatDate) ?: "Trwa")

                        InfoCard(
                            title = "Termin podróży",
                            value = dateRange,
                        )

                        Text(
                            text = "Trasa na mapie",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 4.dp),
                        )

                        Box(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .onGloballyPositioned { coordinates ->
                                        val position = coordinates.positionInWindow()
                                        val size = coordinates.size
                                        mapAnchorBoundsInWindow =
                                            Rect(
                                                left = position.x,
                                                top = position.y,
                                                right = position.x + size.width,
                                                bottom = position.y + size.height,
                                            )
                                        updateMapBounds()
                                    },
                        )

                        if (state.hasMissingCarRoute) {
                            MissingRouteNote()
                        }

                        Text(
                            text = "Odcinki trasy",
                            color = Color.White,
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(top = 4.dp),
                        )

                        trip.segmentDetails.forEachIndexed { index, segment ->
                            SegmentDetailsCard(
                                number = index + 1,
                                segment = segment,
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
        }

        if (trip != null) {
            mapBounds?.let { bounds ->
                val mapModifier =
                    if (isMapFullscreen) {
                        Modifier
                            .fillMaxSize()
                            .background(Color(0xFF202020))
                            .zIndex(2f)
                    } else {
                        Modifier
                            .offset {
                                IntOffset(
                                    x = bounds.left.roundToInt(),
                                    y = bounds.top.roundToInt(),
                                )
                            }.size(
                                width = with(density) { bounds.width.toDp() },
                                height = with(density) { bounds.height.toDp() },
                            ).clip(RoundedCornerShape(10.dp))
                            .zIndex(2f)
                    }

                TripMap(
                    modifier = mapModifier.testTag("trip_details_map"),
                    isFullscreen = isMapFullscreen,
                    onFullscreenChange = { isMapFullscreen = it },
                    polylines =
                        tripSegmentsToMapLines(
                            segments = trip.draft.segments,
                            savedRouteSegments = state.routeSegments,
                        ),
                    markers = tripSegmentsToMapMarkers(trip.draft.segments),
                    allowRoadSelection = false,
                )
            }
            if (!isMapFullscreen) {
                Header(
                    title = "Map",
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(3f),
                    onSettingsClick = onSettingsClick,
                    onLogoutClick = onLogoutClick,
                )

                Row(
                    modifier =
                        Modifier
                            .align(Alignment.TopCenter)
                            .zIndex(3f)
                            .padding(top = 64.dp)
                            .fillMaxWidth()
                            .background(BackgroundDark)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = trip?.draft?.title ?: "Szczegóły podróży",
                        color = TextGray,
                        fontSize = 26.sp,
                        modifier = Modifier.weight(1f),
                    )

                    Surface(
                        modifier =
                            Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .testTag("trip_details_back_button"),
                        onClick = onBackClick,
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
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    value: String,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceGray)
                .padding(14.dp),
    ) {
        Text(
            text = title,
            color = TextGray,
            fontSize = 14.sp,
        )
        Text(
            text = value,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun SegmentDetailsCard(
    number: Int,
    segment: TripSegmentDetails,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceGray)
                .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "Odcinek $number",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
        )

        Text(
            text = "${segment.originName} → ${segment.destinationName}",
            color = Color.White,
            fontSize = 16.sp,
        )

        Text(
            text = "Transport: ${segment.transportType.label}",
            color = TextGray,
        )

        Text(
            text = "Dystans: ${formatDistance(segment.distanceKm)}",
            color = TextGray,
        )

        if (segment.isFallbackRoute && segment.transportType == TripTransportType.CAR) {
            Text(
                text = "Trasa przybliżona, nie udało się wyznaczyć drogi",
                color = TextGray,
                fontSize = 13.sp,
            )
        }

        if (segment.isFallbackRoute) {
            Text(
                text = "Dystans orientacyjny",
                color = TextGray,
                fontSize = 13.sp,
            )
        }
    }
}

private fun formatDistance(distanceKm: Double): String = String.format(Locale.forLanguageTag("pl-PL"), "%.2f km", distanceKm)

private fun formatDate(millis: Long): String {
    val formatter =
        SimpleDateFormat("dd.MM.yy", Locale.forLanguageTag("pl-PL")).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    return formatter.format(Date(millis))
}
