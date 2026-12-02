package com.example.map.data.remote.service

import com.example.map.data.remote.dto.PlaceSearchDto
import com.example.map.data.remote.dto.TripDetailsDto
import com.example.map.data.remote.dto.TripPageDto
import com.example.map.data.remote.dto.UpsertTripRequestDto
import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.response.TripSummaryResponse
import kotlinx.serialization.json.JsonObject
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface TripApiService {
    @GET("api/place/search")
    suspend fun searchPlaces(
        @Query("query") query: String
    ): Response<ApiEnvelope<List<PlaceSearchDto>>>

    @GET("api/trip")
    suspend fun getTrips(
        @Query("pageNumber") pageNumber: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("sortBy") sortBy: String? = "startDate",
        @Query("sortDescending") sortDescending: Boolean = true,
        @Query("searchTerm") searchTerm: String? = null
    ): Response<ApiEnvelope<TripPageDto>>

    @GET("api/trip")
    suspend fun getUserTrips(
        @Query("pageNumber") pageNumber: Int? = null,
        @Query("pageSize") pageSize: Int? = null,
        @Query("sortBy") sortBy: String? = null,
        @Query("sortDescending") sortDescending: Boolean = true,
        @Query("searchTerm") searchTerm: String? = null
    ): Response<ApiEnvelope<PagedResponse<TripSummaryResponse>>>

    @GET("api/trip/details/{tripId}")
    suspend fun getTripDetails(
        @Path("tripId") tripId: String
    ): Response<ApiEnvelope<TripDetailsDto>>

    @POST("api/trip/create")
    suspend fun createTrip(
        @Body request: UpsertTripRequestDto
    ): Response<ApiEnvelope<JsonObject>>

    @PUT("api/trip/update/{tripId}")
    suspend fun updateTrip(
        @Path("tripId") tripId: String,
        @Body request: UpsertTripRequestDto
    ): Response<ApiEnvelope<JsonObject>>

    @DELETE("api/trip/delete/{tripId}")
    suspend fun deleteTrip(
        @Path("tripId") tripId: String
    ): Response<ApiEnvelope<Unit>>
}