package com.example.map.testing

import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TownNameResult
import com.example.map.domain.repository.PlaceSearchRepository

class FakePlaceSearchRepository : PlaceSearchRepository {
    val queries = mutableListOf<String>()
    var searchCalls = 0
    var resolveCalls = 0

    var searchHandler: (suspend (String) -> PlaceSearchResult)? = null
    var defaultSearchResult: PlaceSearchResult = PlaceSearchResult.Empty

    var resolveHandler: (suspend (PlaceOption) -> PlaceResolutionResult)? = null
    var defaultResolveResult: PlaceResolutionResult? = null

    val townResults = mutableMapOf<GeoPoint, TownNameResult>()
    val townLookups = mutableListOf<GeoPoint>()

    override suspend fun search(query: String): PlaceSearchResult {
        searchCalls += 1
        queries += query

        return searchHandler?.invoke(query) ?: defaultSearchResult
    }

    override suspend fun resolve(place: PlaceOption): PlaceResolutionResult {
        resolveCalls += 1

        return resolveHandler?.invoke(place)
            ?: defaultResolveResult
            ?: PlaceResolutionResult.Success(place)
    }

    override suspend fun findTownName(point: GeoPoint): TownNameResult {
        townLookups += point

        return townResults[point] ?: TownNameResult.Empty
    }
}
