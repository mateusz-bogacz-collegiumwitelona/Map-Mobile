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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

class FakePublicProfileRepository(
    var profileResult: PublicProfileResult? = null,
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
    val countriesCalls = mutableListOf<String>()
    val requestedTripYears = mutableListOf<Int?>()
    var cancelledProfileCalls = 0

    var ignoreCancellation = false

    var profileGateProvider: (userId: String) -> CompletableDeferred<Unit>? = { null }
    var tripsGateProvider: (userId: String) -> CompletableDeferred<Unit>? = { null }
    var countriesGateProvider: (userId: String) -> CompletableDeferred<Unit>? = { null }

    var profileResultProvider: (userId: String) -> PublicProfileResult = { userId ->
        profileResult ?: PublicProfileResult.Success(
            PublicUserProfile(
                id = userId,
                firstName = "Jan",
                lastName = "Kowalski",
                bio = null,
                isPublic = true,
            ),
        )
    }
    var tripDetailsResultProvider: (tripId: String) -> PublicTripDetailsResult = { tripDetailsResult }
    var tripsResultProvider: (userId: String) -> PublicTripsResult = { tripsResult }
    var countriesResultProvider: (userId: String) -> PublicCountriesResult = { countriesResult }

    override suspend fun getProfile(userId: String): PublicProfileResult {
        profileCalls += userId
        awaitGate(profileGateProvider(userId)) { cancelledProfileCalls++ }
        return profileResultProvider(userId)
    }

    override suspend fun getTripDetails(tripId: String): PublicTripDetailsResult {
        tripDetailsCalls += tripId
        return tripDetailsResultProvider(tripId)
    }

    override suspend fun getTrips(
        userId: String,
        year: Int?,
    ): PublicTripsResult {
        tripsCalls += userId
        requestedTripYears += year
        awaitGate(tripsGateProvider(userId)) { }
        return tripsResultProvider(userId)
    }

    override suspend fun getVisitedCountries(userId: String): PublicCountriesResult {
        countriesCalls += userId
        awaitGate(countriesGateProvider(userId)) { }
        return countriesResultProvider(userId)
    }

    private suspend fun awaitGate(
        gate: CompletableDeferred<Unit>?,
        onCancelled: () -> Unit,
    ) {
        if (gate == null) return

        if (ignoreCancellation) {
            withContext(NonCancellable) { gate.await() }
        } else {
            try {
                gate.await()
            } catch (exception: CancellationException) {
                onCancelled()
                throw exception
            }
        }
    }
}
