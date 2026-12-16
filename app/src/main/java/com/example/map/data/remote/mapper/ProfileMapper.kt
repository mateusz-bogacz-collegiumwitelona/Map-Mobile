package com.example.map.data.remote.mapper

import com.example.map.domain.model.user.ProfileUpdateError

fun mapProfileError(
    statusCode: Int,
    errorCode: String?,
): ProfileUpdateError =
    when (errorCode) {
        "USR_001" -> ProfileUpdateError.FIRST_NAME_INVALID
        "USR_002" -> ProfileUpdateError.LAST_NAME_INVALID
        "COMMON_002" -> ProfileUpdateError.NOT_FOUND
        "COMMON_005" -> ProfileUpdateError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> ProfileUpdateError.UNAUTHORIZED
                404 -> ProfileUpdateError.NOT_FOUND
                429 -> ProfileUpdateError.RATE_LIMITED
                else -> ProfileUpdateError.UNKNOWN
            }
    }
