package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TravelMapResponse(
    val visitedCountries: List<TravelMapCountryResponse> = emptyList(),
    val trips: List<TravelMapTripResponse> = emptyList(),
)

@Serializable
data class TravelMapCountryResponse(
    val isoCode: String,
    val tripCount: Int = 0,
    val firstVisitedAt: String? = null,
    val lastVisitedAt: String? = null,
)

@Serializable
data class TravelMapTripResponse(
    val tripId: String,
    val title: String = "",
    val startDate: String,
    val endDate: String? = null,
    val totalDistanceKm: Double = 0.0,
    val segments: List<TravelMapSegmentResponse> = emptyList(),
)

@Serializable
data class TravelMapSegmentResponse(
    val segmentId: String,
    val orderIndex: Int,
    val transportType: String,
    val isFallbackRoute: Boolean = false,
    val encodedPolyline: String = "",
)
