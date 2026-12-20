package com.example.map.data.remote.dto.request.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripSegmentRequest(
    val origin: TripPointRequest,
    val destination: TripPointRequest,
    val transportType: String,
    val waypoints: List<RoutePointRequest>? = null,
)
