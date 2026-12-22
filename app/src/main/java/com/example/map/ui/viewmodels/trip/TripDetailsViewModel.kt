package com.example.map.ui.viewmodels.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.session.TripSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset
import javax.inject.Inject

@HiltViewModel
class TripDetailsViewModel
    @Inject
    constructor(
        private val tripSession: TripSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TripDetailsUiState())
        val uiState = _uiState.asStateFlow()

        private var loadJob: Job? = null

        fun loadTrip(
            tripId: String,
            totalDistanceKm: Double,
        ) {
            loadJob?.cancel()

            _uiState.value =
                TripDetailsUiState(
                    totalDistanceKm = totalDistanceKm,
                    isLoading = true,
                )

            loadJob =
                viewModelScope.launch {
                    try {
                        val trip = tripSession.getTripDetails(tripId)
                        var isRouteLoadFailed = false
                        val routeSegments =
                            try {
                                tripSession
                                    .getTripRoutes(
                                        year =
                                            Instant
                                                .ofEpochMilli(trip.draft.startDateMillis)
                                                .atZone(ZoneOffset.UTC)
                                                .year,
                                    ).firstOrNull { it.tripId == tripId }
                                    ?.segments
                                    .orEmpty()
                            } catch (routeException: CancellationException) {
                                throw routeException
                            } catch (_: Exception) {
                                isRouteLoadFailed = true
                                emptyList()
                            }

                        _uiState.value =
                            TripDetailsUiState(
                                trip = trip,
                                routeSegments = routeSegments,
                                isRouteLoadFailed = isRouteLoadFailed,
                                totalDistanceKm = totalDistanceKm,
                            )
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        _uiState.value =
                            TripDetailsUiState(
                                totalDistanceKm = totalDistanceKm,
                                errorMessage =
                                    exception.message
                                        ?: "Nie udało się pobrać szczegółów podróży.",
                            )
                    }
                }
        }
    }
