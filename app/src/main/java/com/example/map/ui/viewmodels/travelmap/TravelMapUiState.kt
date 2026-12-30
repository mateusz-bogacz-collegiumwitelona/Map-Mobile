package com.example.map.ui.viewmodels.travelmap

import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapError

data class TravelMapUiState(
    val userId: String? = null,
    val year: Int? = null,
    val travelMap: TravelMap? = null,
    val countryShapes: List<CountryShape> = emptyList(),
    val availableYears: List<Int> = emptyList(),
    val isLoading: Boolean = true,
    val error: TravelMapError? = null,
    val errorMessage: String? = null,
)
