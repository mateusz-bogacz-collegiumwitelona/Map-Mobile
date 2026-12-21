package com.example.map.domain.validation

enum class ReportReasonError {
    BLANK,
    TOO_SHORT,
    TOO_LONG,
}

object ReportReasonValidator {
    const val MIN_LENGTH = 5
    const val MAX_LENGTH = 500

    fun validate(value: String): ReportReasonError? {
        val trimmed = value.trim()

        return when {
            trimmed.isEmpty() -> ReportReasonError.BLANK
            trimmed.length < MIN_LENGTH -> ReportReasonError.TOO_SHORT
            trimmed.length > MAX_LENGTH -> ReportReasonError.TOO_LONG
            else -> null
        }
    }
}
