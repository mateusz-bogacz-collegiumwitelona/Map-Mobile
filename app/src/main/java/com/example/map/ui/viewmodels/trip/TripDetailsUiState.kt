package com.example.map.ui.viewmodels.trip

import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripRouteSegment

data class TripDetailsUiState(
    val trip: TripDetails? = null,
    val routeSegments: List<TripRouteSegment> = emptyList(),
    val totalDistanceKm: Double = 0.0,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)
