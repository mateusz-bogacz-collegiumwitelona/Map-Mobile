package com.example.map.data.remote.dto.request.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripPointRequest(
    val placeId: String,
)
