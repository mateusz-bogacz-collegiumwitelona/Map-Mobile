package com.example.map.ui.components.timeline

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.TextGray

@Composable
fun TimelineSelector(
    selectedYear: Int?,
    availableYears: List<Int>,
    onYearSelected: (Int?) -> Unit,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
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
                    .testTag("${testTagPrefix}_timeline"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ScopeChip(
                label = "Wszystkie lata",
                selected = selectedYear == null,
                onClick = { onYearSelected(null) },
                modifier = Modifier.testTag("${testTagPrefix}_scope_all"),
            )
            availableYears.forEach { year ->
                ScopeChip(
                    label = year.toString(),
                    selected = selectedYear == year,
                    onClick = { onYearSelected(year) },
                    modifier = Modifier.testTag("${testTagPrefix}_scope_$year"),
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
