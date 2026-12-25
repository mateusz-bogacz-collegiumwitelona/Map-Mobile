package com.example.map.ui.components.analytics

import java.util.Locale

internal fun formatDistanceKm(distanceKm: Double): String {
    val safeDistance =
        if (distanceKm.isFinite()) {
            distanceKm.coerceAtLeast(0.0)
        } else {
            0.0
        }

    return String.format(Locale.getDefault(), "%.1f km", safeDistance)
}

internal fun transportShare(
    distanceKm: Double,
    totalKm: Double,
): Float {
    if (
        !distanceKm.isFinite() ||
        !totalKm.isFinite() ||
        distanceKm <= 0.0 ||
        totalKm <= 0.0
    ) {
        return 0f
    }

    return (distanceKm / totalKm).toFloat().coerceIn(0f, 1f)
}
