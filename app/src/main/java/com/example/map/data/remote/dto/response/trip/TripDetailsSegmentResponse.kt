package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripDetailsSegmentResponse(
    val orderIndex: Int,
    val segmentId: String? = null,
    val transportType: String,
    val distanceKm: Double = 0.0,
    val isFallbackRoute: Boolean = false,
    val origin: TripPointResponse,
    val destination: TripPointResponse,
    val waypoints: List<TripRouteCoordinateResponse> = emptyList(),
)
