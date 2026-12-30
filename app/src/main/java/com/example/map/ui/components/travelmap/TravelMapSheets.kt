package com.example.map.ui.components.travelmap

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.travelmap.TravelMapCountry
import com.example.map.domain.model.travelmap.TravelMapTrip
import com.example.map.ui.components.ReportSheetCoveredHeight
import com.example.map.ui.components.transport.TransportIconBadge
import com.example.map.ui.components.trip.formatTripDistance
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.TextGray

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelMapTripSheet(
    trip: TravelMapTrip,
    onOpenTrip: () -> Unit,
    onDismiss: () -> Unit,
    onCoveredHeightChange: (Int) -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState()
    ReportSheetCoveredHeight(sheetState = sheetState, onCoveredHeightChange = onCoveredHeightChange)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BackgroundDark,
        scrimColor = Color.Transparent,
        modifier = Modifier.testTag("travel_map_trip_sheet"),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            SheetTitle(text = trip.title.ifBlank { "Podróż" })
            SheetSubtitle(
                text = formatTravelMapDateRange(trip.startDate, trip.endDate) + " · " + formatTripDistance(trip.totalDistanceKm),
            )

            if (trip.segments.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    trip.segments.forEach { segment -> TransportIconBadge(transportType = segment.transportType) }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onOpenTrip,
                colors = ButtonDefaults.buttonColors(containerColor = ButtonLight, contentColor = BackgroundDark),
                shape = RoundedCornerShape(10.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("travel_map_open_trip"),
            ) {
                Text(text = "Zobacz podróż", fontWeight = FontWeight.Medium)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TravelMapCountrySheet(
    country: TravelMapCountry,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = BackgroundDark,
        scrimColor = Color.Transparent,
        modifier = Modifier.testTag("travel_map_country_sheet"),
    ) {
        Column(modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
            SheetTitle(text = countryDisplayName(country.isoCode))
            SheetSubtitle(text = formatTripCount(country.tripCount))

            val firstVisit = country.firstVisitedAt
            val lastVisit = country.lastVisitedAt
            if (firstVisit != null && lastVisit != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Pierwsza wizyta: ${formatTravelMapDate(firstVisit)} · Ostatnia: ${formatTravelMapDate(lastVisit)}",
                    color = TextGray,
                    fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
private fun SheetTitle(text: String) {
    Text(text = text, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Medium)
}

@Composable
private fun SheetSubtitle(text: String) {
    Text(text = text, color = TextGray, fontSize = 15.sp)
}
