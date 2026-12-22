package com.example.map.ui.screens.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.TextGray
import sh.calvin.reorderable.ReorderableColumn

@Composable
internal fun TripWaypointsSection(
    segment: TripSegmentDraft,
    onAddWaypoint: () -> Unit,
    onRemoveWaypoint: (Long) -> Unit,
    onMoveWaypoint: (Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        ReorderableColumn(
            modifier = Modifier.fillMaxWidth(),
            list = segment.waypoints,
            onSettle = onMoveWaypoint,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) { index, waypoint, isDragging ->
            key(waypoint.id) {
                ReorderableItem {
                    WaypointRow(
                        name = waypoint.name ?: "Przystanek ${index + 1}",
                        isDragging = isDragging,
                        onRemove = { onRemoveWaypoint(waypoint.id) },
                        dragHandleModifier =
                            Modifier
                                .longPressDraggableHandle()
                                .testTag("trip_waypoint_drag_handle_${segment.id}_${waypoint.id}"),
                        removeButtonModifier =
                            Modifier.testTag("trip_remove_waypoint_${segment.id}_${waypoint.id}"),
                    )
                }
            }
        }

        if (segment.canAddWaypoint) {
            AddWaypointButton(
                count = segment.waypoints.size,
                onClick = onAddWaypoint,
                modifier = Modifier.testTag("trip_add_waypoint_${segment.id}"),
            )
        } else {
            Text(
                text = "Osiągnięto limit ${TripSegmentDraft.MAX_WAYPOINTS} przystanków.",
                color = TextGray,
                fontSize = 14.sp,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, bottom = 12.dp),
            )
        }
    }
}

@Composable
private fun WaypointRow(
    name: String,
    isDragging: Boolean,
    onRemove: () -> Unit,
    dragHandleModifier: Modifier,
    removeButtonModifier: Modifier,
) {
    Surface(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp),
        color = BackgroundDark,
        shape = RoundedCornerShape(8.dp),
        shadowElevation = if (isDragging) 8.dp else 0.dp,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.DragHandle,
                contentDescription = "Zmień kolejność: $name",
                tint = TextGray,
                modifier =
                    dragHandleModifier
                        .size(44.dp)
                        .padding(11.dp),
            )
            Text(
                text = name,
                color = Color.White,
                fontSize = 16.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            IconButton(
                onClick = onRemove,
                modifier = removeButtonModifier.size(44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Usuń przystanek: $name",
                    tint = TextGray,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
private fun AddWaypointButton(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        colors = ButtonDefaults.textButtonColors(contentColor = Color.White),
        shape = RoundedCornerShape(8.dp),
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text("Dodaj przystanek")
        Spacer(Modifier.weight(1f))
        if (count > 0) {
            Text(
                text = "$count / ${TripSegmentDraft.MAX_WAYPOINTS}",
                color = TextGray,
            )
        }
    }
}
