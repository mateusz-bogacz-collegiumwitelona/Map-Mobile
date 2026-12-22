package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.analytics.TransportDistanceResponse
import com.example.map.data.remote.dto.response.analytics.TravelAnalyticsResponse
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsError

fun TravelAnalyticsResponse.toDomain(): TravelAnalytics =
    TravelAnalytics(
        totalTrips = completedTrips,
        totalDistanceKm = totalDistanceKm,
        transportDistances = distanceByTransport.toDomain(),
        visitedCountriesCount = visitedCountriesCount,
        uniquePlacesCount = uniquePlacesCount,
    )

fun TransportDistanceResponse.toDomain(): TransportDistances =
    TransportDistances(
        carKm = carKm,
        planeKm = planeKm,
        trainKm = trainKm,
        otherKm = otherKm,
    )

fun mapTravelAnalyticsError(
    statusCode: Int,
    errorCode: String?,
): TravelAnalyticsError =
    when (errorCode) {
        "COMMON_002" -> TravelAnalyticsError.NOT_FOUND
        "COMMON_005" -> TravelAnalyticsError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> TravelAnalyticsError.UNAUTHORIZED
                404 -> TravelAnalyticsError.NOT_FOUND
                429 -> TravelAnalyticsError.RATE_LIMITED
                else -> TravelAnalyticsError.UNKNOWN
            }
    }
