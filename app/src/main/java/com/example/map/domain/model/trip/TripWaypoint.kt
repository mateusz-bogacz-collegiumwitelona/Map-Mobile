package com.example.map.domain.model.trip

import com.example.map.domain.model.geo.GeoPoint

data class TripWaypoint(
    val id: Long,
    val point: GeoPoint,
    val name: String? = null,
)
