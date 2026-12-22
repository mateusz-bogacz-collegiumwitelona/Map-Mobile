package com.example.map.ui.viewmodels.trip

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDraft
import kotlin.math.abs

data class TripManagerUiState(
    val tripId: String? = null,
    val isLoadingTrip: Boolean = false,
    val title: String = "",
    val description: String = "",
    val startDateMillis: Long? = null,
    val hasEndDate: Boolean = false,
    val endDateMillis: Long? = null,
    val segments: List<TripSegmentDraft> = listOf(TripSegmentDraft(id = 1)),
    val routeSegments: List<TripRouteSegment> = emptyList(),
    val changedRouteSegmentIds: Set<String> = emptySet(),
    val isRouteLoadFailed: Boolean = false,
    val isSaving: Boolean = false,
    val isSaved: Boolean = false,
    val errorMessage: String? = null,
    val activePlaceSegmentId: Long? = null,
    val activePlaceTarget: PlacePickerTarget = PlacePickerTarget.ORIGIN,
    val placeQuery: String = "",
    val placeResults: List<PlaceOption> = emptyList(),
    val isSearchingPlaces: Boolean = false,
    val isResolvingPlace: Boolean = false,
    val placeSearchError: PlaceSearchError? = null,
) {
    val hasUnsavedCarRoute: Boolean
        get() =
            segments.any { segment ->
                segment.transportType == TripTransportType.CAR &&
                    segment.origin != null &&
                    segment.destination != null &&
                    (
                        segment.serverSegmentId == null ||
                            segment.serverSegmentId in changedRouteSegmentIds
                    )
            }

    val hasMissingCarRoute: Boolean
        get() =
            isRouteLoadFailed &&
                segments.any { it.transportType == TripTransportType.CAR && it.serverSegmentId != null }

    val validationError: String?
        get() {
            if (title.isBlank()) return "Wpisz nazwę podróży."
            if (title.trim().length > 200) {
                return "Nazwa podróży może mieć maksymalnie 200 znaków."
            }
            if (description.length > 2000) {
                return "Opis może mieć maksymalnie 2000 znaków."
            }

            val startDate =
                startDateMillis
                    ?: return "Wybierz datę rozpoczęcia."

            if (hasEndDate && endDateMillis == null) {
                return "Wybierz datę zakończenia albo wyłącz tę opcję."
            }

            if (hasEndDate && endDateMillis!! < startDate) {
                return "Data zakończenia nie może być wcześniejsza niż rozpoczęcia."
            }

            if (segments.isEmpty()) {
                return "Dodaj co najmniej jeden odcinek."
            }

            if (segments.any { it.origin == null || it.destination == null }) {
                return "Wybierz początek i koniec każdego odcinka."
            }

            for (index in 1 until segments.size) {
                val previous = segments[index - 1].destination!!
                val current = segments[index].origin!!

                if (
                    abs(previous.latitude - current.latitude) > 0.000001 ||
                    abs(previous.longitude - current.longitude) > 0.000001
                ) {
                    return "Kolejne odcinki muszą łączyć się w tym samym miejscu."
                }
            }

            return null
        }
}
