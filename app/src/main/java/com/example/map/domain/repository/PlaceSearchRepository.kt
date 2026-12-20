package com.example.map.domain.repository

import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TownNameResult

interface PlaceSearchRepository {
    suspend fun search(query: String): PlaceSearchResult

    suspend fun resolve(place: PlaceOption): PlaceResolutionResult

    suspend fun findTownName(point: GeoPoint): TownNameResult
}
