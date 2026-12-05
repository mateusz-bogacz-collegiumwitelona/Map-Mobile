package com.example.map.testing

import com.example.map.domain.model.PlaceOption
import com.example.map.domain.model.PlaceResolutionResult
import com.example.map.domain.model.PlaceSearchResult
import com.example.map.domain.repository.PlaceSearchRepository

class NoOpPlaceSearchRepository : PlaceSearchRepository {
    override suspend fun search(query: String): PlaceSearchResult =
        PlaceSearchResult.Empty

    override suspend fun resolve(place: PlaceOption): PlaceResolutionResult =
        PlaceResolutionResult.Success(place)
}
