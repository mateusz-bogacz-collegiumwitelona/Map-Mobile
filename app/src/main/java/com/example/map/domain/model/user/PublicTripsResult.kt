package com.example.map.domain.model.user

import com.example.map.domain.model.trip.PublicTrip

sealed interface PublicTripsResult {
    data class Success(
        val trips: List<PublicTrip>,
    ) : PublicTripsResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicTripsResult
}
