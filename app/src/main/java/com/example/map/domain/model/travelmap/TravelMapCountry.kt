package com.example.map.domain.model.travelmap

data class TravelMapCountry(
    val isoCode: String,
    val tripCount: Int,
    val firstVisitedAt: String?,
    val lastVisitedAt: String?,
)
