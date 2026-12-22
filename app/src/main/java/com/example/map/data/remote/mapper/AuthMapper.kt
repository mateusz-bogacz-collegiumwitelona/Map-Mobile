package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.auth.AuthResponse
import com.example.map.domain.model.account.EmailVerificationError
import com.example.map.domain.model.auth.AuthException
import com.example.map.domain.model.auth.AuthFailure
import com.example.map.domain.model.auth.AuthTokens
import com.example.map.domain.model.auth.AuthenticatedAccount
import com.example.map.domain.model.auth.RegistrationError

fun mapEmailVerificationError(
    statusCode: Int,
    errorCode: String?,
): EmailVerificationError =
    when (errorCode) {
        "COMMON_005" -> EmailVerificationError.RATE_LIMITED
        else ->
            when (statusCode) {
                429 -> EmailVerificationError.RATE_LIMITED
                400 -> EmailVerificationError.INVALID_CODE
                else -> EmailVerificationError.UNKNOWN
            }
    }

fun AuthResponse.toDomain() =
    AuthenticatedAccount(
        tokens =
            AuthTokens(
                accessToken = accessToken,
                refreshToken = refreshToken,
            ),
        roles = roles,
    )

fun mapAuthException(
    errorCode: String?,
    statusCode: Int,
): AuthException {
    val reason =
        when (errorCode) {
            "AUTH_001" -> AuthFailure.INVALID_CREDENTIALS
            "AUTH_002" -> AuthFailure.EMAIL_NOT_CONFIRMED
            "AUTH_003" -> AuthFailure.INVALID_SESSION
            "AUTH_004" -> AuthFailure.ACCOUNT_LOCKED
            "AUTH_005" -> AuthFailure.ACCOUNT_BANNED
            "COMMON_005" -> AuthFailure.TOO_MANY_ATTEMPTS
            else ->
                when (statusCode) {
                    401 -> AuthFailure.INVALID_CREDENTIALS
                    423 -> AuthFailure.ACCOUNT_LOCKED
                    403 -> AuthFailure.ACCOUNT_BANNED
                    429 -> AuthFailure.TOO_MANY_ATTEMPTS
                    else -> AuthFailure.SERVER_ERROR
                }
        }

    return AuthException(reason)
}

fun mapRegistrationError(
    statusCode: Int,
    errorCode: String?,
): RegistrationError =
    when (errorCode) {
        "USR_001" -> RegistrationError.FIRST_NAME_INVALID
        "USR_002" -> RegistrationError.LAST_NAME_INVALID
        "USR_003" -> RegistrationError.BIO_INVALID
        "USR_004" -> RegistrationError.EMAIL_INVALID
        "VAL_001" -> RegistrationError.VALIDATION_ERROR
        "COMMON_005" -> RegistrationError.RATE_LIMITED
        else ->
            when (statusCode) {
                429 -> RegistrationError.RATE_LIMITED
                else -> RegistrationError.UNKNOWN
            }
    }
