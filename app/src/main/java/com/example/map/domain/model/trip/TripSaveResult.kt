package com.example.map.domain.model.trip

enum class TripSaveError {
    INVALID_WAYPOINTS,
    INVALID_DATA,
    UNAUTHORIZED,
    RATE_LIMITED,
    TIMEOUT,
    NETWORK,
    UNKNOWN,
}

sealed interface TripSaveResult {
    data object Success : TripSaveResult

    data class Failure(
        val error: TripSaveError,
    ) : TripSaveResult
}
