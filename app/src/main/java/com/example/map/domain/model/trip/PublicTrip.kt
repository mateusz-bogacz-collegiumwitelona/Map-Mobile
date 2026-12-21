package com.example.map.domain.model.trip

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
    val segments: List<TripRouteSegment>,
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

    fun toRouteSegments(): List<TripRouteSegment> =
        segments
            .filter { it.coordinates.size >= 2 }
            .sortedBy { it.orderIndex }
}

private fun formatApiDate(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US)
        .apply { timeZone = TimeZone.getTimeZone("UTC") }
        .format(Date(millis))
