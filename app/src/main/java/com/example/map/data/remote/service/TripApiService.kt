package com.example.map.data.remote.service

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.request.trip.UpsertTripRequest
import com.example.map.data.remote.dto.response.trip.PlaceSearchResponse
import com.example.map.data.remote.dto.response.trip.TripDetailsResponse
import com.example.map.data.remote.dto.response.trip.TripPageResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripSummaryResponse
import com.example.map.data.remote.dto.response.trip.VisitedCountryResponse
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
    ): Response<ApiEnvelope<List<PlaceSearchResponse>>>

    @GET("api/trip")
    suspend fun getTrips(
        @Query("pageNumber") pageNumber: Int = 1,
        @Query("pageSize") pageSize: Int = 100,
        @Query("sortBy") sortBy: String? = "startDate",
        @Query("sortDescending") sortDescending: Boolean = true,
        @Query("searchTerm") searchTerm: String? = null
    ): Response<ApiEnvelope<TripPageResponse>>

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
    ): Response<ApiEnvelope<TripDetailsResponse>>

    @GET("api/trip/routes")
    suspend fun getTripRoutes(
        @Query("userId") userId: String? = null
    ): Response<ApiEnvelope<List<TripRouteResponse>>>

    @GET("api/trip/visited-countries")
    suspend fun getVisitedCountries(
        @Query("userId") userId: String? = null
    ): Response<ApiEnvelope<List<VisitedCountryResponse>>>

    @POST("api/trip/create")
    suspend fun createTrip(
        @Body request: UpsertTripRequest
    ): Response<ApiEnvelope<JsonObject>>

    @PUT("api/trip/update/{tripId}")
    suspend fun updateTrip(
        @Path("tripId") tripId: String,
        @Body request: UpsertTripRequest
    ): Response<ApiEnvelope<JsonObject>>

    @DELETE("api/trip/delete/{tripId}")
    suspend fun deleteTrip(
        @Path("tripId") tripId: String
    ): Response<ApiEnvelope<Unit>>
}