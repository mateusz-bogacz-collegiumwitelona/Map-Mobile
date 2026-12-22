package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.trip.PhotonFeatureDto
import com.example.map.data.remote.dto.response.trip.PhotonPropertiesDto
import com.example.map.data.remote.dto.response.trip.PhotonSearchResponseDto
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.validation.PlaceValidation

object PhotonMapper {
    private const val MIN_COORDINATES = 2

    fun toPlaceOptions(response: PhotonSearchResponseDto?): List<PlaceOption> =
        response
            ?.features
            .orEmpty()
            .mapNotNull { it.toPlaceOption() }
            .distinctBy { it.id }

    private fun PhotonFeatureDto.toPlaceOption(): PlaceOption? {
        val properties = properties ?: return null
        val coordinates = geometry?.coordinates ?: return null

        if (coordinates.size < MIN_COORDINATES) return null

        val longitude = coordinates[0]
        val latitude = coordinates[1]

        if (
            !PlaceValidation.isValidLatitude(latitude) ||
            !PlaceValidation.isValidLongitude(longitude)
        ) {
            return null
        }

        val name = properties.name?.trim()?.takeIf { it.isNotEmpty() } ?: return null
        val countryCode =
            PlaceValidation.normalizeCountryCode(properties.countryCode) ?: return null
        val id = properties.buildId() ?: return null

        return PlaceOption(
            id = id,
            name = name,
            countryName = properties.country?.trim().orEmpty(),
            countryCode = countryCode,
            latitude = latitude,
            longitude = longitude,
        )
    }

    private fun PhotonPropertiesDto.buildId(): String? {
        val osmId = osmId ?: return null
        val osmType = osmType?.trim()?.takeIf { it.isNotEmpty() } ?: return null

        return "$osmType:$osmId"
    }
}
