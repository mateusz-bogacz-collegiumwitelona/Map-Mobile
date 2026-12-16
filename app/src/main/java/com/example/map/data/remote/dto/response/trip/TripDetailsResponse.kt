package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TripDetailsResponse(
    val id: String,
    val title: String,
    val description: String? = null,
    val startDate: String,
    val endDate: String? = null,
    val segments: List<TripDetailsSegmentResponse> = emptyList(),
)
