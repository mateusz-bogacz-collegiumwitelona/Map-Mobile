package com.example.map.domain.model.trip

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint

data class TripRoute(
    val tripId: String,
    val segments: List<TripRouteSegment>,
)

data class TripRouteSegment(
    val segmentId: String,
    val orderIndex: Int,
    val transportType: TripTransportType,
    val distanceKm: Double,
    val isFallbackRoute: Boolean,
    val originName: String,
    val destinationName: String,
    val coordinates: List<GeoPoint>,
)
