package com.example.map.data.remote.dto

import kotlinx.serialization.Serializable

@Serializable
data class ResolvePlaceRequestDto(
    val osmId: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String
)

@Serializable
data class PlaceResponseDto(
    val id: String,
    val name: String,
    val countryName: String = "",
    val countryCode: String,
    val latitude: Double,
    val longitude: Double
)
