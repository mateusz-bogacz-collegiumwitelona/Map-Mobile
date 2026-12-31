package com.example.map.data.remote.dto.response.trip

import kotlinx.serialization.Serializable

@Serializable
data class TravelMapResponse(
    val visitedCountries: List<TravelMapCountryResponse> = emptyList(),
    val trips: List<TravelMapTripResponse> = emptyList(),
)
