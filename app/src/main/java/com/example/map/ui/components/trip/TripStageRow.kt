package com.example.map.ui.components.trip

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.ui.components.transport.TransportIconBadge
import com.example.map.ui.components.transport.style
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray

@Composable
fun TripStageRow(
    number: Int,
    segment: TripSegmentDetails,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    isCompact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val shape = RoundedCornerShape(10.dp)

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(shape)
                .background(SurfaceGray)
                .then(
                    if (isSelected) {
                        Modifier.border(2.dp, segment.transportType.style.color, shape)
                    } else {
                        Modifier
                    },
                ).then(
                    if (onClick != null) {
                        Modifier.selectable(selected = isSelected, onClick = onClick)
                    } else {
                        Modifier
                    },
                ).padding(if (isCompact) 12.dp else 14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TransportIconBadge(
            transportType = segment.transportType,
            contentDescription = null,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${segment.originName} → ${segment.destinationName}",
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
            )
            Text(
                text = "Odcinek $number · ${segment.transportType.label} · ${formatTripDistance(segment.distanceKm)}",
                color = TextGray,
                fontSize = 14.sp,
            )
            if (segment.isFallbackRoute && segment.transportType == TripTransportType.CAR) {
                Text(
                    text = if (isCompact) "Trasa przybliżona" else "Trasa przybliżona, nie udało się wyznaczyć drogi",
                    color = TextGray,
                    fontSize = 13.sp,
                )
            }
            if (segment.isFallbackRoute && !isCompact) {
                Text(
                    text = "Dystans orientacyjny",
                    color = TextGray,
                    fontSize = 13.sp,
                )
            }
        }
    }
}
