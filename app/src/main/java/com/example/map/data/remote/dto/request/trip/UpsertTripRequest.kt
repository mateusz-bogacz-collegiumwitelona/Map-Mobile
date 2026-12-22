package com.example.map.data.remote.dto.request.trip

import kotlinx.serialization.Serializable

@Serializable
data class UpsertTripRequest(
    val title: String,
    val description: String?,
    val startDate: String,
    val endDate: String?,
    val segments: List<TripSegmentRequest>,
)
