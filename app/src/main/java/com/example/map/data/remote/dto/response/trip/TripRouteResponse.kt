package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripRouteResponse(
    val tripId: String,
    val title: String,
    val startDate: String,
    val endDate: String? = null,
    val segments: List<TripRouteSegmentResponse> = emptyList()
)
