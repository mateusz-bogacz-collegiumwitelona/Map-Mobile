package com.example.map.domain.session

import com.example.map.domain.model.TripSummary
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripsResult
import com.example.map.domain.repository.TripRepository

class TripSession(
    private val tripRepository: TripRepository
) {
    suspend fun searchPlaces(query: String): List<PlaceOption> =
        tripRepository.searchPlaces(query)

    suspend fun getTrips(
        searchTerm: String? = null,
        sortBy: String = "startDate",
        sortDescending: Boolean = true
    ): List<TripSummary> =
        tripRepository.getTrips(searchTerm, sortBy, sortDescending)

    suspend fun getTripDetails(tripId: String): TripDetails =
        tripRepository.getTripDetails(tripId)

    suspend fun getTripRoutes(year: Int? = null): List<TripRoute> =
        tripRepository.getTripRoutes(year)

    suspend fun createTrip(trip: TripDraft) {
        tripRepository.createTrip(trip)
    }

    suspend fun updateTrip(tripId: String, trip: TripDraft) {
        tripRepository.updateTrip(tripId, trip)
    }

    suspend fun deleteTrip(tripId: String) {
        tripRepository.deleteTrip(tripId)
    }

    suspend fun getUserTrips(
        pageNumber: Int? = null,
        pageSize: Int? = null,
        sortBy: TripSortBy? = null,
        sortDescending: Boolean = true,
        searchTerm: String? = null
    ): TripsResult = tripRepository.getUserTrips(
        pageNumber = pageNumber,
        pageSize = pageSize,
        sortBy = sortBy,
        sortDescending = sortDescending,
        searchTerm = searchTerm
    )
}
