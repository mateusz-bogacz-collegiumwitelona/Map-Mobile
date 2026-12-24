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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TravelAnalyticsViewModel
    @Inject
    constructor(
        private val repository: TravelAnalyticsRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TravelAnalyticsUiState())
        val uiState = _uiState.asStateFlow()

        private var analyticsJob: Job? = null
        private var yearsJob: Job? = null
        private var analyticsRequestId = 0L
        private var yearsRequestId = 0L
        private var hasStartedLoad = false

        fun load(userId: String? = null) {
            val normalizedUserId = userId?.trim()?.takeIf { it.isNotEmpty() }
            val state = _uiState.value

            if (hasStartedLoad && state.userId == normalizedUserId) {
                if (!state.isLoading) {
                    launchAnalyticsRequest(
                        userId = normalizedUserId,
                        year = state.selectedYear,
                    )
                }
                return
            }

            hasStartedLoad = true
            analyticsJob?.cancel()
            yearsJob?.cancel()
            analyticsRequestId++
            yearsRequestId++

            _uiState.value =
                TravelAnalyticsUiState(
                    userId = normalizedUserId,
                    selectedYear = null,
                    isLoading = true,
                    isLoadingYears = true,
                )

            launchAnalyticsRequest(
                userId = normalizedUserId,
                year = null,
            )
            launchYearsRequest(normalizedUserId)
        }

        fun selectYear(year: Int?) {
            val state = _uiState.value
            if (year != null && year !in state.availableYears) return
            if (year == state.selectedYear && state.error == null) return

            launchAnalyticsRequest(
                userId = state.userId,
                year = year,
            )
        }

        fun retry() {
            val state = _uiState.value
            if (state.isLoading) return
            if (state.error == null && state.analytics != null) return

            launchAnalyticsRequest(
                userId = state.userId,
                year = state.selectedYear,
            )
        }

        fun retryYears() {
            val state = _uiState.value
            if (state.isLoadingYears) return

            launchYearsRequest(state.userId)
        }

        private fun launchAnalyticsRequest(
            userId: String?,
            year: Int?,
        ) {
            analyticsJob?.cancel()
            val requestId = ++analyticsRequestId

            _uiState.update { state ->
                if (state.userId != userId) {
                    state
                } else {
                    state.copy(
                        selectedYear = year,
                        analytics = null,
                        isLoading = true,
                        error = null,
                        errorMessage = null,
                    )
                }
            }

            analyticsJob =
                viewModelScope.launch {
                    try {
                        when (val result = repository.getTravelAnalytics(userId, year)) {
                            is TravelAnalyticsResult.Success -> {
                                _uiState.update { state ->
                                    if (state.userId != userId || analyticsRequestId != requestId) {
                                        state
                                    } else {
                                        state.copy(
                                            analytics = result.analytics,
                                            isLoading = false,
                                            error = null,
                                            errorMessage = null,
                                        )
                                    }
                                }
                            }

                            is TravelAnalyticsResult.Failure -> {
                                applyAnalyticsError(
                                    userId = userId,
                                    requestId = requestId,
                                    error = result.error,
                                    message = result.message,
                                )
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (exception: Exception) {
                        applyAnalyticsError(
                            userId = userId,
                            requestId = requestId,
                            error = TravelAnalyticsError.UNKNOWN,
                            message = exception.message,
                        )
                    }
                }
        }

        private fun launchYearsRequest(userId: String?) {
            yearsJob?.cancel()
            val requestId = ++yearsRequestId

            _uiState.update { state ->
                if (state.userId != userId) {
                    state
                } else {
                    state.copy(
                        isLoadingYears = true,
                        yearsError = null,
                        yearsErrorMessage = null,
                    )
                }
            }

            yearsJob =
                viewModelScope.launch {
                    try {
                        when (val result = repository.getAvailableYears(userId)) {
                            is AvailableYearsResult.Success -> {
                                _uiState.update { state ->
                                    if (state.userId != userId || yearsRequestId != requestId) {
                                        state
                                    } else {
                                        state.copy(
                                            availableYears = result.years.sortedDescending(),
                                            isLoadingYears = false,
                                            yearsError = null,
                                            yearsErrorMessage = null,
                                        )
                                    }
                                }
                            }

                            is AvailableYearsResult.Failure -> {
                                applyYearsError(
                                    userId = userId,
                                    requestId = requestId,
                                    error = result.error,
                                    message = result.message,
                                )
                            }
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (exception: Exception) {
                        applyYearsError(
                            userId = userId,
                            requestId = requestId,
                            error = TravelAnalyticsError.UNKNOWN,
                            message = exception.message,
                        )
                    }
                }
        }

        private fun applyAnalyticsError(
            userId: String?,
            requestId: Long,
            error: TravelAnalyticsError,
            message: String?,
        ) {
            _uiState.update { state ->
                if (state.userId != userId || analyticsRequestId != requestId) {
                    state
                } else {
                    state.copy(
                        analytics = null,
                        isLoading = false,
                        error = error,
                        errorMessage = message,
                    )
                }
            }
        }

        private fun applyYearsError(
            userId: String?,
            requestId: Long,
            error: TravelAnalyticsError,
            message: String?,
        ) {
            _uiState.update { state ->
                if (state.userId != userId || yearsRequestId != requestId) {
                    state
                } else {
                    state.copy(
                        isLoadingYears = false,
                        yearsError = error,
                        yearsErrorMessage = message,
                    )
                }
            }
        }
    }
