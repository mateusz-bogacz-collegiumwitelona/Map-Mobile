package com.example.map.domain.model.travelmap

data class TravelMapTrip(
    val tripId: String,
    val title: String,
    val startDate: String,
    val endDate: String?,
    val totalDistanceKm: Double,
    val segments: List<TravelMapSegment>,
)
