package com.example.map.ui.viewmodels.trip

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripRouteSegment

data class TripDetailsUiState(
    val trip: TripDetails? = null,
    val routeSegments: List<TripRouteSegment> = emptyList(),
    val isRouteLoadFailed: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val isDeleting: Boolean = false,
    val isDeleted: Boolean = false,
    val deleteErrorMessage: String? = null,
) {
    val totalDistanceKm: Double
        get() = trip?.segmentDetails.orEmpty().sumOf { it.distanceKm }

    val hasMissingCarRoute: Boolean
        get() =
            isRouteLoadFailed &&
                trip
                    ?.draft
                    ?.segments
                    .orEmpty()
                    .any { it.transportType == TripTransportType.CAR }
}
