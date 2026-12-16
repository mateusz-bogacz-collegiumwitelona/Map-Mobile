package com.example.map.data.remote.service

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.trip.ResolvePlaceRequestDto
import com.example.map.data.remote.dto.response.trip.PlaceSearchResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface PlaceApi {
    @POST("api/place/resolve")
    suspend fun resolvePlace(
        @Body request: ResolvePlaceRequestDto,
    ): Response<ApiEnvelope<PlaceSearchResponse>>
}
