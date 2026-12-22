package com.example.map.domain.model.user

import com.example.map.domain.model.trip.TripDetails

sealed interface PublicTripDetailsResult {
    data class Success(
        val trip: TripDetails,
    ) : PublicTripDetailsResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicTripDetailsResult
}
