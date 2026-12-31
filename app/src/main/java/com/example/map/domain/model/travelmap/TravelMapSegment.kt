package com.example.map.domain.model.travelmap

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint

data class TravelMapSegment(
    val segmentId: String,
    val orderIndex: Int,
    val transportType: TripTransportType,
    val isFallbackRoute: Boolean,
    val points: List<GeoPoint>,
)
