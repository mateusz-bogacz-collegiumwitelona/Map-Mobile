package com.example.map.ui.components.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.map.domain.model.geo.GeoPoint

data class TripMapPolyline(
    val id: String,
    val points: List<GeoPoint>,
    val color: Color,
    val width: Float = 5f,
    val pattern: RouteLinePattern = RouteLinePattern.SOLID,
    val icon: ImageVector? = null,
)
