package com.example.map.ui.components.travelmap

import java.util.Locale

private val polishLocale: Locale = Locale.forLanguageTag("pl-PL")

fun formatTravelMapSummary(
    countryCount: Int,
    distanceKm: Double,
): String {
    val safeDistance = if (distanceKm.isFinite()) distanceKm.coerceAtLeast(0.0) else 0.0
    return "${formatCountryCount(countryCount)} • ${String.format(polishLocale, "%,.0f km", safeDistance)}"
}

fun formatCountryCount(count: Int): String {
    val lastDigit = count % 10
    val lastTwoDigits = count % 100
    val noun =
        when {
            count == 1 -> "kraj"
            lastDigit in 2..4 && lastTwoDigits !in 12..14 -> "kraje"
            else -> "krajów"
        }
    return "$count $noun"
}

fun formatTripCount(count: Int): String {
    val lastDigit = count % 10
    val lastTwoDigits = count % 100
    val noun =
        when {
            count == 1 -> "podróż"
            lastDigit in 2..4 && lastTwoDigits !in 12..14 -> "podróże"
            else -> "podróży"
        }
    return "$count $noun"
}

fun formatTravelMapDateRange(
    startDate: String,
    endDate: String?,
): String = "${formatTravelMapDate(startDate)} – " + (endDate?.let(::formatTravelMapDate) ?: "Trwa")

fun formatTravelMapDate(value: String): String {
    val parts = value.trim().take(ISO_DATE_LENGTH).split('-')
    val isIsoDate = parts.size == 3 && parts.all { part -> part.isNotEmpty() && part.all { it.isDigit() } }
    return if (isIsoDate) "${parts[2]}.${parts[1]}.${parts[0].takeLast(2)}" else value
}

fun countryDisplayName(isoCode: String): String =
    runCatching {
        Locale
            .Builder()
            .setRegion(isoCode)
            .build()
            .getDisplayCountry(polishLocale)
    }.getOrNull()
        ?.takeIf { it.isNotBlank() && !it.equals(isoCode, ignoreCase = true) }
        ?: isoCode

private const val ISO_DATE_LENGTH = 10
