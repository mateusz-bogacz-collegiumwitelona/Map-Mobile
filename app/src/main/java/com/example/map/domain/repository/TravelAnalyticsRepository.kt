package com.example.map.domain.repository

import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TravelAnalyticsResult

interface TravelAnalyticsRepository {
    suspend fun getTravelAnalytics(
        userId: String? = null,
        year: Int? = null,
    ): TravelAnalyticsResult

    suspend fun getAvailableYears(userId: String? = null): AvailableYearsResult
}
