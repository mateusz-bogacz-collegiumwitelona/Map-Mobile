package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.profile.UserProfileDataResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripRouteSegmentResponse
import com.example.map.data.remote.dto.response.trip.VisitedCountryResponse
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PublicTrip
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.VisitedCountrySummary
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicUserProfile

fun UserProfileDataResponse.toPublicDomain(userId: String): PublicUserProfile =
    PublicUserProfile(
        id = this.userId?.takeIf { it.isNotBlank() } ?: userId,
        firstName = firstName.orEmpty(),
        lastName = lastName.orEmpty(),
        bio = bio?.takeIf { it.isNotBlank() },
        isPublic = isPublic ?: false,
    )

fun TripRouteResponse.toPublicDomain(): PublicTrip {
    val mappedSegments =
        segments
            .sortedBy { it.orderIndex }
            .map { it.toPublicDomain() }

    return PublicTrip(
        id = tripId,
        title = title,
        startDateMillis = parseUtc(startDate),
        endDateMillis = endDate?.let(::parseUtc),
        totalDistanceKm = mappedSegments.sumOf { it.distanceKm },
        transportTypes =
            mappedSegments
                .map { it.transportType.toTransportType() }
                .distinct(),
        segments = mappedSegments,
    )
}

fun TripRouteSegmentResponse.toPublicDomain(): TripRouteSegment =
    TripRouteSegment(
        segmentId = segmentId.ifBlank { "public-segment-$orderIndex" },
        orderIndex = orderIndex,
        originName = originName,
        destinationName = destinationName,
        transportType =
            TripTransportType.entries.firstOrNull {
                it.apiValue.equals(transportType, ignoreCase = true)
            } ?: TripTransportType.OTHER,
        distanceKm = distanceKm,
        isFallbackRoute = isFallbackRoute,
        coordinates =
            coordinates
                .mapNotNull { point ->
                    if (
                        point.latitude in -90.0..90.0 &&
                        point.longitude in -180.0..180.0
                    ) {
                        GeoPoint(point.latitude, point.longitude)
                    } else {
                        null
                    }
                },
    )

fun VisitedCountryResponse.toPublicDomain(): VisitedCountrySummary =
    VisitedCountrySummary(
        code = countryCode,
        name = countryName,
    )

fun mapPublicProfileError(
    statusCode: Int,
    errorCode: String?,
): PublicProfileError =
    when (errorCode) {
        "COMMON_002" -> PublicProfileError.UNAVAILABLE
        "COMMON_005" -> PublicProfileError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> PublicProfileError.UNAUTHORIZED
                404 -> PublicProfileError.UNAVAILABLE
                429 -> PublicProfileError.RATE_LIMITED
                else -> PublicProfileError.UNKNOWN
            }
    }

private fun TripTransportType.toTransportType(): TransportType =
    when (this) {
        TripTransportType.CAR -> TransportType.CAR
        TripTransportType.PLANE -> TransportType.PLANE
        TripTransportType.TRAIN -> TransportType.TRAIN
        TripTransportType.OTHER -> TransportType.OTHER
    }
