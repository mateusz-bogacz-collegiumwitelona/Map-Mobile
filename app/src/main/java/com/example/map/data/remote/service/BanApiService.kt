package com.example.map.data.remote.service

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.ban.ReportUserRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface BanApiService {
    @POST("api/ban/report")
    suspend fun reportUser(
        @Body request: ReportUserRequest,
    ): Response<ApiEnvelope<Unit>>
}
