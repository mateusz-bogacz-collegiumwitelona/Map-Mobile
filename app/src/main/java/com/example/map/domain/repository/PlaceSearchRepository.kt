package com.example.map.domain.repository

import com.example.map.domain.model.PlaceOption
import com.example.map.domain.model.PlaceResolutionResult
import com.example.map.domain.model.PlaceSearchResult

interface PlaceSearchRepository {
    suspend fun search(query: String): PlaceSearchResult
    suspend fun resolve(place: PlaceOption): PlaceResolutionResult
}
