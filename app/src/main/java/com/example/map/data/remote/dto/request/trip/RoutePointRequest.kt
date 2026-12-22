package com.example.map.data.remote.dto.request.trip

import kotlinx.serialization.Serializable

@Serializable
data class RoutePointRequest(
    val latitude: Double,
    val longitude: Double,
)
