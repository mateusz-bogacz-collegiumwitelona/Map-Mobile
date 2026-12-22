package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripPointResponse(
    val placeId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
)
