package com.example.map.ui.viewmodels.analytics

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TravelAnalyticsError
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import com.example.map.domain.repository.TravelAnalyticsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TravelAnalyticsViewModel @Inject constructor(
    private val repository: TravelAnalyticsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TravelAnalyticsUiState())
    val uiState = _uiState.asStateFlow()

    private var fetchJob: Job? = null

    fun load(userId: String? = null) {
        val normalizedUserId = userId?.trim()?.takeIf { it.isNotEmpty() }

        fetchJob?.cancel()
        _uiState.value = TravelAnalyticsUiState(
            userId = normalizedUserId,
            isLoading = true
        )

        fetchJob = viewModelScope.launch {
            try {
                val (yearsResult, analyticsResult) = coroutineScope {
                    val years = async { repository.getAvailableYears(normalizedUserId) }
                    val analytics = async {
                        repository.getTravelAnalytics(normalizedUserId, null)
                    }
                    years.await() to analytics.await()
                }

                when {
                    yearsResult is AvailableYearsResult.Failure -> {
                        updateLoadError(
                            userId = normalizedUserId,
                            error = yearsResult.error,
                            message = yearsResult.message
                        )
                    }

                    analyticsResult is TravelAnalyticsResult.Failure -> {
                        updateLoadError(
                            userId = normalizedUserId,
                            error = analyticsResult.error,
                            message = analyticsResult.message
                        )
                    }

                    else -> {
                        val years = (yearsResult as AvailableYearsResult.Success).years
                        val analytics =
                            (analyticsResult as TravelAnalyticsResult.Success).analytics

                        _uiState.update { state ->
                            if (state.userId != normalizedUserId) {
                                state
                            } else {
                                state.copy(
                                    selectedYear = null,
                                    availableYears = years.sortedDescending(),
                                    analytics = analytics,
                                    isLoading = false,
                                    error = null,
                                    errorMessage = null
                                )
                            }
                        }
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                updateLoadError(
                    userId = normalizedUserId,
                    error = TravelAnalyticsError.UNKNOWN,
                    message = exception.message
                )
            }
        }
    }

    fun selectYear(year: Int?) {
        val state = _uiState.value
        if (year != null && year !in state.availableYears) return
        if (year == state.selectedYear && state.error == null) return

        fetchAnalyticsForYear(
            userId = state.userId,
            year = year
        )
    }

    fun retry() {
        val state = _uiState.value
        if (state.isLoading) return

        if (state.availableYears.isEmpty()) {
            load(state.userId)
        } else {
            fetchAnalyticsForYear(
                userId = state.userId,
                year = state.selectedYear
            )
        }
    }

    private fun fetchAnalyticsForYear(userId: String?, year: Int?) {
        fetchJob?.cancel()
        _uiState.update {
            it.copy(
                selectedYear = year,
                analytics = null,
                isLoading = true,
                error = null,
                errorMessage = null
            )
        }

        fetchJob = viewModelScope.launch {
            try {
                when (val result = repository.getTravelAnalytics(userId, year)) {
                    is TravelAnalyticsResult.Success -> {
                        _uiState.update { state ->
                            if (state.userId != userId || state.selectedYear != year) {
                                state
                            } else {
                                state.copy(
                                    analytics = result.analytics,
                                    isLoading = false,
                                    error = null,
                                    errorMessage = null
                                )
                            }
                        }
                    }

                    is TravelAnalyticsResult.Failure -> {
                        setError(userId, result.error, result.message, year)
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (exception: Exception) {
                setError(userId, TravelAnalyticsError.UNKNOWN, exception.message, year)
            }
        }
    }

    private fun updateLoadError(
        userId: String?,
        error: TravelAnalyticsError,
        message: String?
    ) {
        _uiState.update { state ->
            if (state.userId != userId) {
                state
            } else {
                state.copy(
                    analytics = null,
                    isLoading = false,
                    error = error,
                    errorMessage = message
                )
            }
        }
    }

    private fun setError(
        userId: String?,
        error: TravelAnalyticsError,
        message: String?,
        year: Int?
    ) {
        _uiState.update { state ->
            if (state.userId != userId || state.selectedYear != year) {
                state
            } else {
                state.copy(
                    analytics = null,
                    isLoading = false,
                    error = error,
                    errorMessage = message
                )
            }
        }
    }
}
