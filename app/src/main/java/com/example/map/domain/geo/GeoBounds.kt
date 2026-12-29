package com.example.map.domain.geo

import com.example.map.domain.model.geo.GeoPoint

data class GeoBounds(
    val north: Double,
    val south: Double,
    val west: Double,
    val east: Double,
) {
    companion object {
        private const val FULL_TURN = 360.0

        fun of(points: List<GeoPoint>): GeoBounds? {
            if (points.isEmpty()) return null

            val longitudes = points.map { it.longitude }.distinct().sorted()
            var west = longitudes.first()
            var east = longitudes.last()
            var largestGap = longitudes.first() + FULL_TURN - longitudes.last()

            longitudes.zipWithNext { previous, next ->
                if (next - previous > largestGap) {
                    largestGap = next - previous
                    west = next
                    east = previous + FULL_TURN
                }
            }

            return GeoBounds(
                north = points.maxOf { it.latitude },
                south = points.minOf { it.latitude },
                west = west,
                east = east,
            )
        }
    }
}
