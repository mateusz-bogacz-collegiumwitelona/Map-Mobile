package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripRouteResponse(
    val tripId: String,
    val title: String,
    val startDate: String,
    val endDate: String? = null,
    val segments: List<TripRouteSegmentResponse> = emptyList(),
)

@Serializable
data class TripRouteSegmentResponse(
    val segmentId: String,
    val orderIndex: Int,
    val transportType: String,
    val distanceKm: Double,
    val isFallbackRoute: Boolean,
    val originName: String,
    val destinationName: String,
    val coordinates: List<TripRouteCoordinateResponse> = emptyList(),
)

@Serializable
data class TripRouteCoordinateResponse(
    val latitude: Double,
    val longitude: Double,
)
