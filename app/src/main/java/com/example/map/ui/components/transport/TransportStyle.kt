package com.example.map.ui.components.transport

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.map.ui.components.map.RouteLinePattern

data class TransportStyle(
    val color: Color,
    val linePattern: RouteLinePattern,
    val icon: ImageVector,
)
