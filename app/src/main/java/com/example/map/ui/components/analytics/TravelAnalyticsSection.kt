package com.example.map.ui.components.analytics

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Train
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsError
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.ErrorRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.analytics.TravelAnalyticsUiState

@Composable
fun TravelAnalyticsSection(
    uiState: TravelAnalyticsUiState,
    onYearSelected: (Int?) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onRetryYears: () -> Unit = {},
    isReadOnly: Boolean = false,
) {
    val analytics = uiState.analytics

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceGray)
                .padding(16.dp)
                .testTag("travel_analytics_section"),
    ) {
        Text(
            text = "Statystyki podróży",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )

        if (uiState.availableYears.isNotEmpty()) {
            Spacer(modifier = Modifier.height(10.dp))
            TimelineSelector(
                selectedYear = uiState.selectedYear,
                availableYears = uiState.availableYears,
                onYearSelected = onYearSelected,
            )
        }

        if (uiState.yearsError != null) {
            Spacer(modifier = Modifier.height(10.dp))
            YearsErrorBanner(
                error = uiState.yearsError,
                backendMessage = uiState.yearsErrorMessage,
                onRetry = onRetryYears,
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        when {
            uiState.isLoading -> {
                AnalyticsLoadingSkeleton()
            }

            uiState.error != null -> {
                AnalyticsErrorBanner(
                    error = uiState.error,
                    backendMessage = uiState.errorMessage,
                    onRetry = onRetry,
                )
            }

            analytics == null || !analytics.hasData -> {
                AnalyticsEmptyState(
                    isReadOnly = isReadOnly,
                    selectedYear = uiState.selectedYear,
                )
            }

            else -> {
                Crossfade(
                    targetState = analytics,
                    animationSpec = tween(durationMillis = 220),
                    label = "analytics_data",
                ) { data ->
                    AnalyticsDataContent(analytics = data)
                }
            }
        }
    }
}

@Composable
private fun TimelineSelector(
    selectedYear: Int?,
    availableYears: List<Int>,
    onYearSelected: (Int?) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "Okres",
            color = TextGray,
            fontSize = 12.sp,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .testTag("analytics_timeline"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScopeChip(
                label = "Wszystkie lata",
                selected = selectedYear == null,
                onClick = { onYearSelected(null) },
                modifier = Modifier.testTag("analytics_scope_all"),
            )
            availableYears.forEach { year ->
                ScopeChip(
                    label = year.toString(),
                    selected = selectedYear == year,
                    onClick = { onYearSelected(year) },
                    modifier = Modifier.testTag("analytics_scope_$year"),
                )
            }
        }
    }
}

@Composable
private fun ScopeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)

    Box(
        modifier =
            modifier
                .clip(shape)
                .background(if (selected) ButtonLight else BackgroundDark)
                .selectable(
                    selected = selected,
                    onClick = onClick,
                    role = Role.RadioButton,
                ).padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (selected) BackgroundDark else TextGray,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
        )
    }
}

