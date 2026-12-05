package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PhotonSearchResponseDto(
    val features: List<PhotonFeatureDto> = emptyList()
)

@Serializable
data class PhotonFeatureDto(
    val properties: PhotonPropertiesDto? = null,
    val geometry: PhotonGeometryDto? = null
)

@Serializable
data class PhotonPropertiesDto(
    val name: String? = null,
    val country: String? = null,
    @SerialName("countrycode")
    val countryCode: String? = null,
    @SerialName("osm_id")
    val osmId: Long? = null,
    @SerialName("osm_type")
    val osmType: String? = null
)

@Serializable
data class PhotonGeometryDto(
    val coordinates: List<Double> = emptyList()
)
