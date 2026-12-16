package com.example.map.ui.viewmodels.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.user.PublicCountriesResult
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.session.PublicProfileSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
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
        private val session: PublicProfileSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(PublicProfileUiState())
        val uiState: StateFlow<PublicProfileUiState> = _uiState.asStateFlow()

        private val loadJobs = mutableListOf<Job>()
        private var loadToken = 0
        private var loadedUserId: String? = null

        fun loadProfile(userId: String) {
            if (userId.isBlank()) {
                loadJobs.forEach { it.cancel() }
                loadJobs.clear()
                loadToken++
                loadedUserId = null
                _uiState.value =
                    PublicProfileUiState(
                        profileError = PublicProfileError.UNAVAILABLE,
                    )
                return
            }

            if (userId == loadedUserId && _uiState.value.isLoading) return

            loadedUserId = userId
            startLoad(
                userId = userId,
                loadProfile = true,
                loadTrips = true,
                loadCountries = true,
                reset = true,
            )
        }

        fun retry() {
            val userId = loadedUserId ?: return
            val state = _uiState.value

            val reloadProfile =
                state.profileError != null ||
                    state.profile == null ||
                    state.isLoadingProfile
            val reloadTrips = state.tripsError != null || state.isLoadingTrips
            val reloadCountries =
                state.countriesError != null ||
                    state.isLoadingCountries

            if (!reloadProfile && !reloadTrips && !reloadCountries) return

            startLoad(
                userId = userId,
                loadProfile = reloadProfile,
                loadTrips = reloadTrips,
                loadCountries = reloadCountries,
                reset = false,
            )
        }

        private fun startLoad(
            userId: String,
            loadProfile: Boolean,
            loadTrips: Boolean,
            loadCountries: Boolean,
            reset: Boolean,
        ) {
            loadJobs.forEach { it.cancel() }
            loadJobs.clear()

            val token = ++loadToken

            _uiState.update { current ->
                if (reset) {
                    PublicProfileUiState(
                        isLoadingProfile = loadProfile,
                        isLoadingTrips = loadTrips,
                        isLoadingCountries = loadCountries,
                    )
                } else {
                    current.copy(
                        isLoadingProfile = loadProfile,
                        isLoadingTrips = loadTrips,
                        isLoadingCountries = loadCountries,
                        profileError = if (loadProfile) null else current.profileError,
                        profileErrorMessage =
                            if (loadProfile) {
                                null
                            } else {
                                current.profileErrorMessage
                            },
                        tripsError = if (loadTrips) null else current.tripsError,
                        tripsErrorMessage =
                            if (loadTrips) {
                                null
                            } else {
                                current.tripsErrorMessage
                            },
                        countriesError = if (loadCountries) null else current.countriesError,
                    )
                }
            }

            if (loadProfile) {
                loadJobs += viewModelScope.launch { loadProfileData(userId, token) }
            }
            if (loadTrips) {
                loadJobs += viewModelScope.launch { loadTripsData(userId, token) }
            }
            if (loadCountries) {
                loadJobs += viewModelScope.launch { loadCountriesData(userId, token) }
            }
        }

        private suspend fun loadProfileData(
            userId: String,
            token: Int,
        ) {
            when (val result = session.getProfile(userId)) {
                is PublicProfileResult.Success ->
                    applyIfCurrent(token) { state ->
                        state.copy(
                            profile = result.profile,
                            isLoadingProfile = false,
                            profileError = null,
                            profileErrorMessage = null,
                        )
                    }

                is PublicProfileResult.Failure ->
                    applyIfCurrent(token) { state ->
                        state.copy(
                            isLoadingProfile = false,
                            profileError = result.error,
                            profileErrorMessage = result.message,
                        )
                    }
            }
        }

        private suspend fun loadTripsData(
            userId: String,
            token: Int,
        ) {
            when (val result = session.getTrips(userId)) {
                is PublicTripsResult.Success ->
                    applyIfCurrent(token) { state ->
                        state.copy(
                            trips = result.trips,
                            isLoadingTrips = false,
                            tripsError = null,
                            tripsErrorMessage = null,
                        )
                    }

                is PublicTripsResult.Failure ->
                    applyIfCurrent(token) { state ->
                        state.copy(
                            isLoadingTrips = false,
                            tripsError = result.error,
                            tripsErrorMessage = result.message,
                        )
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
                        state.copy(
                            visitedCountries = result.countries,
                            isLoadingCountries = false,
                            countriesError = null,
                        )
                    }

                is PublicCountriesResult.Failure ->
                    applyIfCurrent(token) { state ->
                        state.copy(
                            isLoadingCountries = false,
                            countriesError = result.error,
                        )
                    }
            }
        }

        private inline fun applyIfCurrent(
            token: Int,
            transform: (PublicProfileUiState) -> PublicProfileUiState,
        ) {
            if (token != loadToken) return
            _uiState.update(transform)
        }
    }
