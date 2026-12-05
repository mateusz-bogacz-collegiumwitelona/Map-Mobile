package com.example.map.domain.usecase

import com.example.map.domain.model.PlaceOption
import com.example.map.domain.model.PlaceResolutionResult
import com.example.map.domain.model.PlaceSearchResult
import com.example.map.domain.model.TripDetails
import com.example.map.domain.model.TripDraft
import com.example.map.domain.model.TripSummary
import com.example.map.domain.repository.PlaceSearchRepository
import com.example.map.domain.repository.TripRepository

class TripSession(
    private val tripRepository: TripRepository,
    private val placeSearchRepository: PlaceSearchRepository
) {
    suspend fun searchPlaces(query: String): PlaceSearchResult =
        placeSearchRepository.search(query)

    suspend fun resolvePlace(place: PlaceOption): PlaceResolutionResult =
        placeSearchRepository.resolve(place)

    suspend fun getTrips(
        searchTerm: String? = null,
        sortBy: String = "startDate",
        sortDescending: Boolean = true
    ): List<TripSummary> =
        tripRepository.getTrips(searchTerm, sortBy, sortDescending)

    suspend fun getTripDetails(tripId: String): TripDetails =
        tripRepository.getTripDetails(tripId)

    suspend fun createTrip(trip: TripDraft) {
        tripRepository.createTrip(trip)
    }

    suspend fun updateTrip(tripId: String, trip: TripDraft) {
        tripRepository.updateTrip(tripId, trip)
    }

    suspend fun deleteTrip(tripId: String) {
        tripRepository.deleteTrip(tripId)
    }
}
