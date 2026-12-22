package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class PhotonFeatureDto(
    val properties: PhotonPropertiesDto? = null,
    val geometry: PhotonGeometryDto? = null,
)
