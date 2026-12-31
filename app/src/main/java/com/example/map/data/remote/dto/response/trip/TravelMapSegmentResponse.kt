package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TravelMapSegmentResponse(
    val segmentId: String,
    val orderIndex: Int,
    val transportType: String,
    val isFallbackRoute: Boolean = false,
    val encodedPolyline: String = "",
)
