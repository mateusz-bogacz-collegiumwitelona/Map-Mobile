package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripPageResponse(
    val items: List<TripSummaryResponse> = emptyList(),
)
