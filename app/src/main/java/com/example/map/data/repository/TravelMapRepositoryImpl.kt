package com.example.map.data.repository

import com.example.map.data.helpers.executeDataApiCall
import com.example.map.data.remote.mapper.mapTravelMapError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.service.TravelMapApiService
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.domain.model.travelmap.TravelMapResult
import com.example.map.domain.repository.TravelMapRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

class TravelMapRepositoryImpl
    @Inject
    constructor(
        private val travelMapApiService: TravelMapApiService,
        private val json: Json,
    ) : TravelMapRepository {
        override suspend fun getTravelMap(
            userId: String?,
            year: Int?,
        ): TravelMapResult =
            executeDataApiCall(
                json = json,
                request = {
                    travelMapApiService.getTravelMap(
                        userId = userId?.trim()?.takeIf { it.isNotEmpty() },
                        year = year,
                    )
                },
                onSuccess = { response ->
                    TravelMapResult.Success(response.toDomain())
                },
                onApiError = { status, code, msg ->
                    TravelMapResult.Failure(mapTravelMapError(status, code), msg)
                },
                onNetworkError = {
                    TravelMapResult.Failure(TravelMapError.NETWORK)
                },
                onUnknownError = { msg ->
                    TravelMapResult.Failure(TravelMapError.UNKNOWN, msg)
                },
            )
    }
