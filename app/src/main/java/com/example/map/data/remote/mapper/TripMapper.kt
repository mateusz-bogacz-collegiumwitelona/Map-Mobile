package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.request.trip.RoutePointRequest
import com.example.map.data.remote.dto.request.trip.TripPointRequest
import com.example.map.data.remote.dto.request.trip.TripSegmentRequest
import com.example.map.data.remote.dto.request.trip.UpsertTripRequest
import com.example.map.data.remote.dto.response.trip.TripDetailsResponse
import com.example.map.data.remote.dto.response.trip.TripPointResponse
import com.example.map.data.remote.dto.response.trip.TripRouteCoordinateResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripSummaryResponse
import com.example.map.domain.model.TripSummary
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripDetails
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSaveError
import com.example.map.domain.model.trip.TripSegmentDetails
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.domain.model.trip.TripWaypoint
import com.example.map.domain.model.trip.TripsError
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import com.example.map.domain.model.trip.TripSummary as PagedTripSummary

fun PagedResponse<TripSummaryResponse>.toDomain(): PagedData<PagedTripSummary> =
    PagedData(
        items = items.map { it.toPagedDomain() },
        pageNumber = pageNumber,
        pageSize = pageSize,
        totalCount = totalCount,
        totalPages = totalPages,
        hasPreviousPage = hasPreviousPage,
        hasNextPage = hasNextPage,
    )

fun TripSummaryResponse.toPagedDomain(): PagedTripSummary =
    PagedTripSummary(
        id = id,
        title = title,
        description = description,
        startDate = startDate,
        endDate = endDate,
        totalDistance = totalDistance,
        transportTypes = transportTypes.map { it.toTransportType() },
    )

fun TripSummaryResponse.toDomain(): TripSummary =
    TripSummary(
        id = id,
        title = title,
        startDateMillis = parseUtc(startDate),
        endDateMillis = endDate?.let(::parseUtc),
        totalDistanceKm = totalDistance,
    )

fun TripDetailsResponse.toDomain(): TripDetails {
    val orderedSegments = segments.sortedBy { it.orderIndex }

    val draft =
        TripDraft(
            title = title,
            description = description,
            startDateMillis = parseUtc(startDate),
            endDateMillis = endDate?.let(::parseUtc),
            segments =
                orderedSegments.mapIndexed { index, segment ->
                    TripSegmentDraft(
                        id = (index + 1).toLong(),
                        serverSegmentId = segment.segmentId,
                        origin = segment.origin.toPlaceOption(),
                        destination = segment.destination.toPlaceOption(),
                        transportType =
                            TripTransportType.entries.firstOrNull {
                                it.apiValue.equals(segment.transportType, ignoreCase = true)
                            } ?: TripTransportType.OTHER,
                        waypoints = segment.waypoints.toWaypoints(),
                    )
                },
        )

    val segmentDetails =
        orderedSegments.map { segment ->
            TripSegmentDetails(
                orderIndex = segment.orderIndex,
                originName = segment.origin.name,
                destinationName = segment.destination.name,
                transportType =
                    TripTransportType.entries.firstOrNull {
                        it.apiValue.equals(segment.transportType, ignoreCase = true)
                    } ?: TripTransportType.OTHER,
                distanceKm = segment.distanceKm,
                isFallbackRoute = segment.isFallbackRoute,
            )
        }

    return TripDetails(
        id = id,
        draft = draft,
        segmentDetails = segmentDetails,
    )
}

fun TripRouteResponse.toDomain(): TripRoute =
    TripRoute(
        tripId = tripId,
        segments =
            segments.sortedBy { it.orderIndex }.map { segment ->
                TripRouteSegment(
                    segmentId = segment.segmentId,
                    orderIndex = segment.orderIndex,
                    transportType =
                        TripTransportType.entries.firstOrNull {
                            it.apiValue.equals(segment.transportType, ignoreCase = true)
                        } ?: TripTransportType.OTHER,
                    distanceKm = segment.distanceKm,
                    isFallbackRoute = segment.isFallbackRoute,
                    originName = segment.originName,
                    destinationName = segment.destinationName,
                    coordinates =
                        segment.coordinates.map { it.toGeoPoint() },
                )
            },
    )

