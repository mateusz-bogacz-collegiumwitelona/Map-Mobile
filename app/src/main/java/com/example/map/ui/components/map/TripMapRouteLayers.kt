package com.example.map.ui.components.map

import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.SymbolLayer

internal const val ROUTE_SOURCE_ID = "trip-map-route-source"
internal const val ROUTE_LAYER_ID_PREFIX = "trip-map-route-layer-"
internal const val ROUTE_OUTLINE_LAYER_ID = ROUTE_LAYER_ID_PREFIX + "outline"

private const val ROUTE_ICON_LAYER_ID = ROUTE_LAYER_ID_PREFIX + "icon"
private const val ROUTE_OUTLINE_COLOR = "#FFFFFF"
private const val ROUTE_OUTLINE_EXTRA_WIDTH = 3f

internal fun createRouteLayers(): List<Layer> =
    buildList {
        add(createOutlineLayer())
        RouteLinePattern.entries.forEach { add(createPatternLayer(it)) }
        add(createIconLayer())
    }

private fun createOutlineLayer(): LineLayer =
    LineLayer(ROUTE_OUTLINE_LAYER_ID, ROUTE_SOURCE_ID).withProperties(
        PropertyFactory.lineColor(ROUTE_OUTLINE_COLOR),
        PropertyFactory.lineWidth(
            Expression.sum(
                Expression.get(ROUTE_WIDTH_PROPERTY),
                Expression.literal(ROUTE_OUTLINE_EXTRA_WIDTH),
            ),
        ),
        PropertyFactory.lineCap(Property.LINE_CAP_ROUND),
        PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
    )

private fun createPatternLayer(pattern: RouteLinePattern): LineLayer {
    val layer =
        LineLayer(ROUTE_LAYER_ID_PREFIX + pattern.name.lowercase(), ROUTE_SOURCE_ID)
            .withFilter(Expression.eq(Expression.get(ROUTE_PATTERN_PROPERTY), pattern.name))
            .withProperties(
                PropertyFactory.lineColor(Expression.toColor(Expression.get(ROUTE_COLOR_PROPERTY))),
                PropertyFactory.lineWidth(Expression.get(ROUTE_WIDTH_PROPERTY)),
                PropertyFactory.lineCap(pattern.lineCap),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )

    if (pattern.dashArray.isNotEmpty()) {
        layer.setProperties(PropertyFactory.lineDasharray(pattern.dashArray.toTypedArray()))
    }

    return layer
}

private fun createIconLayer(): SymbolLayer =
    SymbolLayer(ROUTE_ICON_LAYER_ID, ROUTE_SOURCE_ID)
        .withFilter(Expression.has(ROUTE_ICON_PROPERTY))
        .withProperties(
            PropertyFactory.symbolPlacement(Property.SYMBOL_PLACEMENT_LINE_CENTER),
            PropertyFactory.iconImage(Expression.get(ROUTE_ICON_PROPERTY)),
            PropertyFactory.iconRotationAlignment(Property.ICON_ROTATION_ALIGNMENT_VIEWPORT),
        )
