package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TravelMapTripResponse(
    val tripId: String,
    val title: String = "",
    val startDate: String,
    val endDate: String? = null,
    val totalDistanceKm: Double = 0.0,
    val segments: List<TravelMapSegmentResponse> = emptyList(),
)
