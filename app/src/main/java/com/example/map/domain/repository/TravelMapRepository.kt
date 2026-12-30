package com.example.map.domain.repository

import com.example.map.domain.model.travelmap.TravelMapResult

interface TravelMapRepository {
    suspend fun getTravelMap(
        userId: String? = null,
        year: Int? = null,
    ): TravelMapResult
}
