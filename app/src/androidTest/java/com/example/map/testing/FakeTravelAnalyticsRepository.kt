package com.example.map.testing

import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import com.example.map.domain.repository.TravelAnalyticsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred

data class RecordedAnalyticsCall(
    val userId: String?,
    val year: Int?
)

class FakeTravelAnalyticsRepository : TravelAnalyticsRepository {

    val analyticsCalls = mutableListOf<RecordedAnalyticsCall>()
    val yearsCalls = mutableListOf<String?>()
    var cancelledAnalyticsCalls = 0

    var analyticsResult: TravelAnalyticsResult = TravelAnalyticsResult.Success(
        TravelAnalytics(
            totalTrips = 0,
            totalDistanceKm = 0.0,
            transportDistances = TransportDistances(),
            visitedCountriesCount = 0,
            uniquePlacesCount = 0
        )
    )
    var yearsResult: AvailableYearsResult = AvailableYearsResult.Success(emptyList())

    var analyticsResultProvider: ((String?, Int?) -> TravelAnalyticsResult)? = null
    var yearsResultProvider: ((String?) -> AvailableYearsResult)? = null
    var analyticsGateProvider: ((Int?) -> CompletableDeferred<Unit>?)? = null
    var yearsGate: CompletableDeferred<Unit>? = null
    var analyticsException: Exception? = null
    var yearsException: Exception? = null

    override suspend fun getTravelAnalytics(
        userId: String?,
        year: Int?
    ): TravelAnalyticsResult {
        analyticsCalls += RecordedAnalyticsCall(userId = userId, year = year)

        val gate = analyticsGateProvider?.invoke(year)
        if (gate != null) {
            try {
                gate.await()
            } catch (exception: CancellationException) {
                cancelledAnalyticsCalls += 1
                throw exception
            }
        }

        analyticsException?.let { throw it }
        return analyticsResultProvider?.invoke(userId, year) ?: analyticsResult
    }

    override suspend fun getAvailableYears(userId: String?): AvailableYearsResult {
        yearsCalls += userId

        val gate = yearsGate
        if (gate != null) {
            gate.await()
        }

        yearsException?.let { throw it }
        return yearsResultProvider?.invoke(userId) ?: yearsResult
    }
}
