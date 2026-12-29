package com.example.map.ui.components.map

import androidx.compose.ui.graphics.toArgb
import com.example.map.domain.geo.RouteMidpoint
import com.example.map.domain.model.geo.GeoPoint
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point
import java.util.Locale

internal const val ROUTE_COLOR_PROPERTY = "color"
internal const val ROUTE_WIDTH_PROPERTY = "width"
internal const val ROUTE_PATTERN_PROPERTY = "pattern"
internal const val ROUTE_ICON_PROPERTY = "icon"
internal const val ROUTE_ID_PROPERTY = "routeId"

private const val FULL_TURN_DEGREES = 360.0

internal fun List<TripMapPolyline>.toRouteFeatures(): FeatureCollection =
    FeatureCollection.fromFeatures(flatMap { listOfNotNull(it.toLineFeature(), it.toBadgeFeature()) })

private fun TripMapPolyline.toLineFeature(): Feature =
    Feature
        .fromGeometry(points.toContinuousLine())
        .apply {
            addStringProperty(ROUTE_ID_PROPERTY, id)
            addStringProperty(
                ROUTE_COLOR_PROPERTY,
                String.format(Locale.US, "#%06X", color.toArgb() and 0xFFFFFF),
            )
            addNumberProperty(ROUTE_WIDTH_PROPERTY, width)
            addStringProperty(ROUTE_PATTERN_PROPERTY, pattern.name)
        }

private fun TripMapPolyline.toBadgeFeature(): Feature? {
    val badge = toRouteBadge() ?: return null
    val midpoint = RouteMidpoint.of(points) ?: return null

    return Feature
        .fromGeometry(midpoint.toMapLibrePoint())
        .apply {
            addStringProperty(ROUTE_ID_PROPERTY, id)
            addStringProperty(ROUTE_ICON_PROPERTY, badge.id)
        }
}

private fun List<GeoPoint>.toContinuousLine(): LineString {
    var longitude = firstOrNull()?.longitude ?: return LineString.fromLngLats(emptyList())

    return LineString.fromLngLats(
        mapIndexed { index, point ->
            if (index > 0) {
                longitude += Math.IEEEremainder(point.longitude - longitude, FULL_TURN_DEGREES)
            }
            Point.fromLngLat(longitude, point.latitude)
        },
    )
}
