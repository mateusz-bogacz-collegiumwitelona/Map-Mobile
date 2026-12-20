package com.example.map.data.repository

import com.example.map.data.helpers.executeDataApiCall
import com.example.map.data.remote.mapper.mapPublicProfileError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.mapper.toPublicDomain
import com.example.map.data.remote.service.TripApiService
import com.example.map.data.remote.service.UserApiService
import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripDetailsResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.repository.PublicProfileRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

class PublicProfileRepositoryImpl
    @Inject
    constructor(
        private val userApiService: UserApiService,
        private val tripApiService: TripApiService,
        private val json: Json,
    ) : PublicProfileRepository {
        override suspend fun getProfile(userId: String): PublicProfileResult =
            executeDataApiCall(
                json = json,
                request = { userApiService.getProfile(userId = userId) },
                onSuccess = { profile ->
                    PublicProfileResult.Success(profile.toPublicDomain(userId))
                },
                onApiError = { status, code, message ->
                    PublicProfileResult.Failure(
                        error = mapPublicProfileError(status, code),
                        message = message,
                    )
                },
                onNetworkError = { PublicProfileResult.Failure(PublicProfileError.NETWORK) },
                onUnknownError = { message ->
                    PublicProfileResult.Failure(PublicProfileError.UNKNOWN, message)
                },
            )

        override suspend fun getTripDetails(tripId: String): PublicTripDetailsResult =
            executeDataApiCall(
                json = json,
                request = { tripApiService.getTripDetails(tripId) },
                onSuccess = { details ->
                    PublicTripDetailsResult.Success(details.toDomain())
                },
                onApiError = { status, code, message ->
                    PublicTripDetailsResult.Failure(
                        error = mapPublicProfileError(status, code),
                        message = message,
                    )
                },
                onNetworkError = { PublicTripDetailsResult.Failure(PublicProfileError.NETWORK) },
                onUnknownError = { message ->
                    PublicTripDetailsResult.Failure(PublicProfileError.UNKNOWN, message)
                },
            )

        override suspend fun getTrips(
            userId: String,
            year: Int?,
        ): PublicTripsResult =
            executeDataApiCall(
                json = json,
                request = { tripApiService.getTripRoutes(year = year, userId = userId) },
                onSuccess = { routes ->
                    PublicTripsResult.Success(routes.map { it.toPublicDomain() })
                },
                onApiError = { status, code, message ->
                    PublicTripsResult.Failure(
                        error = mapPublicProfileError(status, code),
                        message = message,
                    )
                },
                onNetworkError = { PublicTripsResult.Failure(PublicProfileError.NETWORK) },
                onUnknownError = { message ->
                    PublicTripsResult.Failure(PublicProfileError.UNKNOWN, message)
                },
            )

        override suspend fun getVisitedCountries(userId: String): PublicCountriesResult =
            executeDataApiCall(
                json = json,
                request = { tripApiService.getVisitedCountries(userId = userId) },
                onSuccess = { countries ->
                    PublicCountriesResult.Success(countries.map { it.toPublicDomain() })
                },
                onApiError = { status, code, message ->
                    PublicCountriesResult.Failure(
                        error = mapPublicProfileError(status, code),
                        message = message,
                    )
                },
                onNetworkError = { PublicCountriesResult.Failure(PublicProfileError.NETWORK) },
                onUnknownError = { message ->
                    PublicCountriesResult.Failure(PublicProfileError.UNKNOWN, message)
                },
            )
    }
