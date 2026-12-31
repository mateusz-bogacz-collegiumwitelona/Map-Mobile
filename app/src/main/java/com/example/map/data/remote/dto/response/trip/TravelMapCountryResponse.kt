package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TravelMapCountryResponse(
    val isoCode: String,
    val tripCount: Int = 0,
    val firstVisitedAt: String? = null,
    val lastVisitedAt: String? = null,
)
