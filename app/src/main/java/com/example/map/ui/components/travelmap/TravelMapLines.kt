package com.example.map.ui.components.travelmap

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.map.domain.geo.GreatCircle
import com.example.map.domain.model.toTransportType
import com.example.map.domain.model.travelmap.TravelMapSegment
import com.example.map.domain.model.travelmap.TravelMapTrip
import com.example.map.domain.model.trip.TransportType
import com.example.map.ui.components.map.APPROXIMATE_ROUTE_LIGHTENING
import com.example.map.ui.components.map.TripMapPolyline
import com.example.map.ui.components.transport.style

internal const val TRAVEL_MAP_LINE_WIDTH = 5f
internal const val HIGHLIGHTED_TRAVEL_MAP_LINE_WIDTH = 8f

data class TravelMapLines(
    val lines: List<TripMapPolyline>,
    val tripIdByLineId: Map<String, String>,
)

fun travelMapLines(
    trips: List<TravelMapTrip>,
    highlightedTripId: String? = null,
): TravelMapLines {
    val tripIdByLineId = mutableMapOf<String, String>()
    val lines =
        trips
            .sortedBy { it.tripId == highlightedTripId }
            .flatMap { trip ->
                trip.segments.mapNotNull { segment ->
                    segment
                        .toLineOrNull(tripId = trip.tripId, isHighlighted = trip.tripId == highlightedTripId)
                        ?.also { tripIdByLineId[it.id] = trip.tripId }
                }
            }

    return TravelMapLines(lines = lines, tripIdByLineId = tripIdByLineId)
}

private fun TravelMapSegment.toLineOrNull(
    tripId: String,
    isHighlighted: Boolean,
): TripMapPolyline? {
    if (points.size < 2) return null

    val transportType = transportType.toTransportType()
    val style = transportType.style
    val isApproximate = transportType == TransportType.CAR && isFallbackRoute

    return TripMapPolyline(
        id = "travel-$tripId-$segmentId",
        points = if (transportType == TransportType.PLANE) GreatCircle.arc(points.first(), points.last()) else points,
        color = if (isApproximate) lerp(style.color, Color.White, APPROXIMATE_ROUTE_LIGHTENING) else style.color,
        width = if (isHighlighted) HIGHLIGHTED_TRAVEL_MAP_LINE_WIDTH else TRAVEL_MAP_LINE_WIDTH,
        pattern = style.linePattern,
        icon = style.icon,
    )
}
