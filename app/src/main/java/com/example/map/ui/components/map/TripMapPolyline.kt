package com.example.map.ui.components.map

import com.example.map.domain.model.geo.GeoPoint

data class TripMapPolyline(
    val id: String,
    val points: List<GeoPoint>,
    val color: String = "#168BFF",
    val width: Float = 5f,
)
