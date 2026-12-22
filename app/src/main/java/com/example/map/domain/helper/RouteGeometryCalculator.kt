package com.example.map.domain.helper

import com.example.map.domain.geo.GeoDistance
import com.example.map.domain.geo.GreatCircle
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.geo.RouteGeometry
import com.example.map.domain.model.trip.TransportType

class RouteGeometryCalculator {
    fun calculate(
        transportType: TransportType,
        origin: GeoPoint,
        destination: GeoPoint,
        waypoints: List<GeoPoint> = emptyList(),
    ): RouteGeometry {
        val distanceKm = GeoDistance.haversineKm(origin, destination)

        return when (transportType) {
            TransportType.PLANE ->
                RouteGeometry(
                    points = GreatCircle.arc(origin, destination),
                    distanceKm = distanceKm,
                    isFallbackRoute = false,
                )

            TransportType.TRAIN, TransportType.OTHER ->
                RouteGeometry(
                    points = listOf(origin, destination),
                    distanceKm = distanceKm,
                    isFallbackRoute = false,
                )

            TransportType.CAR -> {
                val points = listOf(origin) + waypoints + destination

                RouteGeometry(
                    points = points,
                    distanceKm =
                        points.zipWithNext().sumOf { (from, to) ->
                            GeoDistance.haversineKm(from, to)
                        },
                    isFallbackRoute = true,
                )
            }
        }
    }
}
