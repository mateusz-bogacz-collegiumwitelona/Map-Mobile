package com.example.map.data.remote.service

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.response.analytics.TravelAnalyticsResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AnalyticsApiService {
    @GET("api/analytics")
    suspend fun getTravelAnalytics(
        @Query("userId") userId: String? = null,
        @Query("year") year: Int? = null,
    ): Response<ApiEnvelope<TravelAnalyticsResponse>>
}
