package com.example.map.data.repository

import com.example.map.data.helpers.executeUnitApiCall
import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.profile.EditUserNamesRequest
import com.example.map.data.remote.mapper.mapProfileError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.service.UserApiService
import com.example.map.domain.model.user.ProfileUpdateError
import com.example.map.domain.model.user.ProfileUpdateResult
import com.example.map.domain.model.user.UserProfile
import com.example.map.domain.repository.ProfileRepository
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.Response
import javax.inject.Inject

class ProfileRepositoryImpl
    @Inject
    constructor(
        private val userApiService: UserApiService,
        private val json: Json,
    ) : ProfileRepository {
        override suspend fun getProfile(): UserProfile? =
            try {
                val response = userApiService.getProfile()
                val body = response.body()

                if (response.isSuccessful && body?.isSuccess == true) {
                    body.data?.toDomain()
                } else {
                    null
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                null
            }

        override suspend fun updateNames(
            firstName: String,
            lastName: String,
        ): ProfileUpdateResult =
            executeProfileUpdate {
                userApiService.updateNames(
                    EditUserNamesRequest(
                        firstName = firstName,
                        lastName = lastName,
                    ),
                )
            }

        override suspend fun setVisibility(isPublic: Boolean): ProfileUpdateResult =
            executeProfileUpdate {
                userApiService.setVisibility(isPublic)
            }

        private suspend fun executeProfileUpdate(request: suspend () -> Response<ApiEnvelope<Unit>>): ProfileUpdateResult =
            executeUnitApiCall(
                json = json,
                request = request,
                onSuccess = { ProfileUpdateResult.Success },
                onApiError = { status, code, msg ->
                    ProfileUpdateResult.Failure(mapProfileError(status, code), msg)
                },
                onNetworkError = { ProfileUpdateResult.Failure(ProfileUpdateError.NETWORK) },
                onUnknownError = { msg -> ProfileUpdateResult.Failure(ProfileUpdateError.UNKNOWN, msg) },
            )
    }
