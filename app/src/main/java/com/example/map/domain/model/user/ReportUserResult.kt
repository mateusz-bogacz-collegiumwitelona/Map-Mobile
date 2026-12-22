package com.example.map.domain.model.user

enum class ReportUserError {
    VALIDATION,
    NOT_FOUND,
    UNAUTHORIZED,
    RATE_LIMITED,
    NETWORK,
    UNKNOWN,
}

sealed interface ReportUserResult {
    data object Success : ReportUserResult

    data class Failure(
        val error: ReportUserError,
        val message: String? = null,
    ) : ReportUserResult
}
