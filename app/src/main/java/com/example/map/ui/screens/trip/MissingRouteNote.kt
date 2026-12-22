package com.example.map.ui.screens.trip

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.sp
import com.example.map.ui.theme.TextGray

@Composable
internal fun MissingRouteNote(modifier: Modifier = Modifier) {
    Text(
        text = "Nie udało się pobrać dokładnej drogi, linia na mapie jest przybliżona.",
        color = TextGray,
        fontSize = 13.sp,
        modifier = modifier.testTag("trip_missing_route_note"),
    )
}
