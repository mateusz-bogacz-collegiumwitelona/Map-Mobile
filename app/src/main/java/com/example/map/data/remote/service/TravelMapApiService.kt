package com.example.map.data.remote.service

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.response.trip.TravelMapResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface TravelMapApiService {
    @GET("api/trip/travel-map")
    suspend fun getTravelMap(
        @Query("userId") userId: String? = null,
        @Query("year") year: Int? = null,
    ): Response<ApiEnvelope<TravelMapResponse>>
}
