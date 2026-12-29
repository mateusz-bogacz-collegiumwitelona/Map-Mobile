package com.example.map.ui.components.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.trip.TripDetails
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.TextGray
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.roundToInt

private const val HEADER_ITEM_COUNT = 1

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripRouteSheet(
    trip: TripDetails,
    selectedStageIndex: Int,
    onStageClick: (Int) -> Unit,
    onDismiss: () -> Unit,
    onCoveredHeightChange: (Int) -> Unit = {},
) {
    val listState = rememberLazyListState()
    val sheetState = rememberModalBottomSheetState()
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val currentOnCoveredHeightChange by rememberUpdatedState(onCoveredHeightChange)

    LaunchedEffect(selectedStageIndex) {
        val selectedItem = HEADER_ITEM_COUNT + selectedStageIndex
        if (listState.layoutInfo.visibleItemsInfo.none { it.index == selectedItem }) {
            listState.animateScrollToItem(selectedItem)
        }
    }

    LaunchedEffect(sheetState, windowHeight) {
        snapshotFlow {
            val isSettled = sheetState.isVisible && sheetState.currentValue == sheetState.targetValue
            val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
            if (isSettled && sheetTop != null) (windowHeight - sheetTop).roundToInt().coerceAtLeast(0) else null
        }.filterNotNull()
            .distinctUntilChanged()
            .collect { currentOnCoveredHeightChange(it) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = BackgroundDark,
        scrimColor = Color.Transparent,
        modifier = Modifier.testTag("trip_route_sheet"),
    ) {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                Column(modifier = Modifier.padding(bottom = 8.dp)) {
                    Text(
                        text = trip.draft.title,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text =
                            formatTripDateRange(trip.draft.startDateMillis, trip.draft.endDateMillis) +
                                " · " +
                                formatTripDistance(trip.segmentDetails.sumOf { it.distanceKm }),
                        color = TextGray,
                        fontSize = 15.sp,
                    )
                }
            }

            itemsIndexed(trip.segmentDetails) { index, segment ->
                TripStageRow(
                    number = index + 1,
                    segment = segment,
                    isSelected = index == selectedStageIndex,
                    isCompact = true,
                    onClick = { onStageClick(index) },
                    modifier = Modifier.testTag("trip_route_sheet_stage_$index"),
                )
            }
        }
    }
}
