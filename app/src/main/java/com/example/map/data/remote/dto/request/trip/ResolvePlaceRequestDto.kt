package com.example.map.data.remote.dto.request.trip

import kotlinx.serialization.Serializable

@Serializable
data class ResolvePlaceRequestDto(
    val osmId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String,
)
