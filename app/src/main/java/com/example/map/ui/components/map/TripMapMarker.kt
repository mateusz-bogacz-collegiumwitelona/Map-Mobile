package com.example.map.ui.components.map

import com.example.map.domain.model.geo.GeoPoint

data class TripMapMarker(
    val id: String,
    val point: GeoPoint,
    val color: String = "#FFFFFF",
    val radius: Float = 7f,
    val strokeColor: String = "#202020",
)
