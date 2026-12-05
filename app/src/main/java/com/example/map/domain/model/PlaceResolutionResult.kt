package com.example.map.domain.model

sealed interface PlaceResolutionResult {
    data class Success(val place: PlaceOption) : PlaceResolutionResult
    data class Failure(val error: PlaceSearchError) : PlaceResolutionResult
}
