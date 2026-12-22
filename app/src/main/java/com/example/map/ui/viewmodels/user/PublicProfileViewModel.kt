package com.example.map.ui.viewmodels.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.session.PublicProfileSession
import com.example.map.domain.session.UserSession
import com.example.map.domain.validation.ReportReasonValidator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PublicProfileViewModel
    @Inject
    constructor(
        private val userReportSession: UserSession,
        private val session: PublicProfileSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(PublicProfileUiState())
        val uiState: StateFlow<PublicProfileUiState> = _uiState.asStateFlow()

        private val loadJobs = mutableListOf<Job>()
        private var loadToken = 0
        private var loadedUserId: String? = null

        fun loadProfile(userId: String) {
            if (userId.isBlank()) {
                cancelLoads()
                loadToken++
                loadedUserId = null
                _uiState.value =
                    PublicProfileUiState(
                        profileError = PublicProfileError.UNAVAILABLE,
                    )
                return
            }

            val state = _uiState.value
            if (
                userId == loadedUserId &&
                (state.isLoading || state.isRefreshing || state.profile != null || state.profileError != null)
            ) {
                return
            }

            loadedUserId = userId
            startFullLoad(
                userId = userId,
                reset = true,
                refreshing = false,
            )
        }

        fun refresh() {
            val userId = loadedUserId ?: return
            val state = _uiState.value
            if (state.isLoading || state.isRefreshing) return

            startFullLoad(
                userId = userId,
                reset = false,
                refreshing = true,
            )
        }

        fun retry() {
            val userId = loadedUserId ?: return
            val state = _uiState.value
            if (state.isLoading || state.isRefreshing) return

            if (state.profileError != null || state.profile == null) {
                startFullLoad(
                    userId = userId,
                    reset = false,
                    refreshing = false,
                )
                return
            }

            val reloadTrips = state.tripsError != null
            val reloadCountries = state.countriesError != null
            if (!reloadTrips && !reloadCountries) return

            startSectionLoad(
                userId = userId,
                reloadTrips = reloadTrips,
                reloadCountries = reloadCountries,
            )
        }

        fun openReportDialog() {
            _uiState.update {
                it.copy(
                    isReportDialogVisible = true,
                    reportReason = "",
                    isSubmittingReport = false,
                    reportError = null,
                    reportErrorMessage = null,
                )
            }
        }

        fun dismissReportDialog() {
            if (_uiState.value.isSubmittingReport) return

            _uiState.update {
                it.copy(
                    isReportDialogVisible = false,
                    reportReason = "",
                    reportError = null,
                    reportErrorMessage = null,
                )
            }
        }

        fun onReportReasonChange(value: String) {
            val limitedValue = value.take(ReportReasonValidator.MAX_LENGTH)
            _uiState.update {
                it.copy(
                    reportReason = limitedValue,
                    reportError = null,
                    reportErrorMessage = null,
                )
            }
        }

        fun submitReport(userId: String) {
            val state = _uiState.value
            if (ReportReasonValidator.validate(state.reportReason) != null || state.isSubmittingReport || userId.isBlank()) {
                return
            }

            _uiState.update {
                it.copy(
                    isSubmittingReport = true,
                    reportError = null,
                    reportErrorMessage = null,
                )
            }

            viewModelScope.launch {
                val result =
                    userReportSession.reportUser(
                        userId = userId,
                        reason = state.reportReason.trim(),
                    )

                when (result) {
                    is ReportUserResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isReportDialogVisible = false,
                                reportReason = "",
                                isSubmittingReport = false,
                                reportError = null,
                                reportErrorMessage = null,
                                reportSuccessMessage = "Zgłoszenie zostało wysłane.",
                            )
                        }
                    }

                    is ReportUserResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isSubmittingReport = false,
                                reportError = result.error,
                                reportErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }

        fun consumeSuccessMessage() {
            _uiState.update { it.copy(reportSuccessMessage = null) }
        }

        private fun startFullLoad(
            userId: String,
            reset: Boolean,
            refreshing: Boolean,
        ) {
            cancelLoads()

            val token = ++loadToken

            _uiState.update { current ->
                if (reset) {
                    PublicProfileUiState(
                        isLoadingProfile = true,
                        isRefreshing = refreshing,
                    )
                } else {
                    current.copy(
                        isLoadingProfile = true,
                        isLoadingTrips = false,
                        isLoadingCountries = false,
                        isRefreshing = refreshing,
                        profileError = null,
                        profileErrorMessage = null,
                        tripsError = null,
                        tripsErrorMessage = null,
                        countriesError = null,
                    )
                }
            }

            val job =
                viewModelScope.launch {
                    when (val result = session.getProfile(userId)) {
                        is PublicProfileResult.Failure ->
                            applyProfileFailure(
                                token = token,
                                error = result.error,
                                message = result.message,
                            )

                        is PublicProfileResult.Success -> {
                            val profile = result.profile
                            if (!profile.isPublic) {
                                applyProfileFailure(
                                    token = token,
                                    error = PublicProfileError.UNAVAILABLE,
                                    message = null,
                                )
                            } else {
                                applyIfCurrent(token) { state ->
                                    state.copy(
                                        profile = profile,
                                        isLoadingProfile = false,
                                        isLoadingTrips = true,
                                        isLoadingCountries = true,
                                        profileError = null,
                                        profileErrorMessage = null,
                                    )
                                }
                                coroutineScope {
                                    launch { loadTripsData(userId, token) }
                                    launch { loadCountriesData(userId, token) }
                                }
                            }
                        }
                    }
                }
            loadJobs += job
        }

        private fun startSectionLoad(
            userId: String,
            reloadTrips: Boolean,
            reloadCountries: Boolean,
        ) {
            cancelLoads()

            val token = ++loadToken

            _uiState.update { current ->
                current.copy(
                    isLoadingTrips = reloadTrips,
                    isLoadingCountries = reloadCountries,
                    tripsError = if (reloadTrips) null else current.tripsError,
                    tripsErrorMessage =
                        if (reloadTrips) {
                            null
                        } else {
                            current.tripsErrorMessage
                        },
                    countriesError = if (reloadCountries) null else current.countriesError,
                )
            }

            if (reloadTrips) {
                loadJobs += viewModelScope.launch { loadTripsData(userId, token) }
            }
            if (reloadCountries) {
                loadJobs += viewModelScope.launch { loadCountriesData(userId, token) }
            }
        }

        private fun applyProfileFailure(
            token: Int,
            error: PublicProfileError,
            message: String?,
        ) {
            applyIfCurrent(token) { state ->
                state.copy(
                    profile = null,
                    trips = emptyList(),
                    visitedCountries = emptyList(),
                    isLoadingProfile = false,
                    isLoadingTrips = false,
                    isLoadingCountries = false,
                    isRefreshing = false,
                    profileError = error,
                    profileErrorMessage = message,
                    tripsError = null,
                    tripsErrorMessage = null,
                    countriesError = null,
                )
            }
        }

        private suspend fun loadTripsData(
            userId: String,
            token: Int,
        ) {
            when (val result = session.getTrips(userId)) {
                is PublicTripsResult.Success ->
                    applyIfCurrent(token) { state ->
                        state
                            .copy(
                                trips = result.trips,
                                isLoadingTrips = false,
                                tripsError = null,
                                tripsErrorMessage = null,
                            ).finishRefreshIfIdle()
                    }

                is PublicTripsResult.Failure ->
                    applyIfCurrent(token) { state ->
                        state
                            .copy(
                                isLoadingTrips = false,
                                tripsError = result.error,
                                tripsErrorMessage = result.message,
                            ).finishRefreshIfIdle()
                    }
            }
        }

        private suspend fun loadCountriesData(
            userId: String,
            token: Int,
        ) {
            when (val result = session.getVisitedCountries(userId)) {
                is PublicCountriesResult.Success ->
                    applyIfCurrent(token) { state ->
                        state
                            .copy(
                                visitedCountries = result.countries,
                                isLoadingCountries = false,
                                countriesError = null,
                            ).finishRefreshIfIdle()
                    }

                is PublicCountriesResult.Failure ->
                    applyIfCurrent(token) { state ->
                        state
                            .copy(
                                isLoadingCountries = false,
                                countriesError = result.error,
                            ).finishRefreshIfIdle()
                    }
            }
        }

        private fun cancelLoads() {
            loadJobs.forEach { it.cancel() }
            loadJobs.clear()
        }

        private fun PublicProfileUiState.finishRefreshIfIdle(): PublicProfileUiState =
            if (!isLoadingProfile && !isLoadingTrips && !isLoadingCountries) {
                copy(isRefreshing = false)
            } else {
                this
            }

        private inline fun applyIfCurrent(
            token: Int,
            transform: (PublicProfileUiState) -> PublicProfileUiState,
        ) {
            if (token != loadToken) return
            _uiState.update(transform)
        }
    }
