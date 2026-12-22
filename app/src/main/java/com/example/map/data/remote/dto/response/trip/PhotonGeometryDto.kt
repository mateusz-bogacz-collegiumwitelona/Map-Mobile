package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class PhotonGeometryDto(
    val coordinates: List<Double> = emptyList(),
)
