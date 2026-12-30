package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.trip.TravelMapCountryResponse
import com.example.map.data.remote.dto.response.trip.TravelMapResponse
import com.example.map.data.remote.dto.response.trip.TravelMapSegmentResponse
import com.example.map.data.remote.dto.response.trip.TravelMapTripResponse
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapCountry
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.domain.model.travelmap.TravelMapSegment
import com.example.map.domain.model.travelmap.TravelMapTrip

private const val ISO_ALPHA_2_LENGTH = 2

fun TravelMapResponse.toDomain(): TravelMap =
    TravelMap(
        countries =
            visitedCountries
                .mapNotNull { it.toDomainOrNull() }
                .distinctBy { it.isoCode },
        trips = trips.map { it.toDomain() },
    )

fun mapTravelMapError(
    statusCode: Int,
    errorCode: String?,
): TravelMapError =
    when (errorCode) {
        "COMMON_002" -> TravelMapError.NOT_FOUND
        "COMMON_005" -> TravelMapError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> TravelMapError.UNAUTHORIZED
                404 -> TravelMapError.NOT_FOUND
                429 -> TravelMapError.RATE_LIMITED
                else -> TravelMapError.UNKNOWN
            }
    }

private fun TravelMapCountryResponse.toDomainOrNull(): TravelMapCountry? {
    val code = isoCode.trim().uppercase()
    if (code.length != ISO_ALPHA_2_LENGTH || !code.all { it in 'A'..'Z' }) return null

    return TravelMapCountry(
        isoCode = code,
        tripCount = tripCount,
        firstVisitedAt = firstVisitedAt,
        lastVisitedAt = lastVisitedAt,
    )
}

private fun TravelMapTripResponse.toDomain(): TravelMapTrip =
    TravelMapTrip(
        tripId = tripId,
        title = title,
        startDate = startDate,
        endDate = endDate,
        totalDistanceKm = totalDistanceKm,
        segments = segments.sortedBy { it.orderIndex }.map { it.toDomain() },
    )

private fun TravelMapSegmentResponse.toDomain(): TravelMapSegment =
    TravelMapSegment(
        segmentId = segmentId,
        orderIndex = orderIndex,
        transportType =
            TripTransportType.entries.firstOrNull {
                it.apiValue.equals(transportType, ignoreCase = true)
            } ?: TripTransportType.OTHER,
        isFallbackRoute = isFallbackRoute,
        points = decodePolyline(encodedPolyline).orEmpty(),
    )
