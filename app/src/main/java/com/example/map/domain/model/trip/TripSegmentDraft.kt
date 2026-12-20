package com.example.map.domain.model.trip

import com.example.map.domain.model.TripTransportType

data class TripSegmentDraft(
    val id: Long,
    val serverSegmentId: String? = null,
    val origin: PlaceOption? = null,
    val destination: PlaceOption? = null,
    val transportType: TripTransportType = TripTransportType.CAR,
    val waypoints: List<TripWaypoint> = emptyList(),
) {
    val allowsWaypoints: Boolean
        get() = transportType == TripTransportType.CAR

    val canAddWaypoint: Boolean
        get() = allowsWaypoints && waypoints.size < MAX_WAYPOINTS

    companion object {
        const val MAX_WAYPOINTS = 10
    }
}
