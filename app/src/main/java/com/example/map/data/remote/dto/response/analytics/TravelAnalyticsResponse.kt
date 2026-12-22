package com.example.map.data.remote.dto.response.analytics

import kotlinx.serialization.Serializable

@Serializable
data class TravelAnalyticsResponse(
    val completedTrips: Int = 0,
    val totalDistanceKm: Double = 0.0,
    val distanceByTransport: TransportDistanceResponse = TransportDistanceResponse(),
    val uniquePlacesCount: Int = 0,
    val visitedCountriesCount: Int = 0,
)
