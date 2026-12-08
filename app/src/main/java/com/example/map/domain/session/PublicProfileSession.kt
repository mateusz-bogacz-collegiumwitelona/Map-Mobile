package com.example.map.domain.session

import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.repository.PublicProfileRepository

class PublicProfileSession(
    private val repository: PublicProfileRepository
) {
    suspend fun getProfile(userId: String): PublicProfileResult =
        repository.getProfile(userId)

    suspend fun getTrips(userId: String): PublicTripsResult =
        repository.getTrips(userId)

    suspend fun getVisitedCountries(userId: String): PublicCountriesResult =
        repository.getVisitedCountries(userId)
}
