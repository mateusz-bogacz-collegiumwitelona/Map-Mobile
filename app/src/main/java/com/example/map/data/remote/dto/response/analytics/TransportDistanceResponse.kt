package com.example.map.data.remote.dto.response.analytics

import kotlinx.serialization.Serializable

@Serializable
data class TransportDistanceResponse(
    val carKm: Double = 0.0,
    val planeKm: Double = 0.0,
    val trainKm: Double = 0.0,
    val otherKm: Double = 0.0,
)
