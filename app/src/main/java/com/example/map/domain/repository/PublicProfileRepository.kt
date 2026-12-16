package com.example.map.domain.repository

import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult

interface PublicProfileRepository {
    suspend fun getProfile(userId: String): PublicProfileResult

    suspend fun getTrips(userId: String): PublicTripsResult

    suspend fun getVisitedCountries(userId: String): PublicCountriesResult
}
