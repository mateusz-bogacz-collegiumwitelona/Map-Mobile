package com.example.map.domain.repository

import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripDetailsResult
import com.example.map.domain.model.user.PublicTripsResult

interface PublicProfileRepository {
    suspend fun getProfile(userId: String): PublicProfileResult

    suspend fun getTripDetails(tripId: String): PublicTripDetailsResult

    suspend fun getTrips(
        userId: String,
        year: Int? = null,
    ): PublicTripsResult

    suspend fun getVisitedCountries(userId: String): PublicCountriesResult
}
