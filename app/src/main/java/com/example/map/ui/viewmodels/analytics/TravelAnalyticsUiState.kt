package com.example.map.ui.viewmodels.analytics

import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsError

data class TravelAnalyticsUiState(
    val userId: String? = null,
    val selectedYear: Int? = null,
    val availableYears: List<Int> = emptyList(),
    val analytics: TravelAnalytics? = null,
    val isLoading: Boolean = true,
    val error: TravelAnalyticsError? = null,
    val errorMessage: String? = null,
    val isLoadingYears: Boolean = false,
    val yearsError: TravelAnalyticsError? = null,
    val yearsErrorMessage: String? = null,
)
