package com.example.map.ui.components.map

import androidx.compose.ui.graphics.toArgb
import com.example.map.domain.geo.RouteMidpoint
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.LineString
import java.util.Locale

internal const val ROUTE_COLOR_PROPERTY = "color"
internal const val ROUTE_WIDTH_PROPERTY = "width"
internal const val ROUTE_PATTERN_PROPERTY = "pattern"
internal const val ROUTE_ICON_PROPERTY = "icon"

internal fun List<TripMapPolyline>.toRouteFeatures(): FeatureCollection =
    FeatureCollection.fromFeatures(flatMap { listOfNotNull(it.toLineFeature(), it.toBadgeFeature()) })

private fun TripMapPolyline.toLineFeature(): Feature =
    Feature
        .fromGeometry(
            LineString.fromLngLats(points.map { it.toMapLibrePoint() }),
        ).apply {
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
        .apply { addStringProperty(ROUTE_ICON_PROPERTY, badge.id) }
}
