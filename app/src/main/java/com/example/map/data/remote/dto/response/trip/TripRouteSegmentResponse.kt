package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripRouteSegmentResponse(
    val orderIndex: Int = 0,
    val transportType: String = "",
    val distanceKm: Double = 0.0,
    val isFallbackRoute: Boolean = false,
    val originName: String = "",
    val destinationName: String = ""
)