@Composable
private fun AnalyticsLoadingSkeleton() {
    val transition = rememberInfiniteTransition(label = "analytics_skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.75f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 700),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "analytics_skeleton_alpha",
    )

    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("analytics_loading"),
    ) {
        repeat(2) { rowIndex ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                repeat(2) { columnIndex ->
                    SkeletonBox(
                        modifier =
                            Modifier
                                .weight(1f)
                                .height(84.dp),
                        alpha = alpha,
                        tag = "analytics_skeleton_metric_${rowIndex * 2 + columnIndex}",
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        Spacer(modifier = Modifier.height(4.dp))

        repeat(4) { index ->
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkeletonBox(
                    modifier = Modifier.size(18.dp),
                    alpha = alpha,
                    tag = "analytics_skeleton_icon_$index",
                    shape = RoundedCornerShape(9.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                SkeletonBox(
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(12.dp),
                    alpha = alpha,
                    tag = "analytics_skeleton_bar_$index",
                )
            }
        }
    }
}

@Composable
private fun SkeletonBox(
    modifier: Modifier,
    alpha: Float,
    tag: String? = null,
    shape: RoundedCornerShape = RoundedCornerShape(8.dp),
) {
    Box(
        modifier =
            modifier
                .clip(shape)
                .background(BackgroundDark.copy(alpha = alpha))
                .then(if (tag != null) Modifier.testTag(tag) else Modifier),
    )
}

@Composable
private fun AnalyticsErrorBanner(
    error: TravelAnalyticsError,
    backendMessage: String?,
    onRetry: () -> Unit,
) {
    ErrorBanner(
        message = analyticsErrorMessage(error, backendMessage, "Nie udało się pobrać statystyk."),
        onRetry = onRetry,
        bannerTag = "analytics_error_banner",
        retryTag = "analytics_retry",
    )
}

@Composable
private fun YearsErrorBanner(
    error: TravelAnalyticsError,
    backendMessage: String?,
    onRetry: () -> Unit,
) {
    ErrorBanner(
        message = analyticsYearsErrorMessage(error, backendMessage),
        onRetry = onRetry,
        bannerTag = "analytics_years_error_banner",
        retryTag = "analytics_years_retry",
    )
}

@Composable
private fun ErrorBanner(
    message: String,
    onRetry: () -> Unit,
    bannerTag: String,
    retryTag: String,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(BackgroundDark)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag(bannerTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = message,
            color = ErrorRed,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(8.dp))
        TextButton(
            onClick = onRetry,
            modifier = Modifier.testTag(retryTag),
        ) {
            Text(text = "Ponów", color = ButtonLight)
        }
    }
}

private fun analyticsErrorMessage(
    error: TravelAnalyticsError,
    backendMessage: String?,
    fallback: String,
): String =
    when (error) {
        TravelAnalyticsError.NETWORK -> "Brak połączenia z internetem."
        TravelAnalyticsError.UNAUTHORIZED -> "Sesja wygasła. Zaloguj się ponownie."
        TravelAnalyticsError.NOT_FOUND -> "Statystyki są niedostępne dla tego profilu."
        TravelAnalyticsError.RATE_LIMITED -> "Zbyt wiele żądań. Odczekaj chwilę."
        TravelAnalyticsError.UNKNOWN -> backendMessage?.takeIf { it.isNotBlank() } ?: fallback
    }

private fun analyticsYearsErrorMessage(
    error: TravelAnalyticsError,
    backendMessage: String?,
): String =
    when (error) {
        TravelAnalyticsError.NETWORK -> "Brak połączenia z internetem. Nie udało się pobrać lat."
        TravelAnalyticsError.UNAUTHORIZED -> "Sesja wygasła. Zaloguj się ponownie."
        TravelAnalyticsError.NOT_FOUND -> "Nie udało się pobrać lat dla tego profilu."
        TravelAnalyticsError.RATE_LIMITED -> "Zbyt wiele żądań. Odczekaj chwilę."
        TravelAnalyticsError.UNKNOWN ->
            "Nie udało się pobrać lat." +
                (backendMessage?.takeIf { it.isNotBlank() }?.let { " $it" } ?: "")
    }

@Composable
private fun AnalyticsEmptyState(
    isReadOnly: Boolean,
    selectedYear: Int?,
) {
    val message =
        when {
            selectedYear != null -> "Brak podróży w wybranym roku ($selectedYear)."
            isReadOnly -> "Ten użytkownik nie ma jeszcze żadnych podróży."
            else -> "Nie masz jeszcze żadnych podróży. Dodaj pierwszą podróż, aby zobaczyć statystyki."
        }

    Text(
        text = message,
        color = TextGray,
        fontSize = 13.sp,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .testTag("analytics_empty"),
    )
}

@Composable
private fun AnalyticsDataContent(analytics: TravelAnalytics) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("analytics_data"),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricTile(
                label = "Ukończone podróże",
                value = analytics.totalTrips.toString(),
                valueTag = "analytics_total_trips_value",
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
            MetricTile(
                label = "Dystans",
                value = formatDistanceKm(analytics.totalDistanceKm),
                valueTag = "analytics_total_distance_value",
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            MetricTile(
                label = "Odwiedzone kraje",
                value = analytics.visitedCountriesCount.toString(),
                valueTag = "analytics_visited_countries_value",
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
            MetricTile(
                label = "Unikalne miejsca",
                value = analytics.uniquePlacesCount.toString(),
                valueTag = "analytics_unique_places_value",
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Podział według transportu",
            color = TextGray,
            fontSize = 12.sp,
        )

        Spacer(modifier = Modifier.height(10.dp))

        TransportBreakdown(distances = analytics.transportDistances)
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    valueTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .background(BackgroundDark)
                .padding(12.dp),
    ) {
        Text(
            text = value,
            color = ButtonLight,
            fontSize = 18.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.testTag(valueTag),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            color = TextGray,
            fontSize = 12.sp,
            lineHeight = 15.sp,
        )
    }
}

@Composable
private fun TransportBreakdown(distances: TransportDistances) {
    val rows =
        listOf(
            TransportRow(
                key = "car",
                label = "Samochód",
                icon = Icons.Default.DirectionsCar,
                distanceKm = distances.carKm,
            ),
            TransportRow(
                key = "plane",
                label = "Samolot",
                icon = Icons.Default.Flight,
                distanceKm = distances.planeKm,
            ),
            TransportRow(
                key = "train",
                label = "Pociąg",
                icon = Icons.Default.Train,
                distanceKm = distances.trainKm,
            ),
            TransportRow(
                key = "other",
                label = "Inny",
                icon = Icons.Default.Commute,
                distanceKm = distances.otherKm,
            ),
        )
    val totalKm = distances.totalKm

    Column(modifier = Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, row ->
            TransportBreakdownRow(
                row = row,
                totalKm = totalKm,
            )
            if (index != rows.lastIndex) {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

private data class TransportRow(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val distanceKm: Double,
)

@Composable
private fun TransportBreakdownRow(
    row: TransportRow,
    totalKm: Double,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .testTag("analytics_transport_${row.key}"),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = row.icon,
                contentDescription = row.label,
                tint = ButtonLight,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = row.label,
                color = Color.White,
                fontSize = 13.sp,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = formatDistanceKm(row.distanceKm),
                color = TextGray,
                fontSize = 13.sp,
                modifier = Modifier.testTag("analytics_distance_${row.key}"),
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        TransportBar(
            progress = transportShare(row.distanceKm, totalKm),
            tag = "analytics_bar_${row.key}",
        )
    }
}

@Composable
private fun TransportBar(
    progress: Float,
    tag: String,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "analytics_bar_$tag",
    )

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(BackgroundDark),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth(animatedProgress)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(3.dp))
                    .background(ButtonLight)
                    .testTag(tag),
        )
    }
}
