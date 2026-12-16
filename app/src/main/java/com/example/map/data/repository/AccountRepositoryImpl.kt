package com.example.map.data.repository

import com.example.map.data.helpers.executeUnitApiCall
import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.auth.ConfirmEmailChangeRequest
import com.example.map.data.remote.dto.request.profile.ChangeEmailRequest
import com.example.map.data.remote.mapper.mapDeletionError
import com.example.map.data.remote.mapper.mapEmailError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.service.UserApiService
import com.example.map.domain.model.account.AccountDeletionError
import com.example.map.domain.model.account.AccountDeletionResult
import com.example.map.domain.model.account.EmailChangeError
import com.example.map.domain.model.account.EmailChangeResult
import com.example.map.domain.model.user.UserProfile
import com.example.map.domain.repository.AccountRepository
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import javax.inject.Inject

class AccountRepositoryImpl
    @Inject
    constructor(
        private val userApiService: UserApiService,
        private val json: Json,
    ) : AccountRepository {
        override suspend fun getCurrentUserProfile(): UserProfile {
            val response = userApiService.getProfile()
            val body = response.body()
            val profile = body?.data

            if (!response.isSuccessful || body?.isSuccess != true || profile == null) {
                throw IOException(
                    body?.message ?: "Nie udało się pobrać danych profilu.",
                )
            }

            return profile.toDomain()
        }

        override suspend fun requestEmailChange(newEmail: String): EmailChangeResult =
            executeEmailChange {
                userApiService.requestEmailChange(ChangeEmailRequest(newEmail))
            }

        override suspend fun confirmEmailChange(code: String): EmailChangeResult =
            executeEmailChange {
                userApiService.confirmEmailChange(ConfirmEmailChangeRequest(code))
            }

        override suspend fun deleteAccount(): AccountDeletionResult =
            executeUnitApiCall(
                json = json,
                request = { userApiService.deleteAccount() },
                onSuccess = { AccountDeletionResult.Success },
                onApiError = { status, code, msg ->
                    AccountDeletionResult.Failure(mapDeletionError(status, code), msg)
                },
                onNetworkError = { AccountDeletionResult.Failure(AccountDeletionError.NETWORK) },
                onUnknownError = { msg ->
                    AccountDeletionResult.Failure(
                        AccountDeletionError.UNKNOWN,
                        msg,
                    )
                },
            )

        private suspend fun executeEmailChange(request: suspend () -> Response<ApiEnvelope<Unit>>): EmailChangeResult =
            executeUnitApiCall(
                json = json,
                request = request,
                onSuccess = { EmailChangeResult.Success },
                onApiError = { status, code, msg ->
                    EmailChangeResult.Failure(mapEmailError(status, code), msg)
                },
                onNetworkError = { EmailChangeResult.Failure(EmailChangeError.NETWORK) },
                onUnknownError = { msg -> EmailChangeResult.Failure(EmailChangeError.UNKNOWN, msg) },
            )
    }
