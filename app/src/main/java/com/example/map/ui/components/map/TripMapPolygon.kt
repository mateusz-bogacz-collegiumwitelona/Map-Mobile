package com.example.map.ui.components.map

import com.example.map.domain.model.geo.GeoPoint

data class TripMapPolygon(
    val id: String,
    val points: List<GeoPoint>,
    val fillColor: String = "#3388FF",
    val fillOpacity: Float = 0.25f,
    val outlineColor: String = "#168BFF",
)
