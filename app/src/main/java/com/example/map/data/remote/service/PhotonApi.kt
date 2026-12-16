package com.example.map.data.remote.service

import com.example.map.data.remote.dto.response.trip.PhotonSearchResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface PhotonApi {
    @GET("api/")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int = 8,
        @Query("lang") language: String = "default",
    ): Response<PhotonSearchResponseDto>
}
