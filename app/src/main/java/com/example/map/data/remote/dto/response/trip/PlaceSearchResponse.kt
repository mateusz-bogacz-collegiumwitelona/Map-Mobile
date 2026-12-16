package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class PlaceSearchResponse(
    val id: String,
    val name: String,
    val countryName: String = "",
    val countryCode: String,
    val latitude: Double,
    val longitude: Double,
)
