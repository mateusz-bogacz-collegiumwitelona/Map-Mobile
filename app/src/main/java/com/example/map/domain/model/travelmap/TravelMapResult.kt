package com.example.map.domain.model.travelmap

enum class TravelMapError {
    UNAUTHORIZED,
    NOT_FOUND,
    RATE_LIMITED,
    NETWORK,
    UNKNOWN,
}

sealed interface TravelMapResult {
    data class Success(
        val travelMap: TravelMap,
    ) : TravelMapResult

    data class Failure(
        val error: TravelMapError,
        val message: String? = null,
    ) : TravelMapResult
}
