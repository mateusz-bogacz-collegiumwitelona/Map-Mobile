package com.example.map.ui.viewmodels.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.session.TripSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneOffset
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class TripManagerViewModel
    @Inject
    constructor(
        private val tripSession: TripSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(TripManagerUiState())
        val uiState = _uiState.asStateFlow()

        private val placeQueryFlow = MutableStateFlow("")
        private var placeSearchJob: Job? = null
        private var placeResolveJob: Job? = null

        init {
            observePlaceQuery()
        }

        fun loadTrip(tripId: String?) {
            if (tripId == null) {
                loadedTripId = null
                nextSegmentId = 2L
                _uiState.value = TripManagerUiState()
                return
            }

            if (loadedTripId == tripId) return

            loadedTripId = tripId
            _uiState.value =
                TripManagerUiState(
                    tripId = tripId,
                    isLoadingTrip = true,
                )

            viewModelScope.launch {
                try {
                    val details = tripSession.getTripDetails(tripId)
                    val routeSegments =
                        try {
                            tripSession
                                .getTripRoutes(
                                    year =
                                        Instant
                                            .ofEpochMilli(details.draft.startDateMillis)
                                            .atZone(ZoneOffset.UTC)
                                            .year,
                                ).firstOrNull { it.tripId == details.id }
                                ?.segments
                                .orEmpty()
                        } catch (routeException: CancellationException) {
                            throw routeException
                        } catch (_: Exception) {
                            emptyList()
                        }
                    nextSegmentId = (details.draft.segments.size + 1).toLong()

                    _uiState.value =
                        TripManagerUiState(
                            tripId = details.id,
                            title = details.draft.title,
                            description = details.draft.description.orEmpty(),
                            startDateMillis = details.draft.startDateMillis,
                            hasEndDate = details.draft.endDateMillis != null,
                            endDateMillis = details.draft.endDateMillis,
                            segments = details.draft.segments,
                            routeSegments = routeSegments,
                            isLoadingTrip = false,
                        )
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    _uiState.update {
                        it.copy(
                            isLoadingTrip = false,
                            errorMessage =
                                exception.message
                                    ?: "Nie udało się pobrać danych podróży.",
                        )
                    }
                }
            }
        }

        private var nextSegmentId = 2L
        private var loadedTripId: String? = null

        fun onTitleChange(value: String) {
            _uiState.update { it.copy(title = value, errorMessage = null) }
        }

        fun onDescriptionChange(value: String) {
            _uiState.update { it.copy(description = value, errorMessage = null) }
        }

        fun onStartDateSelected(value: Long) {
            _uiState.update {
                it.copy(startDateMillis = value, errorMessage = null)
            }
        }

        fun onEndDateEnabledChange(enabled: Boolean) {
            _uiState.update {
                it.copy(
                    hasEndDate = enabled,
                    endDateMillis = if (enabled) it.endDateMillis else null,
                    errorMessage = null,
                )
            }
        }

        fun onEndDateSelected(value: Long) {
            _uiState.update {
                it.copy(endDateMillis = value, errorMessage = null)
            }
        }

        fun addSegment() {
            _uiState.update { state ->
                val previousDestination = state.segments.lastOrNull()?.destination

                state.copy(
                    segments =
                        state.segments +
                            TripSegmentDraft(
                                id = nextSegmentId++,
                                origin = previousDestination,
                            ),
                    errorMessage = null,
                )
            }
        }

        fun moveSegment(
            fromIndex: Int,
            toIndex: Int,
        ) {
            _uiState.update { state ->
                if (
                    fromIndex !in state.segments.indices ||
                    toIndex !in state.segments.indices ||
                    fromIndex == toIndex
                ) {
                    return@update state
                }

                val reorderedSegments = state.segments.toMutableList()
                val segment = reorderedSegments.removeAt(fromIndex)
                reorderedSegments.add(toIndex, segment)

                state.copy(
                    segments = reorderedSegments,
                    errorMessage = null,
                )
            }
        }

        fun removeSegment(segmentId: Long) {
            _uiState.update { state ->
                if (state.segments.size <= 1) return@update state

                state.copy(
                    segments = state.segments.filterNot { it.id == segmentId },
                    activePlaceSegmentId =
                        state.activePlaceSegmentId
                            .takeUnless { it == segmentId },
                    errorMessage = null,
                )
            }
        }

        fun onTransportTypeChange(
            segmentId: Long,
            transportType: TripTransportType,
        ) {
            _uiState.update { state ->
                val changedSegment =
                    state.segments.firstOrNull {
                        it.id == segmentId
                    } ?: return@update state

                if (changedSegment.transportType == transportType) {
                    return@update state
                }

                val updatedRoutes =
                    changedSegment.serverSegmentId?.let { serverId ->
                        state.routeSegments.filterNot { it.segmentId == serverId }
                    } ?: state.routeSegments

                state.copy(
                    segments =
                        state.segments.map { segment ->
                            if (segment.id == segmentId) {
                                segment.copy(transportType = transportType)
                            } else {
                                segment
                            }
                        },
                    routeSegments = updatedRoutes,
                    errorMessage = null,
                )
            }
        }

        fun openPlacePicker(
            segmentId: Long,
            isOrigin: Boolean,
        ) {
            placeResolveJob?.cancel()
            placeQueryFlow.value = ""

            _uiState.update {
                it.copy(
                    activePlaceSegmentId = segmentId,
                    activePlaceIsOrigin = isOrigin,
                    placeQuery = "",
                    placeResults = emptyList(),
                    placeSearchError = null,
                    isSearchingPlaces = false,
                    isResolvingPlace = false,
                )
            }
        }

        fun closePlacePicker() {
            placeResolveJob?.cancel()
            placeQueryFlow.value = ""

            _uiState.update {
                it.copy(
                    activePlaceSegmentId = null,
                    placeQuery = "",
                    placeResults = emptyList(),
                    isSearchingPlaces = false,
                    isResolvingPlace = false,
                    placeSearchError = null,
                )
            }
        }

        fun onPlaceQueryChange(value: String) {
            _uiState.update {
                it.copy(
                    placeQuery = value,
                    placeResults = emptyList(),
                    placeSearchError = null,
                    isSearchingPlaces = false,
                )
            }

            val query = value.trim()

            if (query.length > MAX_QUERY_LENGTH) {
                _uiState.update {
                    it.copy(placeSearchError = PlaceSearchError.INVALID_QUERY)
                }
                placeQueryFlow.value = ""
                return
            }

            placeQueryFlow.value = value
        }

        fun selectPlace(place: PlaceOption) {
            if (_uiState.value.isResolvingPlace) return

            placeResolveJob?.cancel()
            _uiState.update {
                it.copy(isResolvingPlace = true, placeSearchError = null)
            }

            placeResolveJob =
                viewModelScope.launch {
                    when (val result = tripSession.resolvePlace(place)) {
                        is PlaceResolutionResult.Success -> {
                            applySelectedPlace(result.place)
                            placeQueryFlow.value = ""
                            _uiState.update { it.copy(isResolvingPlace = false) }
                        }

                        is PlaceResolutionResult.Failure -> {
                            _uiState.update {
                                it.copy(
                                    isResolvingPlace = false,
                                    placeSearchError = result.error,
                                )
                            }
                        }
                    }
                }
        }

        private fun observePlaceQuery() {
            placeSearchJob?.cancel()
            placeSearchJob =
                viewModelScope.launch {
                    placeQueryFlow
                        .debounce(SEARCH_DEBOUNCE_MILLIS)
                        .mapLatest { rawQuery ->
                            val query = rawQuery.trim()

                            if (query.length < MIN_QUERY_LENGTH) {
                                _uiState.update {
                                    it.copy(
                                        isSearchingPlaces = false,
                                        placeResults = emptyList(),
                                    )
                                }
                                return@mapLatest
                            }

                            _uiState.update {
                                it.copy(
                                    isSearchingPlaces = true,
                                    placeSearchError = null,
                                )
                            }

                            when (val result = tripSession.searchPlaces(query)) {
                                is PlaceSearchResult.Success ->
                                    applySearchResult(query, result.places)

                                PlaceSearchResult.Empty ->
                                    applySearchResult(query, emptyList())

                                is PlaceSearchResult.Failure ->
                                    applySearchFailure(query, result.error)
                            }
                        }.collect()
                }
        }

        private fun applySearchResult(
            query: String,
            places: List<PlaceOption>,
        ) {
            if (!isCurrentQuery(query)) return

            _uiState.update {
                it.copy(
                    isSearchingPlaces = false,
                    placeResults = places,
                )
            }
        }

        private fun applySearchFailure(
            query: String,
            error: PlaceSearchError,
        ) {
            if (!isCurrentQuery(query)) return

            _uiState.update {
                it.copy(
                    isSearchingPlaces = false,
                    placeResults = emptyList(),
                    placeSearchError = error,
                )
            }
        }

        private fun isCurrentQuery(query: String): Boolean = _uiState.value.placeQuery.trim() == query

        private fun applySelectedPlace(place: PlaceOption) {
            _uiState.update { state ->
                val segmentIndex =
                    state.segments.indexOfFirst {
                        it.id == state.activePlaceSegmentId
                    }

                if (segmentIndex < 0) {
                    return@update state.copy(activePlaceSegmentId = null)
                }

                val updated = state.segments.toMutableList()
                val current = updated[segmentIndex]

                if (state.activePlaceIsOrigin) {
                    updated[segmentIndex] = current.copy(origin = place)
                } else {
                    val oldDestination = current.destination
                    updated[segmentIndex] = current.copy(destination = place)

                    val nextIndex = segmentIndex + 1
                    if (
                        nextIndex < updated.size &&
                        (
                            updated[nextIndex].origin == null ||
                                updated[nextIndex].origin == oldDestination
                        )
                    ) {
                        updated[nextIndex] = updated[nextIndex].copy(origin = place)
                    }
                }
                val changedServerSegmentIds =
                    state.segments
                        .zip(updated)
                        .mapNotNull { (before, after) ->
                            val placesChanged =
                                before.origin?.id != after.origin?.id ||
                                    before.destination?.id != after.destination?.id

                            if (placesChanged) before.serverSegmentId else null
                        }.toSet()

                state.copy(
                    segments = updated,
                    activePlaceSegmentId = null,
                    placeQuery = "",
                    placeResults = emptyList(),
                    placeSearchError = null,
                    errorMessage = null,
                    routeSegments =
                        state.routeSegments.filterNot {
                            it.segmentId in changedServerSegmentIds
                        },
                )
            }
        }

        fun saveTrip() {
            val state = _uiState.value
            val validationError = state.validationError

            if (validationError != null) {
                _uiState.update { it.copy(errorMessage = validationError) }
                return
            }

            val draft =
                TripDraft(
                    title = state.title.trim(),
                    description = state.description.trim().ifBlank { null },
                    startDateMillis = state.startDateMillis!!,
                    endDateMillis = if (state.hasEndDate) state.endDateMillis else null,
                    segments = state.segments,
                )

            _uiState.update { it.copy(isSaving = true, errorMessage = null) }

            viewModelScope.launch {
                try {
                    if (state.tripId == null) {
                        tripSession.createTrip(draft)
                    } else {
                        tripSession.updateTrip(state.tripId, draft)
                    }
                    _uiState.update {
                        it.copy(isSaving = false, isSaved = true)
                    }
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    _uiState.update {
                        it.copy(
                            isSaving = false,
                            errorMessage =
                                exception.message
                                    ?: "Nie udało się zapisać podróży.",
                        )
                    }
                }
            }
        }

        private companion object {
            const val SEARCH_DEBOUNCE_MILLIS = 300L
            const val MIN_QUERY_LENGTH = 2
            const val MAX_QUERY_LENGTH = 100
        }
    }
