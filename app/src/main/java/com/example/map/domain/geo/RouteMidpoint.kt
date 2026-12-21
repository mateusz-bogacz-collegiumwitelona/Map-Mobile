package com.example.map.domain.geo

import com.example.map.domain.model.geo.GeoPoint
import kotlin.math.IEEErem
import kotlin.math.atan
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.sinh
import kotlin.math.tan

object RouteMidpoint {
    private const val MAX_MAP_LATITUDE = 85.0511
    private const val FULL_CIRCLE = 360.0

    fun of(points: List<GeoPoint>): GeoPoint? {
        val projected = project(points)
        val lengths =
            projected.zipWithNext { start, end ->
                hypot(end.first - start.first, end.second - start.second)
            }
        var remaining = lengths.sum() / 2

        lengths.forEachIndexed { index, length ->
            if (length > 0.0 && remaining <= length) {
                return pointBetween(projected[index], projected[index + 1], remaining / length)
            }
            remaining -= length
        }

        return points.firstOrNull()
    }

    private fun project(points: List<GeoPoint>): List<Pair<Double, Double>> {
        var longitude = points.firstOrNull()?.longitude ?: return emptyList()

        return points.map { point ->
            longitude += (point.longitude - longitude).IEEErem(FULL_CIRCLE)
            val latitude = point.latitude.coerceIn(-MAX_MAP_LATITUDE, MAX_MAP_LATITUDE)

            Math.toRadians(longitude) to ln(tan(Math.PI / 4 + Math.toRadians(latitude) / 2))
        }
    }

    private fun pointBetween(
        start: Pair<Double, Double>,
        end: Pair<Double, Double>,
        fraction: Double,
    ): GeoPoint {
        val x = start.first + fraction * (end.first - start.first)
        val y = start.second + fraction * (end.second - start.second)

        return GeoPoint(
            latitude = Math.toDegrees(atan(sinh(y))),
            longitude = Math.toDegrees(x).IEEErem(FULL_CIRCLE),
        )
    }
}
