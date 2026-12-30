package com.example.map.ui.viewmodels.travelmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.travelmap.TravelMapResult
import com.example.map.domain.repository.CountryShapesRepository
import com.example.map.domain.repository.TravelMapRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TravelMapViewModel
    @Inject
    constructor(
        private val travelMapRepository: TravelMapRepository,
        private val countryShapesRepository: CountryShapesRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TravelMapUiState())
        val uiState = _uiState.asStateFlow()

        private var mapJob: Job? = null
        private var yearsJob: Job? = null
        private var mapRequestId = 0L
        private var hasStartedLoad = false
        private var loadedYear: Int? = null
        private var hasLoadedMap = false

        fun load(
            userId: String? = null,
            year: Int? = null,
            includeYears: Boolean = false,
        ) {
            val normalizedUserId = userId?.trim()?.takeIf { it.isNotEmpty() }
            val state = _uiState.value
            val isSameUser = hasStartedLoad && state.userId == normalizedUserId

            if (isSameUser && state.year == year && state.isLoading) return

            if (!isSameUser) {
                hasStartedLoad = true
                hasLoadedMap = false
                yearsJob?.cancel()
                _uiState.value = TravelMapUiState(userId = normalizedUserId, year = year)
            }

            launchMapRequest(userId = normalizedUserId, year = year)

            if (includeYears && year != null && _uiState.value.availableYears.isEmpty() && yearsJob?.isActive != true) {
                launchYearsRequest(normalizedUserId)
            }
        }

        fun open(
            userId: String?,
            initialYear: Int?,
        ) {
            val normalizedUserId = userId?.trim()?.takeIf { it.isNotEmpty() }
            val state = _uiState.value
            val year = if (hasStartedLoad && state.userId == normalizedUserId) state.year else initialYear

            load(userId = normalizedUserId, year = year, includeYears = true)
        }

        fun selectYear(year: Int?) {
            val state = _uiState.value
            if (!hasStartedLoad) return
            if (year != null && year !in state.availableYears) return
            if (year == state.year && state.error == null) return

            launchMapRequest(userId = state.userId, year = year)
        }

        fun retry() {
            val state = _uiState.value
            if (!hasStartedLoad || state.isLoading) return

            launchMapRequest(userId = state.userId, year = state.year)
        }

        private fun launchMapRequest(
            userId: String?,
            year: Int?,
        ) {
            mapJob?.cancel()
            val requestId = ++mapRequestId

            _uiState.update { state ->
                state.copy(year = year, isLoading = true, error = null, errorMessage = null)
            }

            mapJob =
                viewModelScope.launch {
                    val result = travelMapRepository.getTravelMap(userId = userId, year = year)
                    val shapes =
                        if (result is TravelMapResult.Success) {
                            countryShapesRepository.getCountryShapes(result.travelMap.countries.map { it.isoCode })
                        } else {
                            emptyList()
                        }

                    if (requestId != mapRequestId || _uiState.value.userId != userId) return@launch

                    when (result) {
                        is TravelMapResult.Success -> {
                            hasLoadedMap = true
                            loadedYear = year
                            _uiState.update { state ->
                                state.copy(
                                    travelMap = result.travelMap,
                                    countryShapes = shapes,
                                    availableYears = if (year == null) result.travelMap.tripYears else state.availableYears,
                                    isLoading = false,
                                )
                            }
                        }

                        is TravelMapResult.Failure -> {
                            val keepsShownMap = hasLoadedMap && loadedYear == year
                            _uiState.update { state ->
                                if (keepsShownMap) {
                                    state.copy(isLoading = false)
                                } else {
                                    state.copy(
                                        travelMap = null,
                                        countryShapes = emptyList(),
                                        isLoading = false,
                                        error = result.error,
                                        errorMessage = result.message,
                                    )
                                }
                            }
                            if (!keepsShownMap) hasLoadedMap = false
                        }
                    }
                }
        }

        private fun launchYearsRequest(userId: String?) {
            yearsJob =
                viewModelScope.launch {
                    val result = travelMapRepository.getTravelMap(userId = userId, year = null)
                    if (_uiState.value.userId != userId) return@launch

                    val years = (result as? TravelMapResult.Success)?.travelMap?.tripYears
                    _uiState.update { state ->
                        when {
                            state.availableYears.isNotEmpty() -> state
                            !years.isNullOrEmpty() -> state.copy(availableYears = years)
                            else -> state.copy(availableYears = listOfNotNull(state.year))
                        }
                    }
                }
        }
    }
