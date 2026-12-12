package com.example.map.testing

import com.example.map.domain.model.TripSummary
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripsResult
import com.example.map.domain.repository.TripRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import java.io.IOException

data class RecordedTripsCall(
    val pageNumber: Int?,
    val pageSize: Int?,
    val sortBy: TripSortBy?,
    val sortDescending: Boolean,
    val searchTerm: String?
)

class FakeTripRepository : TripRepository {

    val calls = mutableListOf<RecordedTripsCall>()
    var cancelledCallsCount = 0

    var getTripsGate: CompletableDeferred<Unit>? = null
    var resultProvider: (pageNumber: Int) -> TripsResult = { page ->
        TripsResult.Success(
            PagedData(
                items = emptyList(),
                pageNumber = page,
                pageSize = 10,
                totalCount = 30,
                totalPages = 3,
                hasPreviousPage = page > 1,
                hasNextPage = page < 3
            )
        )
    }

    var places: List<PlaceOption> = emptyList()
    var tripSummaries: MutableList<TripSummary> = mutableListOf()
    val tripDetails = mutableMapOf<String, TripDetails>()
    val tripRoutes = mutableListOf<TripRoute>()
    var getTripRoutesError: Exception? = null
    val requestedRouteYears = mutableListOf<Int?>()

    val createdTrips = mutableListOf<TripDraft>()
    val updatedTrips = mutableListOf<Pair<String, TripDraft>>()
    val deletedTripIds = mutableListOf<String>()

    var searchPlacesError: Exception? = null
    var getTripsError: Exception? = null
    var getTripDetailsError: Exception? = null
    var createTripError: Exception? = null
    var updateTripError: Exception? = null
    var deleteError: Exception? = null

    var lastTripsSearchTerm: String? = null
    var lastTripsSortBy: String? = null
    var lastTripsSortDescending: Boolean? = null

    override suspend fun searchPlaces(query: String): List<PlaceOption> {
        searchPlacesError?.let { throw it }
        return places.filter {
            it.name.contains(query, ignoreCase = true) ||
                    it.countryName.contains(query, ignoreCase = true)
        }
    }

    override suspend fun getTrips(
        searchTerm: String?,
        sortBy: String,
        sortDescending: Boolean
    ): List<TripSummary> {
        lastTripsSearchTerm = searchTerm
        lastTripsSortBy = sortBy
        lastTripsSortDescending = sortDescending
        getTripsError?.let { throw it }

        val filtered = if (searchTerm.isNullOrBlank()) {
            tripSummaries.toList()
        } else {
            tripSummaries.filter { it.title.contains(searchTerm, ignoreCase = true) }
        }
        return filtered
    }

    override suspend fun getTripDetails(tripId: String): TripDetails {
        getTripDetailsError?.let { throw it }
        return tripDetails[tripId] ?: throw IOException("Nie znaleziono podróży.")
    }

    override suspend fun getTripRoutes(year: Int?): List<TripRoute> {
        requestedRouteYears += year
        getTripRoutesError?.let { throw it }
        return tripRoutes.toList()
    }

    override suspend fun createTrip(trip: TripDraft) {
        createTripError?.let { throw it }
        createdTrips += trip
    }

    override suspend fun updateTrip(tripId: String, trip: TripDraft) {
        updateTripError?.let { throw it }
        updatedTrips += tripId to trip
    }

    override suspend fun deleteTrip(tripId: String) {
        deleteError?.let { throw it }
        deletedTripIds += tripId
        tripSummaries.removeAll { it.id == tripId }
    }

    override suspend fun getUserTrips(
        pageNumber: Int?,
        pageSize: Int?,
        sortBy: TripSortBy?,
        sortDescending: Boolean,
        searchTerm: String?
    ): TripsResult {
        calls += RecordedTripsCall(
            pageNumber = pageNumber,
            pageSize = pageSize,
            sortBy = sortBy,
            sortDescending = sortDescending,
            searchTerm = searchTerm
        )

        val gate = getTripsGate
        if (gate != null) {
            try {
                gate.await()
            } catch (e: CancellationException) {
                cancelledCallsCount++
                throw e
            }
        }

        return resultProvider(pageNumber ?: 1)
    }
}
