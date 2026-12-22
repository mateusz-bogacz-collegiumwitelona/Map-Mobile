package com.example.map.domain.repository

import com.example.map.domain.model.TripSummary
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripSaveResult
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripsResult

interface TripRepository {
    suspend fun getTrips(
        searchTerm: String? = null,
        sortBy: String = "startDate",
        sortDescending: Boolean = true,
    ): List<TripSummary>

    suspend fun getTripDetails(tripId: String): TripDetails

    suspend fun getTripRoutes(year: Int? = null): List<TripRoute>

    suspend fun createTrip(trip: TripDraft): TripSaveResult

    suspend fun updateTrip(
        tripId: String,
        trip: TripDraft,
    ): TripSaveResult

    suspend fun deleteTrip(tripId: String)

    suspend fun getUserTrips(
        pageNumber: Int? = null,
        pageSize: Int? = null,
        sortBy: TripSortBy? = null,
        sortDescending: Boolean = true,
        searchTerm: String? = null,
    ): TripsResult
}
