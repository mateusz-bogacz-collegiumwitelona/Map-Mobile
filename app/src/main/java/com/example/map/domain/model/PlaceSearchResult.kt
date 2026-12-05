package com.example.map.domain.model

sealed interface PlaceSearchResult {
    data class Success(val places: List<PlaceOption>) : PlaceSearchResult
    data object Empty : PlaceSearchResult
    data class Failure(val error: PlaceSearchError) : PlaceSearchResult
}
