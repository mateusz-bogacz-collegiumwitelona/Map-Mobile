package com.example.map.ui.components.trip

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private val polishLocale: Locale = Locale.forLanguageTag("pl-PL")

fun formatTripDistance(distanceKm: Double): String = String.format(polishLocale, "%.2f km", distanceKm)

fun formatTripDateRange(
    startDateMillis: Long,
    endDateMillis: Long?,
): String = "${formatTripDate(startDateMillis)} – " + (endDateMillis?.let(::formatTripDate) ?: "Trwa")

private fun formatTripDate(millis: Long): String {
    val formatter =
        SimpleDateFormat("dd.MM.yy", polishLocale).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    return formatter.format(Date(millis))
}
