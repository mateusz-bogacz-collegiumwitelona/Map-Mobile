package com.example.map.ui.components.map

import com.example.map.domain.helper.RouteGeometryCalculator
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSegmentDraft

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

        val savedPoints =
            segment.serverSegmentId
                ?.let { savedRoutesById[it]?.coordinates }
                ?.takeIf { it.size >= 2 }

        val points =
            savedPoints ?: routeGeometryCalculator
                .calculate(
                    segment.transportType.toGeometryTransportType(),
                    originPoint,
                    destinationPoint,
                ).points

        TripMapPolyline(
            id = "segment-${segment.id}",
            points = points,
            color = segment.transportType.mapColor,
            width = 5f,
        )
    }
}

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

    return places.mapIndexed { index, (place, color) ->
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

private fun TripTransportType.toGeometryTransportType(): TransportType =
    when (this) {
        TripTransportType.CAR -> TransportType.CAR
        TripTransportType.PLANE -> TransportType.PLANE
        TripTransportType.TRAIN -> TransportType.TRAIN
        TripTransportType.OTHER -> TransportType.OTHER
    }

private val TripTransportType.mapColor: String
    get() =
        when (this) {
            TripTransportType.CAR -> "#168BFF"
            TripTransportType.PLANE -> "#FFD43B"
            TripTransportType.TRAIN -> "#32D583"
            TripTransportType.OTHER -> "#D46BFF"
        }
