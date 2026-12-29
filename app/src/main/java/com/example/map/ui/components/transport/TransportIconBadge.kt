package com.example.map.ui.components.transport

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.map.domain.model.TripTransportType

@Composable
fun TransportIconBadge(
    transportType: TripTransportType,
    modifier: Modifier = Modifier,
    contentDescription: String? = transportType.label,
) {
    val style = transportType.style

    Box(
        modifier =
            modifier
                .clip(RoundedCornerShape(8.dp))
                .background(style.color)
                .padding(7.dp),
    ) {
        Icon(
            imageVector = style.icon,
            contentDescription = contentDescription,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}
