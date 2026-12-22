package com.example.map.data.repository

import com.example.map.data.helpers.executeDataApiCall
import com.example.map.data.helpers.executeUnitApiCall
import com.example.map.data.remote.dto.request.ban.ReportUserRequest
import com.example.map.data.remote.mapper.mapReportUserError
import com.example.map.data.remote.mapper.mapUserSearchError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.service.BanApiService
import com.example.map.data.remote.service.UserDiscoveryApiService
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.repository.UserRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

class UserRepositoryImpl
    @Inject
    constructor(
        private val userDiscoveryApiService: UserDiscoveryApiService,
        private val banApiService: BanApiService,
        private val json: Json,
    ) : UserRepository {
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

        override suspend fun reportUser(
            userId: String,
            reason: String,
        ): ReportUserResult =
            executeUnitApiCall(
                json = json,
                request = {
                    banApiService.reportUser(
                        ReportUserRequest(
                            userId = userId,
                            reason = reason.trim(),
                        ),
                    )
                },
                onSuccess = { ReportUserResult.Success },
                onApiError = { status, code, message ->
                    ReportUserResult.Failure(
                        error = mapReportUserError(status, code),
                        message = message,
                    )
                },
                onNetworkError = { ReportUserResult.Failure(ReportUserError.NETWORK) },
                onUnknownError = { message ->
                    ReportUserResult.Failure(ReportUserError.UNKNOWN, message)
                },
            )
    }
