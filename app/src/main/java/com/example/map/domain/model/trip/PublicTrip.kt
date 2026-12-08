package com.example.map.domain.model.trip

import com.example.map.domain.model.TripTransportType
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
    val segments: List<PublicTripSegment>
) {
    fun toSummary(): TripSummary = TripSummary(
        id = id,
        title = title,
        description = null,
        startDate = formatApiDate(startDateMillis),
        endDate = endDateMillis?.let(::formatApiDate),
        totalDistance = totalDistanceKm,
        transportTypes = transportTypes
    )

    fun toDetails(): TripDetails = TripDetails(
        id = id,
        draft = TripDraft(
            title = title,
            description = null,
            startDateMillis = startDateMillis,
            endDateMillis = endDateMillis,
            segments = segments.mapIndexed { index, segment ->
                TripSegmentDraft(
                    id = (index + 1).toLong(),
                    transportType = segment.transportType
                )
            }
        ),
        segmentDetails = segments.map { it.toDetails() }
    )
}

data class PublicTripSegment(
    val orderIndex: Int,
    val originName: String,
    val destinationName: String,
    val transportType: TripTransportType,
    val distanceKm: Double,
    val isFallbackRoute: Boolean
) {
    fun toDetails(): TripSegmentDetails = TripSegmentDetails(
        orderIndex = orderIndex,
        originName = originName,
        destinationName = destinationName,
        transportType = transportType,
        distanceKm = distanceKm,
        isFallbackRoute = isFallbackRoute
    )
}

private fun formatApiDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(millis))
