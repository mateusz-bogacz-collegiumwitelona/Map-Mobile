package com.example.map.data.remote.service

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.response.user.UserSummaryResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface UserDiscoveryApiService {

    @GET("api/user/search")
    suspend fun searchUsers(
        @Query("searchTerm") searchTerm: String? = null,
        @Query("pageNumber") pageNumber: Int? = null,
        @Query("pageSize") pageSize: Int? = null
    ): Response<ApiEnvelope<PagedResponse<UserSummaryResponse>>>
}
