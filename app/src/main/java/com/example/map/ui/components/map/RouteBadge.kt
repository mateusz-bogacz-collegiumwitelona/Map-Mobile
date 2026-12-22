package com.example.map.ui.components.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector

internal data class RouteBadge(
    val icon: ImageVector,
    val color: Color,
) {
    val id: String
        get() = "trip-map-route-badge-${icon.name}-${Integer.toHexString(color.toArgb())}"
}

internal fun TripMapPolyline.toRouteBadge(): RouteBadge? = icon?.let { RouteBadge(it, color) }
