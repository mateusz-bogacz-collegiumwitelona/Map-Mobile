package com.example.map.ui.viewmodels.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TownNameResult
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripSaveError
import com.example.map.domain.model.trip.TripSaveResult
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.model.trip.TripWaypoint
import com.example.map.domain.session.TripSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
        private var waypointNamesJob: Job? = null

        init {
            observePlaceQuery()
        }

        fun loadTrip(tripId: String?) {
            if (tripId == null) {
                waypointNamesJob?.cancel()
                loadedTripId = null
                nextSegmentId = 2L
                _uiState.value = TripManagerUiState()
                return
            }

            if (loadedTripId == tripId) return

            waypointNamesJob?.cancel()
            loadedTripId = tripId
            _uiState.value =
                TripManagerUiState(
                    tripId = tripId,
                    isLoadingTrip = true,
                )

            viewModelScope.launch {
                try {
                    val details = tripSession.getTripDetails(tripId)
                    var isRouteLoadFailed = false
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
                            isRouteLoadFailed = true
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
                            isRouteLoadFailed = isRouteLoadFailed,
                            isLoadingTrip = false,
                        )
                    loadWaypointNames()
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

        private fun loadWaypointNames() {
            val points =
                _uiState.value.segments
                    .flatMap { it.waypoints }
                    .map { it.point }
                    .distinct()

            waypointNamesJob =
                viewModelScope.launch {
                    for (point in points) {
                        when (val result = tripSession.findTownName(point)) {
                            is TownNameResult.Success -> nameWaypointsAt(point, result.name)
                            TownNameResult.Empty -> Unit
                            TownNameResult.Failure -> break
                        }
                        delay(TOWN_LOOKUP_DELAY_MILLIS)
                    }
                }
        }

        private fun nameWaypointsAt(
            point: GeoPoint,
            name: String,
        ) {
            _uiState.update { state ->
                state.copy(
                    segments =
                        state.segments.map { segment ->
                            segment.copy(
                                waypoints =
                                    segment.waypoints.map { waypoint ->
                                        if (waypoint.point == point && waypoint.name == null) {
                                            waypoint.copy(name = name)
                                        } else {
                                            waypoint
                                        }
                                    },
                            )
                        },
                )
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

                val updatedSegment = changedSegment.copy(transportType = transportType)

                state.withChangedRoute(
                    if (updatedSegment.allowsWaypoints) {
                        updatedSegment
                    } else {
                        updatedSegment.copy(waypoints = emptyList())
                    },
                )
            }
        }

        fun moveWaypoint(
            segmentId: Long,
            fromIndex: Int,
            toIndex: Int,
        ) {
            updateWaypoints(segmentId) { waypoints ->
                if (fromIndex !in waypoints.indices || toIndex !in waypoints.indices) {
                    return@updateWaypoints waypoints
                }

                waypoints.toMutableList().apply { add(toIndex, removeAt(fromIndex)) }
            }
        }

        fun removeWaypoint(
            segmentId: Long,
            waypointId: Long,
        ) {
            updateWaypoints(segmentId) { waypoints ->
                waypoints.filterNot { it.id == waypointId }
            }
        }

        private fun updateWaypoints(
            segmentId: Long,
            transform: (List<TripWaypoint>) -> List<TripWaypoint>,
        ) {
            _uiState.update { state ->
                val segment =
                    state.segments.firstOrNull { it.id == segmentId }
                        ?: return@update state
                val waypoints = transform(segment.waypoints)

                if (waypoints == segment.waypoints) return@update state

                state.withChangedRoute(segment.copy(waypoints = waypoints))
            }
        }

        private fun TripManagerUiState.withChangedRoute(changedSegment: TripSegmentDraft): TripManagerUiState =
            copy(
                segments = segments.map { if (it.id == changedSegment.id) changedSegment else it },
                errorMessage = null,
            ).withoutSavedRoutes(setOfNotNull(changedSegment.serverSegmentId))

        private fun TripManagerUiState.withoutSavedRoutes(serverSegmentIds: Set<String>): TripManagerUiState =
            copy(
                routeSegments = routeSegments.filterNot { it.segmentId in serverSegmentIds },
                changedRouteSegmentIds = changedRouteSegmentIds + serverSegmentIds,
            )

        fun openPlacePicker(
            segmentId: Long,
            isOrigin: Boolean,
        ) {
            openPlacePicker(
                segmentId = segmentId,
                target =
                    if (isOrigin) {
                        PlacePickerTarget.ORIGIN
                    } else {
                        PlacePickerTarget.DESTINATION
                    },
            )
        }

        fun openWaypointPicker(segmentId: Long) {
            val segment = _uiState.value.segments.firstOrNull { it.id == segmentId }
            if (segment?.canAddWaypoint != true) return

            openPlacePicker(segmentId, PlacePickerTarget.WAYPOINT)
        }

        private fun openPlacePicker(
            segmentId: Long,
            target: PlacePickerTarget,
        ) {
            placeResolveJob?.cancel()
            placeQueryFlow.value = ""

            _uiState.update {
                it.copy(
                    activePlaceSegmentId = segmentId,
                    activePlaceTarget = target,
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

            if (_uiState.value.activePlaceTarget == PlacePickerTarget.WAYPOINT) {
                addWaypoint(place)
                return
            }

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

        private fun addWaypoint(place: PlaceOption) {
            _uiState.value.activePlaceSegmentId?.let { segmentId ->
                updateWaypoints(segmentId) { waypoints ->
                    if (waypoints.size >= TripSegmentDraft.MAX_WAYPOINTS) {
                        return@updateWaypoints waypoints
                    }

                    waypoints +
                        TripWaypoint(
                            id = (waypoints.maxOfOrNull { it.id } ?: 0L) + 1L,
                            point = GeoPoint(place.latitude, place.longitude),
                            name = place.name,
                        )
                }
            }
            closePlacePicker()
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

                if (state.activePlaceTarget == PlacePickerTarget.ORIGIN) {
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

                state
                    .copy(
                        segments = updated,
                        activePlaceSegmentId = null,
                        placeQuery = "",
                        placeResults = emptyList(),
                        placeSearchError = null,
                        errorMessage = null,
                    ).withoutSavedRoutes(changedServerSegmentIds)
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
                val result =
                    if (state.tripId == null) {
                        tripSession.createTrip(draft)
                    } else {
                        tripSession.updateTrip(state.tripId, draft)
                    }

                _uiState.update {
                    when (result) {
                        TripSaveResult.Success ->
                            it.copy(isSaving = false, isSaved = true)

                        is TripSaveResult.Failure ->
                            it.copy(isSaving = false, errorMessage = result.error.message())
                    }
                }
            }
        }

        private fun TripSaveError.message(): String =
            when (this) {
                TripSaveError.INVALID_WAYPOINTS ->
                    "Przystanki są nieprawidłowe. Popraw je i spróbuj ponownie."

                TripSaveError.INVALID_DATA ->
                    "Dane podróży są nieprawidłowe. Popraw je i spróbuj ponownie."

                TripSaveError.UNAUTHORIZED ->
                    "Nie masz dostępu do tej podróży. Zaloguj się ponownie."

                TripSaveError.RATE_LIMITED ->
                    "Zbyt wiele zapisów. Odczekaj chwilę i spróbuj ponownie."

                TripSaveError.TIMEOUT ->
                    "Zapisywanie trwa zbyt długo. Sprawdź listę podróży, zanim zapiszesz ponownie."

                TripSaveError.NETWORK ->
                    "Brak połączenia z serwerem. Sprawdź sieć i spróbuj ponownie."

                TripSaveError.UNKNOWN ->
                    "Nie udało się zapisać podróży. Spróbuj ponownie."
            }

        private companion object {
            const val SEARCH_DEBOUNCE_MILLIS = 300L
            const val TOWN_LOOKUP_DELAY_MILLIS = 500L
            const val MIN_QUERY_LENGTH = 2
            const val MAX_QUERY_LENGTH = 100
        }
    }
