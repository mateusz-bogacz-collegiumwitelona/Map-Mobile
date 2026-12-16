package com.example.map.testing

import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.model.user.PublicUserProfile
import com.example.map.domain.repository.PublicProfileRepository

class FakePublicProfileRepository(
    var profileResult: PublicProfileResult =
        PublicProfileResult.Success(
            PublicUserProfile(
                id = "user-1",
                firstName = "Jan",
                lastName = "Kowalski",
                bio = null,
                isPublic = true,
            ),
        ),
    var tripsResult: PublicTripsResult = PublicTripsResult.Success(emptyList()),
    var countriesResult: PublicCountriesResult = PublicCountriesResult.Success(emptyList()),
) : PublicProfileRepository {
    val profileCalls = mutableListOf<String>()
    val tripsCalls = mutableListOf<String>()

    override suspend fun getProfile(userId: String): PublicProfileResult {
        profileCalls += userId
        return profileResult
    }

    override suspend fun getTrips(userId: String): PublicTripsResult {
        tripsCalls += userId
        return tripsResult
    }

    override suspend fun getVisitedCountries(userId: String): PublicCountriesResult = countriesResult
}
