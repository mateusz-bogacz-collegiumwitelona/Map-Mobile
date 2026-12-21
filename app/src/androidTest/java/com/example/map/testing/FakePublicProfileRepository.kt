package com.example.map.testing

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripDetailsResult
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
    var tripDetailsResult: PublicTripDetailsResult =
        PublicTripDetailsResult.Success(
            TripDetails(
                id = "trip-1",
                draft =
                    TripDraft(
                        title = "Silent Disco",
                        description = "Opis podróży",
                        startDateMillis = 0L,
                        endDateMillis = null,
                        segments = emptyList(),
                    ),
                segmentDetails =
                    listOf(
                        TripSegmentDetails(
                            orderIndex = 0,
                            originName = "Wrocław",
                            destinationName = "Warszawa",
                            transportType = TripTransportType.TRAIN,
                            distanceKm = 301.84,
                            isFallbackRoute = false,
                        ),
                    ),
            ),
        ),
    var tripsResult: PublicTripsResult = PublicTripsResult.Success(emptyList()),
    var countriesResult: PublicCountriesResult = PublicCountriesResult.Success(emptyList()),
) : PublicProfileRepository {
    val profileCalls = mutableListOf<String>()
    val tripDetailsCalls = mutableListOf<String>()
    val tripsCalls = mutableListOf<String>()

    override suspend fun getProfile(userId: String): PublicProfileResult {
        profileCalls += userId
        return profileResult
    }

    override suspend fun getTripDetails(tripId: String): PublicTripDetailsResult {
        tripDetailsCalls += tripId
        return tripDetailsResult
    }

    override suspend fun getTrips(
        userId: String,
        year: Int?,
    ): PublicTripsResult {
        tripsCalls += userId
        return tripsResult
    }

    override suspend fun getVisitedCountries(userId: String): PublicCountriesResult = countriesResult
}
