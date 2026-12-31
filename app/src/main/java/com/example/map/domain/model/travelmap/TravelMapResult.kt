package com.example.map.domain.model.travelmap

sealed interface TravelMapResult {
    data class Success(
        val travelMap: TravelMap,
    ) : TravelMapResult

    data class Failure(
        val error: TravelMapError,
        val message: String? = null,
    ) : TravelMapResult
}