fun TripPointResponse.toPlaceOption(): PlaceOption =
    PlaceOption(
        id = placeId,
        name = name,
        countryName = "",
        countryCode = "",
        latitude = latitude,
        longitude = longitude,
    )

fun TripDraft.toRequest(): UpsertTripRequest =
    UpsertTripRequest(
        title = title,
        description = description,
        startDate = formatUtc(startDateMillis),
        endDate = endDateMillis?.let(::formatUtc),
        segments =
            segments.map { segment ->
                TripSegmentRequest(
                    origin = requireNotNull(segment.origin).toRequest(),
                    destination = requireNotNull(segment.destination).toRequest(),
                    transportType = segment.transportType.apiValue,
                    waypoints =
                        segment.waypoints
                            .takeIf { segment.allowsWaypoints && it.isNotEmpty() }
                            ?.map { it.toRequest() },
                )
            },
    )

fun PlaceOption.toRequest(): TripPointRequest = TripPointRequest(placeId = id)

private fun TripWaypoint.toRequest(): RoutePointRequest =
    RoutePointRequest(
        latitude = point.latitude,
        longitude = point.longitude,
    )

private fun List<TripRouteCoordinateResponse>.toWaypoints(): List<TripWaypoint> =
    mapIndexed { index, coordinate ->
        TripWaypoint(
            id = (index + 1).toLong(),
            point = coordinate.toGeoPoint(),
        )
    }

private fun TripRouteCoordinateResponse.toGeoPoint(): GeoPoint =
    GeoPoint(
        latitude = latitude,
        longitude = longitude,
    )

fun mapTripsError(
    statusCode: Int,
    errorCode: String?,
): TripsError =
    when (errorCode) {
        "COMMON_005" -> TripsError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> TripsError.UNAUTHORIZED
                429 -> TripsError.RATE_LIMITED
                else -> TripsError.UNKNOWN
            }
    }

fun mapTripSaveError(
    statusCode: Int,
    errorCode: String?,
): TripSaveError =
    when (errorCode) {
        "TRIP_011" -> TripSaveError.INVALID_WAYPOINTS
        "COMMON_005" -> TripSaveError.RATE_LIMITED
        else ->
            when (statusCode) {
                400 -> TripSaveError.INVALID_DATA
                401, 403 -> TripSaveError.UNAUTHORIZED
                429 -> TripSaveError.RATE_LIMITED
                else -> TripSaveError.UNKNOWN
            }
    }

private fun String.toTransportType(): TransportType =
    when (trim().uppercase()) {
        "PLANE" -> TransportType.PLANE
        "TRAIN" -> TransportType.TRAIN
        "CAR" -> TransportType.CAR
        else -> TransportType.OTHER
    }

private fun formatUtc(millis: Long): String {
    val formatter =
        SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            Locale.US,
        ).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    return formatter.format(Date(millis))
}

internal fun parseUtc(value: String): Long {
    if (!value.endsWith("Z")) {
        throw IOException("Nieprawidłowa data otrzymana z serwera.")
    }

    val valueWithoutZone = value.dropLast(1)
    val separatorIndex = valueWithoutZone.indexOf('.')
    val datePart =
        if (separatorIndex >= 0) {
            valueWithoutZone.substring(0, separatorIndex)
        } else {
            valueWithoutZone
        }
    val fraction =
        if (separatorIndex >= 0) {
            valueWithoutZone
                .substring(separatorIndex + 1)
                .padEnd(3, '0')
                .take(3)
        } else {
            "000"
        }

    val normalized = "$datePart.$fraction" + "Z"
    val formatter =
        SimpleDateFormat(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            Locale.US,
        ).apply {
            timeZone = TimeZone.getTimeZone("UTC")
            isLenient = false
        }

    return formatter.parse(normalized)?.time
        ?: throw IOException("Nieprawidłowa data otrzymana z serwera.")
}
