package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class PhotonSearchResponseDto(
    val features: List<PhotonFeatureDto> = emptyList(),
)
