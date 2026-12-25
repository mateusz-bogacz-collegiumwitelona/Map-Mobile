package com.example.map.testing

import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import com.example.map.domain.repository.TravelAnalyticsRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

data class RecordedAnalyticsCall(
    val userId: String?,
    val year: Int?,
)

class FakeTravelAnalyticsRepository : TravelAnalyticsRepository {
    val analyticsCalls = mutableListOf<RecordedAnalyticsCall>()
    val yearsCalls = mutableListOf<String?>()
    val completedAnalyticsCalls = mutableListOf<RecordedAnalyticsCall>()
    val completedYearsCalls = mutableListOf<String?>()
    var cancelledAnalyticsCalls = 0
    var cancelledYearsCalls = 0

    var analyticsResult: TravelAnalyticsResult =
        TravelAnalyticsResult.Success(
            TravelAnalytics(
                totalTrips = 0,
                totalDistanceKm = 0.0,
                transportDistances = TransportDistances(),
                visitedCountriesCount = 0,
                uniquePlacesCount = 0,
            ),
        )
    var yearsResult: AvailableYearsResult = AvailableYearsResult.Success(emptyList())

    var analyticsResultProvider: ((String?, Int?) -> TravelAnalyticsResult)? = null
    var yearsResultProvider: ((String?) -> AvailableYearsResult)? = null
    var analyticsGateProvider: ((String?, Int?) -> CompletableDeferred<Unit>?)? = null
    var yearsGateProvider: ((String?) -> CompletableDeferred<Unit>?)? = null
    var yearsGate: CompletableDeferred<Unit>? = null
    var analyticsException: Exception? = null
    var yearsException: Exception? = null
    var ignoreCancellationWhileWaiting = false

    override suspend fun getTravelAnalytics(
        userId: String?,
        year: Int?,
    ): TravelAnalyticsResult {
        analyticsCalls += RecordedAnalyticsCall(userId = userId, year = year)

        val gate = analyticsGateProvider?.invoke(userId, year)
        if (gate != null) {
            awaitGate(gate) { cancelledAnalyticsCalls += 1 }
        }

        analyticsException?.let { throw it }
        val result = analyticsResultProvider?.invoke(userId, year) ?: analyticsResult
        completedAnalyticsCalls += RecordedAnalyticsCall(userId = userId, year = year)
        return result
    }

    override suspend fun getAvailableYears(userId: String?): AvailableYearsResult {
        yearsCalls += userId

        val gate = yearsGateProvider?.invoke(userId) ?: yearsGate
        if (gate != null) {
            awaitGate(gate) { cancelledYearsCalls += 1 }
        }

        yearsException?.let { throw it }
        val result = yearsResultProvider?.invoke(userId) ?: yearsResult
        completedYearsCalls += userId
        return result
    }

    private suspend fun awaitGate(
        gate: CompletableDeferred<Unit>,
        onCancelled: () -> Unit,
    ) {
        if (ignoreCancellationWhileWaiting) {
            withContext(NonCancellable) {
                gate.await()
            }
        } else {
            try {
                gate.await()
            } catch (exception: CancellationException) {
                onCancelled()
                throw exception
            }
        }
    }
}
