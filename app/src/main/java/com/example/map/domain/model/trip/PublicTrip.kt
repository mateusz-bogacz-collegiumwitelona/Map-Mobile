package com.example.map.domain.model.trip

import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

data class PublicTrip(
    val id: String,
    val title: String,
    val startDateMillis: Long,
    val endDateMillis: Long?,
    val totalDistanceKm: Double,
    val transportTypes: List<TransportType>,
    val segments: List<PublicTripSegment>,
) {
    fun toSummary(): TripSummary =
        TripSummary(
            id = id,
            title = title,
            description = null,
            startDate = formatApiDate(startDateMillis),
            endDate = endDateMillis?.let(::formatApiDate),
            totalDistance = totalDistanceKm,
            transportTypes = transportTypes,
        )

    fun toDetails(): TripDetails =
        TripDetails(
            id = id,
            draft =
                TripDraft(
                    title = title,
                    description = null,
                    startDateMillis = startDateMillis,
                    endDateMillis = endDateMillis,
                    segments =
                        segments.mapIndexed { index, segment ->
                            TripSegmentDraft(
                                id = (index + 1).toLong(),
                                serverSegmentId = segment.mapSegmentId(),
                                origin = segment.originPlaceOption(),
                                destination = segment.destinationPlaceOption(),
                                transportType = segment.transportType,
                            )
                        },
                ),
            segmentDetails = segments.map { it.toDetails() },
        )

    fun toRouteSegments(): List<TripRouteSegment> =
        segments
            .filter { it.coordinates.size >= 2 }
            .map { segment ->
                TripRouteSegment(
                    segmentId = segment.mapSegmentId(),
                    orderIndex = segment.orderIndex,
                    transportType = segment.transportType,
                    distanceKm = segment.distanceKm,
                    isFallbackRoute = segment.isFallbackRoute,
                    originName = segment.originName,
                    destinationName = segment.destinationName,
                    coordinates = segment.coordinates,
                )
            }
}

data class PublicTripSegment(
    val orderIndex: Int,
    val originName: String,
    val destinationName: String,
    val transportType: TripTransportType,
    val distanceKm: Double,
    val isFallbackRoute: Boolean,
    val coordinates: List<GeoPoint> = emptyList(),
) {
    fun toDetails(): TripSegmentDetails =
        TripSegmentDetails(
            orderIndex = orderIndex,
            originName = originName,
            destinationName = destinationName,
            transportType = transportType,
            distanceKm = distanceKm,
            isFallbackRoute = isFallbackRoute,
        )

    internal fun mapSegmentId(): String = "public-segment-$orderIndex"

    internal fun originPlaceOption(): PlaceOption? =
        coordinates.firstOrNull()?.let { point ->
            PlaceOption(
                id = "public-origin-$orderIndex",
                name = originName,
                countryName = "",
                countryCode = "",
                latitude = point.latitude,
                longitude = point.longitude,
            )
        }

    internal fun destinationPlaceOption(): PlaceOption? =
        coordinates.lastOrNull()?.let { point ->
            PlaceOption(
                id = "public-destination-$orderIndex",
                name = destinationName,
                countryName = "",
                countryCode = "",
                latitude = point.latitude,
                longitude = point.longitude,
            )
        }
}

private fun formatApiDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(millis))
