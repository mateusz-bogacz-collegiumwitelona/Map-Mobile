package com.example.map.domain.session

import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripDetailsResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.repository.PublicProfileRepository

class PublicProfileSession(
    private val repository: PublicProfileRepository,
) {
    suspend fun getProfile(userId: String): PublicProfileResult = repository.getProfile(userId)

    suspend fun getTripDetails(tripId: String): PublicTripDetailsResult = repository.getTripDetails(tripId)

    suspend fun getTrips(
        userId: String,
        year: Int? = null,
    ): PublicTripsResult = repository.getTrips(userId, year)

    suspend fun getVisitedCountries(userId: String): PublicCountriesResult = repository.getVisitedCountries(userId)
}
