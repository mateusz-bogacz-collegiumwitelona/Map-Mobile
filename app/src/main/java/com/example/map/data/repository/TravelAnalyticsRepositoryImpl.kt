package com.example.map.data.repository

import com.example.map.data.helpers.executeDataApiCall
import com.example.map.data.remote.mapper.mapTravelAnalyticsError
import com.example.map.data.remote.mapper.toDomain
import com.example.map.data.remote.service.AnalyticsApiService
import com.example.map.data.remote.service.TripApiService
import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TravelAnalyticsError
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import com.example.map.domain.repository.TravelAnalyticsRepository
import kotlinx.serialization.json.Json
import java.util.Calendar
import javax.inject.Inject

class TravelAnalyticsRepositoryImpl
    @Inject
    constructor(
        private val analyticsApiService: AnalyticsApiService,
        private val tripApiService: TripApiService,
        private val json: Json,
    ) : TravelAnalyticsRepository {
        override suspend fun getTravelAnalytics(
            userId: String?,
            year: Int?,
        ): TravelAnalyticsResult =
            executeDataApiCall(
                json = json,
                request = {
                    analyticsApiService.getTravelAnalytics(
                        userId = userId?.trim()?.takeIf { it.isNotEmpty() },
                        year = year,
                    )
                },
                onSuccess = { response ->
                    TravelAnalyticsResult.Success(response.toDomain())
                },
                onApiError = { status, code, msg ->
                    TravelAnalyticsResult.Failure(
                        mapTravelAnalyticsError(status, code),
                        msg,
                    )
                },
                onNetworkError = {
                    TravelAnalyticsResult.Failure(TravelAnalyticsError.NETWORK)
                },
                onUnknownError = { msg ->
                    TravelAnalyticsResult.Failure(TravelAnalyticsError.UNKNOWN, msg)
                },
            )

        override suspend fun getAvailableYears(userId: String?): AvailableYearsResult {
            val normalizedUserId = userId?.trim()?.takeIf { it.isNotEmpty() }
            val years = mutableSetOf<Int>()
            var pageNumber = 1
            var hasNextPage: Boolean

            var failure: AvailableYearsResult.Failure? = null

            do {
                var pageHasNext = false
                val pageSucceeded =
                    executeDataApiCall(
                        json = json,
                        request = {
                            tripApiService.getUserTrips(
                                pageNumber = pageNumber,
                                pageSize = PAGE_SIZE,
                                sortBy = "startDate",
                                sortDescending = true,
                                userId = normalizedUserId,
                            )
                        },
                        onSuccess = { paged ->
                            paged.items.forEach { trip ->
                                extractYear(trip.startDate)?.let(years::add)
                            }
                            pageHasNext = paged.hasNextPage
                            true
                        },
                        onApiError = { status, code, msg ->
                            failure =
                                AvailableYearsResult.Failure(
                                    mapTravelAnalyticsError(status, code),
                                    msg,
                                )
                            false
                        },
                        onNetworkError = {
                            failure =
                                AvailableYearsResult.Failure(
                                    TravelAnalyticsError.NETWORK,
                                )
                            false
                        },
                        onUnknownError = { msg ->
                            failure =
                                AvailableYearsResult.Failure(
                                    TravelAnalyticsError.UNKNOWN,
                                    msg,
                                )
                            false
                        },
                    )

                if (!pageSucceeded) {
                    return failure ?: AvailableYearsResult.Failure(
                        TravelAnalyticsError.UNKNOWN,
                    )
                }

                hasNextPage = pageHasNext
                pageNumber += 1
            } while (hasNextPage)

            return AvailableYearsResult.Success(years.sortedDescending())
        }

        private fun extractYear(startDate: String): Int? {
            val year = startDate.trim().take(4).toIntOrNull() ?: return null
            val maxYear = Calendar.getInstance().get(Calendar.YEAR) + 1
            return year.takeIf { it in MIN_YEAR..maxYear }
        }

        private companion object {
            const val PAGE_SIZE = 100
            const val MIN_YEAR = 1950
        }
    }
