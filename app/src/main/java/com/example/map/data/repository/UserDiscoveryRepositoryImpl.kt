package com.example.map.data.repository

import com.example.map.data.helpers.executeDataApiCall
import com.example.map.data.remote.mapper.mapUserSearchError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.service.UserDiscoveryApiService
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.repository.UserDiscoveryRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

class UserDiscoveryRepositoryImpl
    @Inject
    constructor(
        private val userDiscoveryApiService: UserDiscoveryApiService,
        private val json: Json,
    ) : UserDiscoveryRepository {
        override suspend fun searchUsers(
            searchTerm: String,
            pageNumber: Int?,
            pageSize: Int?,
        ): UserSearchResult =
            executeDataApiCall(
                json = json,
                request = {
                    userDiscoveryApiService.searchUsers(
                        searchTerm = searchTerm.trim().takeIf { it.isNotBlank() },
                        pageNumber = pageNumber,
                        pageSize = pageSize,
                    )
                },
                onSuccess = { paged -> UserSearchResult.Success(paged.toDomain()) },
                onApiError = { status, code, message ->
                    UserSearchResult.Failure(
                        error = mapUserSearchError(status, code),
                        message = message,
                    )
                },
                onNetworkError = { UserSearchResult.Failure(UserSearchError.NETWORK) },
                onUnknownError = { message ->
                    UserSearchResult.Failure(UserSearchError.UNKNOWN, message)
                },
            )
    }
