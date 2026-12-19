package com.example.map.ui.components.map

import org.maplibre.android.style.layers.Property

enum class RouteLinePattern(
    val dashArray: List<Float>,
    val lineCap: String,
) {
    SOLID(
        dashArray = emptyList(),
        lineCap = Property.LINE_CAP_ROUND,
    ),
    DASHED(
        dashArray = listOf(2.2f, 1.2f),
        lineCap = Property.LINE_CAP_BUTT,
    ),
    DOTTED(
        dashArray = listOf(0f, 1.6f),
        lineCap = Property.LINE_CAP_ROUND,
    ),
    DASH_DOTTED(
        dashArray = listOf(2.4f, 1.8f, 0f, 1.8f),
        lineCap = Property.LINE_CAP_ROUND,
    ),
}
