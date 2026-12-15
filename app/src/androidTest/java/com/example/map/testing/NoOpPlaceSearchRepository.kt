package com.example.map.testing

import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.repository.PlaceSearchRepository

class NoOpPlaceSearchRepository : PlaceSearchRepository {
    override suspend fun search(query: String): PlaceSearchResult =
        PlaceSearchResult.Empty

    override suspend fun resolve(place: PlaceOption): PlaceResolutionResult =
        PlaceResolutionResult.Success(place)
}
