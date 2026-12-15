package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.profile.UserProfileDataResponse
import com.example.map.domain.model.account.AccountDeletionError
import com.example.map.domain.model.account.EmailChangeError
import com.example.map.domain.model.user.UserProfile

fun mapDeletionError(
    statusCode: Int,
    errorCode: String?,
): AccountDeletionError =
    when (errorCode) {
        "COMMON_002" -> AccountDeletionError.NOT_FOUND
        "COMMON_005" -> AccountDeletionError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> AccountDeletionError.UNAUTHORIZED
                404 -> AccountDeletionError.NOT_FOUND
                429 -> AccountDeletionError.RATE_LIMITED
                else -> AccountDeletionError.UNKNOWN
            }
    }

fun mapEmailError(
    statusCode: Int,
    errorCode: String?,
): EmailChangeError =
    when (errorCode) {
        "USR_004" -> EmailChangeError.EMAIL_INVALID
        "USR_005" -> EmailChangeError.EMAIL_TAKEN
        "USR_006" -> EmailChangeError.EMAIL_UNCHANGED
        "VER_001" -> EmailChangeError.INVALID_CODE
        "VER_002" -> EmailChangeError.CODE_EXPIRED
        "VER_003" -> EmailChangeError.ATTEMPTS_EXCEEDED
        "COMMON_005" -> EmailChangeError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> EmailChangeError.UNAUTHORIZED
                409 -> EmailChangeError.EMAIL_TAKEN
                429 -> EmailChangeError.RATE_LIMITED
                else -> EmailChangeError.UNKNOWN
            }
    }

fun UserProfileDataResponse.toDomain(): UserProfile =
    UserProfile(
        firstName = firstName.orEmpty(),
        lastName = lastName.orEmpty(),
        isPublic = isPublic ?: false,
    )
