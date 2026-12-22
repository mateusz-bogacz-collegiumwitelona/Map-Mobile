package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class VisitedCountryResponse(
    val countryCode: String = "",
    val countryName: String = "",
)
