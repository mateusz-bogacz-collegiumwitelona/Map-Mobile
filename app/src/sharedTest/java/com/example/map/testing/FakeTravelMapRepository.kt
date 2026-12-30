package com.example.map.testing

import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapResult
import com.example.map.domain.repository.TravelMapRepository
import kotlinx.coroutines.CompletableDeferred

data class RecordedTravelMapCall(
    val userId: String?,
    val year: Int?,
)

class FakeTravelMapRepository : TravelMapRepository {
    val calls = mutableListOf<RecordedTravelMapCall>()
    var result: TravelMapResult = TravelMapResult.Success(TravelMap(countries = emptyList(), trips = emptyList()))
    var resultProvider: ((String?, Int?) -> TravelMapResult)? = null
    var gateProvider: ((String?, Int?) -> CompletableDeferred<Unit>?)? = null

    override suspend fun getTravelMap(
        userId: String?,
        year: Int?,
    ): TravelMapResult {
        calls += RecordedTravelMapCall(userId = userId, year = year)
        gateProvider?.invoke(userId, year)?.await()
        return resultProvider?.invoke(userId, year) ?: result
    }
}
