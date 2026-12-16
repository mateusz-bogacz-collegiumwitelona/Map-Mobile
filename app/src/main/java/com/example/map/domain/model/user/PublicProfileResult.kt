package com.example.map.domain.model.user

import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.VisitedCountrySummary

enum class PublicProfileError {
    UNAVAILABLE,
    UNAUTHORIZED,
    RATE_LIMITED,
    NETWORK,
    UNKNOWN,
}

sealed interface PublicProfileResult {
    data class Success(
        val profile: PublicUserProfile,
    ) : PublicProfileResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicProfileResult
}

sealed interface PublicTripsResult {
    data class Success(
        val trips: List<PublicTrip>,
    ) : PublicTripsResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicTripsResult
}

sealed interface PublicCountriesResult {
    data class Success(
        val countries: List<VisitedCountrySummary>,
    ) : PublicCountriesResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicCountriesResult
}
