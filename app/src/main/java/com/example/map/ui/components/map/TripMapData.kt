package com.example.map.ui.components.map

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.map.domain.helper.RouteGeometryCalculator
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.toTransportType
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDraft
import com.example.map.ui.components.transport.style

private const val WAYPOINT_MARKER_RADIUS = 5f
internal const val APPROXIMATE_ROUTE_LIGHTENING = 0.55f

private val routeGeometryCalculator = RouteGeometryCalculator()

fun tripSegmentsToMapLines(
    segments: List<TripSegmentDraft>,
    savedRouteSegments: List<TripRouteSegment>,
): List<TripMapPolyline> {
    val savedRoutesById =
        savedRouteSegments
            .groupBy { it.segmentId }
            .filterValues { it.size == 1 }
            .mapValues { (_, routes) -> routes.single() }

    return segments.mapNotNull { segment ->
        val origin = segment.origin ?: return@mapNotNull null
        val destination = segment.destination ?: return@mapNotNull null
        val originPoint = origin.toValidGeoPointOrNull() ?: return@mapNotNull null
        val destinationPoint =
            destination.toValidGeoPointOrNull() ?: return@mapNotNull null

        val transportType = segment.transportType.toTransportType()
        val style = transportType.style

        val savedRoad =
            segment.serverSegmentId
                ?.let { savedRoutesById[it] }
                ?.takeIf { it.coordinates.size >= 2 && !it.isFallbackRoute }

        val points =
            savedRoad?.coordinates ?: routeGeometryCalculator
                .calculate(
                    transportType,
                    originPoint,
                    destinationPoint,
                    segment.waypoints.map { it.point },
                ).points

        val isApproximate = transportType == TransportType.CAR && savedRoad == null

        TripMapPolyline(
            id = tripSegmentMapLineId(segment),
            points = points,
            color =
                if (isApproximate) {
                    lerp(style.color, Color.White, APPROXIMATE_ROUTE_LIGHTENING)
                } else {
                    style.color
                },
            pattern = style.linePattern,
            icon = style.icon,
        )
    }
}

fun tripSegmentMapLineId(segment: TripSegmentDraft): String = "segment-${segment.id}"

fun tripSegmentsToMapMarkers(segments: List<TripSegmentDraft>): List<TripMapMarker> {
    val lastIndex = segments.lastIndex
    val places =
        segments
            .flatMapIndexed { index, segment ->
                buildList {
                    segment.origin?.let {
                        add(it to if (index == 0) "#32D583" else "#FFFFFF")
                    }
                    segment.destination?.let {
                        add(it to if (index == lastIndex) "#FF5B63" else "#FFFFFF")
                    }
                }
            }.distinctBy { (place, _) -> place.id }
            .filter { (place, _) -> place.toValidGeoPointOrNull() != null }

    val waypointMarkers =
        segments.flatMap { segment ->
            segment.waypoints.map { waypoint ->
                TripMapMarker(
                    id = "waypoint-${segment.id}-${waypoint.id}",
                    point = waypoint.point,
                    radius = WAYPOINT_MARKER_RADIUS,
                )
            }
        }

    return waypointMarkers +
        places.mapIndexed { index, (place, color) ->
            place.toMapMarker(index, color)
        }
}

private fun PlaceOption.toValidGeoPointOrNull(): GeoPoint? {
    if (!latitude.isFinite() || !longitude.isFinite()) return null
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null

    return GeoPoint(latitude, longitude)
}

private fun PlaceOption.toMapMarker(
    index: Int,
    color: String,
): TripMapMarker =
    TripMapMarker(
        id = "place-$index-$id",
        point = GeoPoint(latitude, longitude),
        color = color,
    )
