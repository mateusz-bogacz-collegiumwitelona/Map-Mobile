package com.example.map.domain.model.trip

sealed interface TownNameResult {
    data class Success(
        val name: String,
    ) : TownNameResult

    data object Empty : TownNameResult

    data object Failure : TownNameResult
}
