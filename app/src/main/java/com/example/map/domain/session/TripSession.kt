package com.example.map.domain.session

import com.example.map.domain.model.TripSummary
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TownNameResult
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSaveResult
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripsResult
import com.example.map.domain.repository.PlaceSearchRepository
import com.example.map.domain.repository.TripRepository
import kotlinx.coroutines.CancellationException
import java.time.Instant
import java.time.ZoneOffset

class TripSession(
    private val tripRepository: TripRepository,
    private val placeSearchRepository: PlaceSearchRepository,
) {
    suspend fun searchPlaces(query: String): PlaceSearchResult = placeSearchRepository.search(query)

    suspend fun resolvePlace(place: PlaceOption): PlaceResolutionResult = placeSearchRepository.resolve(place)

    suspend fun findTownName(point: GeoPoint): TownNameResult = placeSearchRepository.findTownName(point)

    suspend fun getTrips(
        searchTerm: String? = null,
        sortBy: String = "startDate",
        sortDescending: Boolean = true,
    ): List<TripSummary> = tripRepository.getTrips(searchTerm, sortBy, sortDescending)

    suspend fun getTripDetails(tripId: String): TripDetails = tripRepository.getTripDetails(tripId)

    suspend fun getTripRoutes(year: Int? = null): List<TripRoute> = tripRepository.getTripRoutes(year)

    suspend fun getRouteSegmentsOrNull(trip: TripDetails): List<TripRouteSegment>? =
        try {
            tripRepository
                .getTripRoutes(
                    year =
                        Instant
                            .ofEpochMilli(trip.draft.startDateMillis)
                            .atZone(ZoneOffset.UTC)
                            .year,
                ).firstOrNull { it.tripId == trip.id }
                ?.segments
                .orEmpty()
        } catch (exception: CancellationException) {
            throw exception
        } catch (_: Exception) {
            null
        }

    suspend fun createTrip(trip: TripDraft): TripSaveResult = tripRepository.createTrip(trip)

    suspend fun updateTrip(
        tripId: String,
        trip: TripDraft,
    ): TripSaveResult = tripRepository.updateTrip(tripId, trip)

    suspend fun deleteTrip(tripId: String) {
        tripRepository.deleteTrip(tripId)
    }

    suspend fun getUserTrips(
        pageNumber: Int? = null,
        pageSize: Int? = null,
        sortBy: TripSortBy? = null,
        sortDescending: Boolean = true,
        searchTerm: String? = null,
    ): TripsResult =
        tripRepository.getUserTrips(
            pageNumber = pageNumber,
            pageSize = pageSize,
            sortBy = sortBy,
            sortDescending = sortDescending,
            searchTerm = searchTerm,
        )
}
