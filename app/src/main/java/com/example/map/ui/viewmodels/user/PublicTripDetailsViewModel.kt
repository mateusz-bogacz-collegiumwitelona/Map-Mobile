package com.example.map.ui.viewmodels.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.user.PublicTripDetailsResult
import com.example.map.domain.model.user.PublicTripsResult
import com.example.map.domain.session.PublicProfileSession
import com.example.map.ui.viewmodels.trip.TripDetailsUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset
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
                    when (val result = session.getTripDetails(tripId)) {
                        is PublicTripDetailsResult.Success -> {
                            val trip = result.trip
                            val routeSegments = loadRouteSegmentsOrNull(userId, tripId, trip)
                            _uiState.value =
                                TripDetailsUiState(
                                    trip = trip,
                                    routeSegments = routeSegments.orEmpty(),
                                    isRouteLoadFailed = routeSegments == null,
                                    totalDistanceKm = trip.segmentDetails.sumOf { it.distanceKm },
                                )
                        }

                        is PublicTripDetailsResult.Failure -> {
                            _uiState.value =
                                TripDetailsUiState(
                                    errorMessage = result.error.toUserMessage(result.message),
                                )
                        }
                    }
                }
        }

        private suspend fun loadRouteSegmentsOrNull(
            userId: String,
            tripId: String,
            trip: TripDetails,
        ): List<TripRouteSegment>? =
            try {
                val year =
                    Instant
                        .ofEpochMilli(trip.draft.startDateMillis)
                        .atZone(ZoneOffset.UTC)
                        .year
                when (val result = session.getTrips(userId, year)) {
                    is PublicTripsResult.Success ->
                        result.trips
                            .firstOrNull { it.id == tripId }
                            ?.toRouteSegments()
                            .orEmpty()

                    is PublicTripsResult.Failure -> null
                }
            } catch (exception: CancellationException) {
                throw exception
            } catch (_: Exception) {
                null
            }

        fun retry() {
            val userId = userId ?: return
            val tripId = tripId ?: return
            loadTrip(userId, tripId)
        }
    }
