package com.example.map.data.repository

import com.example.map.data.helpers.executeUnitApiCall
import com.example.map.data.remote.dto.request.ban.ReportUserRequest
import com.example.map.data.remote.mapper.mapReportUserError
import com.example.map.data.remote.service.BanApiService
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.repository.UserReportRepository
import kotlinx.serialization.json.Json
import javax.inject.Inject

class UserReportRepositoryImpl
    @Inject
    constructor(
        private val banApiService: BanApiService,
        private val json: Json,
    ) : UserReportRepository {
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
