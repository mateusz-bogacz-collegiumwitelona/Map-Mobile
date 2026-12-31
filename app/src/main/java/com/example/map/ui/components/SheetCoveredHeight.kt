package com.example.map.ui.components

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalWindowInfo
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheetCoveredHeight(
    sheetState: SheetState,
    onCoveredHeightChange: (Int) -> Unit,
) {
    val windowHeight = LocalWindowInfo.current.containerSize.height
    val currentOnCoveredHeightChange by rememberUpdatedState(onCoveredHeightChange)

    LaunchedEffect(sheetState, windowHeight) {
        snapshotFlow {
            val isSettled = sheetState.isVisible && sheetState.currentValue == sheetState.targetValue
            val sheetTop = runCatching { sheetState.requireOffset() }.getOrNull()
            if (isSettled && sheetTop != null) (windowHeight - sheetTop).roundToInt().coerceAtLeast(0) else null
        }.filterNotNull()
            .distinctUntilChanged()
            .collect { currentOnCoveredHeightChange(it) }
    }
}
