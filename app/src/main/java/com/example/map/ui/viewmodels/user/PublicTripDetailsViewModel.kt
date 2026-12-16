package com.example.map.ui.viewmodels.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.session.PublicProfileSession
import com.example.map.ui.viewmodels.trip.TripDetailsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PublicTripDetailsViewModel
    @Inject
    constructor(
        private val session: PublicProfileSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TripDetailsUiState())
        val uiState: StateFlow<TripDetailsUiState> = _uiState.asStateFlow()

        private var loadJob: Job? = null
        private var userId: String? = null
        private var tripId: String? = null

        fun loadTrip(
            userId: String,
            tripId: String,
        ) {
            this.userId = userId
            this.tripId = tripId

            loadJob?.cancel()

            if (userId.isBlank() || tripId.isBlank()) {
                _uiState.value =
                    TripDetailsUiState(
                        errorMessage = "Nie znaleziono podróży.",
                    )
                return
            }

            _uiState.value = TripDetailsUiState(isLoading = true)

            loadJob =
                viewModelScope.launch {
                    when (val result = session.getTrips(userId)) {
                        is PublicTripsResult.Success -> {
                            val trip = result.trips.firstOrNull { it.id == tripId }
                            _uiState.value =
                                if (trip == null) {
                                    TripDetailsUiState(
                                        errorMessage = "Nie znaleziono podróży.",
                                    )
                                } else {
                                    TripDetailsUiState(
                                        trip = trip.toDetails(),
                                        routeSegments = trip.toRouteSegments(),
                                        totalDistanceKm = trip.totalDistanceKm,
                                    )
                                }
                        }

                        is PublicTripsResult.Failure -> {
                            _uiState.value =
                                TripDetailsUiState(
                                    errorMessage = result.error.toUserMessage(result.message),
                                )
                        }
                    }
                }
        }

        fun retry() {
            val userId = userId ?: return
            val tripId = tripId ?: return
            loadTrip(userId, tripId)
        }
    }
