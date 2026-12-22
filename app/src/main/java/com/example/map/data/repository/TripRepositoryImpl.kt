package com.example.map.data.repository

import com.example.map.data.helpers.executeDataApiCall
import com.example.map.data.helpers.executeUnitApiCall
import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.mapper.mapTripSaveError
import com.example.map.data.remote.mapper.mapTripsError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.mapper.toRequest
import com.example.map.data.remote.service.TripApiService
import com.example.map.domain.model.TripSummary
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripSaveError
import com.example.map.domain.model.trip.TripSaveResult
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripsError
import com.example.map.domain.model.trip.TripsResult
import com.example.map.domain.repository.TripRepository
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class TripRepositoryImpl
    @Inject
    constructor(
        private val tripApiService: TripApiService,
        private val json: Json,
    ) : TripRepository {
        override suspend fun getUserTrips(
            pageNumber: Int?,
            pageSize: Int?,
            sortBy: TripSortBy?,
            sortDescending: Boolean,
            searchTerm: String?,
        ): TripsResult =
            executeDataApiCall(
                json = json,
                request = {
                    tripApiService.getUserTrips(
                        pageNumber = pageNumber,
                        pageSize = pageSize,
                        sortBy = sortBy?.apiValue,
                        sortDescending = sortDescending,
                        searchTerm = searchTerm?.trim()?.takeIf { it.isNotBlank() },
                    )
                },
                onSuccess = { paged -> TripsResult.Success(paged.toDomain()) },
                onApiError = { status, code, msg ->
                    TripsResult.Failure(
                        mapTripsError(status, code),
                        msg,
                    )
                },
                onNetworkError = { TripsResult.Failure(TripsError.NETWORK) },
                onUnknownError = { msg -> TripsResult.Failure(TripsError.UNKNOWN, msg) },
            )

        override suspend fun getTrips(
            searchTerm: String?,
            sortBy: String,
            sortDescending: Boolean,
        ): List<TripSummary> {
            val response =
                tripApiService.getTrips(
                    sortBy = sortBy,
                    sortDescending = sortDescending,
                    searchTerm = searchTerm,
                )
            val body = response.body()

            if (!response.isSuccessful || body?.isSuccess != true || body.data == null) {
                throw IOException(
                    body?.message
                        ?: readErrorMessage(response.errorBody()?.string())
                        ?: "Nie udało się pobrać podróży.",
                )
            }

            return body.data.items.map { it.toDomain() }
        }

        override suspend fun getTripDetails(tripId: String): TripDetails {
            val response = tripApiService.getTripDetails(tripId)
            val body = response.body()

            if (!response.isSuccessful || body?.isSuccess != true || body.data == null) {
                throw IOException(
                    body?.message
                        ?: readErrorMessage(response.errorBody()?.string())
                        ?: "Nie udało się pobrać szczegółów podróży.",
                )
            }

            return body.data.toDomain()
        }

        override suspend fun getTripRoutes(year: Int?): List<TripRoute> {
            val response = tripApiService.getTripRoutes(year)
            val body = response.body()

            if (!response.isSuccessful || body?.isSuccess != true || body.data == null) {
                throw IOException(
                    body?.message
                        ?: readErrorMessage(response.errorBody()?.string())
                        ?: "Nie udało się pobrać tras podróży.",
                )
            }

            return body.data.map { it.toDomain() }
        }

        override suspend fun createTrip(trip: TripDraft): TripSaveResult = saveTrip { tripApiService.createTrip(trip.toRequest()) }

        override suspend fun updateTrip(
            tripId: String,
            trip: TripDraft,
        ): TripSaveResult = saveTrip { tripApiService.updateTrip(tripId, trip.toRequest()) }

        override suspend fun deleteTrip(tripId: String) {
            val response = tripApiService.deleteTrip(tripId)
            val body = response.body()

            if (!response.isSuccessful || body?.isSuccess != true) {
                throw IOException(
                    body?.message
                        ?: readErrorMessage(response.errorBody()?.string())
                        ?: "Nie udało się usunąć podróży.",
                )
            }
        }

        private suspend fun saveTrip(request: suspend () -> Response<ApiEnvelope<JsonObject>>): TripSaveResult =
            executeUnitApiCall(
                json = json,
                request = request,
                onSuccess = { TripSaveResult.Success },
                onApiError = { status, code, _ ->
                    TripSaveResult.Failure(mapTripSaveError(status, code))
                },
                onNetworkError = { TripSaveResult.Failure(TripSaveError.NETWORK) },
                onUnknownError = { TripSaveResult.Failure(TripSaveError.UNKNOWN) },
                onTimeout = { TripSaveResult.Failure(TripSaveError.TIMEOUT) },
            )

        private fun readErrorMessage(rawBody: String?): String? {
            if (rawBody.isNullOrBlank()) return null
            return runCatching {
                json.decodeFromString<ApiEnvelope<JsonObject>>(rawBody).message
            }.getOrNull()
        }
    }
