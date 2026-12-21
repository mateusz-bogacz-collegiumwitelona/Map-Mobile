package com.example.map.domain.model.user

import com.example.map.domain.model.trip.VisitedCountrySummary

sealed interface PublicCountriesResult {
    data class Success(
        val countries: List<VisitedCountrySummary>,
    ) : PublicCountriesResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicCountriesResult
}
