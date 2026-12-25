package com.example.map.domain.model.analytics

enum class TravelAnalyticsError {
    UNAUTHORIZED,
    NOT_FOUND,
    RATE_LIMITED,
    NETWORK,
    UNKNOWN,
}

sealed interface TravelAnalyticsResult {
    data class Success(
        val analytics: TravelAnalytics,
    ) : TravelAnalyticsResult

    data class Failure(
        val error: TravelAnalyticsError,
        val message: String? = null,
    ) : TravelAnalyticsResult
}

sealed interface AvailableYearsResult {
    data class Success(
        val years: List<Int>,
    ) : AvailableYearsResult

    data class Failure(
        val error: TravelAnalyticsError,
        val message: String? = null,
    ) : AvailableYearsResult
}
