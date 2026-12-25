package com.example.map.ui.viewmodels.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.session.TripSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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
        private var deleteJob: Job? = null

        fun loadTrip(tripId: String) {
            loadJob?.cancel()

            _uiState.value = TripDetailsUiState(isLoading = true)

            loadJob =
                viewModelScope.launch {
                    try {
                        _uiState.value = fetchTrip(tripId)
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (exception: Exception) {
                        _uiState.value =
                            TripDetailsUiState(
                                errorMessage =
                                    exception.message
                                        ?: "Nie udało się pobrać szczegółów podróży.",
                            )
                    }
                }
        }

        fun refresh() {
            val tripId = _uiState.value.trip?.id ?: return
            if (loadJob?.isActive == true || _uiState.value.isDeleting || _uiState.value.isDeleted) return

            loadJob =
                viewModelScope.launch {
                    try {
                        val refreshed = fetchTrip(tripId)
                        _uiState.update { refreshed.copy(deleteErrorMessage = it.deleteErrorMessage) }
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (_: Exception) {
                        Unit
                    }
                }
        }

        fun deleteTrip() {
            val tripId = _uiState.value.trip?.id ?: return
            if (deleteJob?.isActive == true || _uiState.value.isDeleted) return

            loadJob?.cancel()
            _uiState.update { it.copy(isDeleting = true, deleteErrorMessage = null) }

            deleteJob =
                viewModelScope.launch {
                    try {
                        tripSession.deleteTrip(tripId)
                        _uiState.update { it.copy(isDeleting = false, isDeleted = true) }
                    } catch (exception: CancellationException) {
                        throw exception
                    } catch (_: Exception) {
                        _uiState.update {
                            it.copy(
                                isDeleting = false,
                                deleteErrorMessage = "Nie udało się usunąć podróży. Spróbuj ponownie.",
                            )
                        }
                    }
                }
        }

        fun dismissDeleteError() {
            _uiState.update { it.copy(deleteErrorMessage = null) }
        }

        private suspend fun fetchTrip(tripId: String): TripDetailsUiState {
            val trip = tripSession.getTripDetails(tripId)
            val routeSegments = tripSession.getRouteSegmentsOrNull(trip)

            return TripDetailsUiState(
                trip = trip,
                routeSegments = routeSegments.orEmpty(),
                isRouteLoadFailed = routeSegments == null,
            )
        }
    }
