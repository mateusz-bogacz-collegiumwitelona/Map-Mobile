package com.example.map.ui.components.map

import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.PropertyValue
import org.maplibre.android.style.layers.SymbolLayer

internal const val ROUTE_SOURCE_ID = "trip-map-route-source"
internal const val ROUTE_LAYER_ID_PREFIX = "trip-map-route-layer-"
internal const val ROUTE_OUTLINE_LAYER_ID_PREFIX = ROUTE_LAYER_ID_PREFIX + "outline-"
internal const val ROUTE_ICON_LAYER_ID = ROUTE_LAYER_ID_PREFIX + "icon"
internal const val ROUTE_OUTLINE_WIDTH_RATIO = 1.6f

private const val ROUTE_OUTLINE_COLOR = "#FFFFFF"

internal fun createRouteLayers(): List<Layer> =
    buildList {
        RouteLinePattern.entries.forEach { add(createOutlineLayer(it)) }
        RouteLinePattern.entries.forEach { add(createPatternLayer(it)) }
        add(createIconLayer())
    }

private fun createOutlineLayer(pattern: RouteLinePattern): LineLayer =
    createLineLayer(
        id = ROUTE_OUTLINE_LAYER_ID_PREFIX + pattern.name.lowercase(),
        pattern = pattern,
        color = PropertyFactory.lineColor(ROUTE_OUTLINE_COLOR),
        width =
            Expression.product(
                Expression.get(ROUTE_WIDTH_PROPERTY),
                Expression.literal(ROUTE_OUTLINE_WIDTH_RATIO),
            ),
        dashArray = pattern.dashArray.map { it / ROUTE_OUTLINE_WIDTH_RATIO },
    )

private fun createPatternLayer(pattern: RouteLinePattern): LineLayer =
    createLineLayer(
        id = ROUTE_LAYER_ID_PREFIX + pattern.name.lowercase(),
        pattern = pattern,
        color = PropertyFactory.lineColor(Expression.toColor(Expression.get(ROUTE_COLOR_PROPERTY))),
        width = Expression.get(ROUTE_WIDTH_PROPERTY),
        dashArray = pattern.dashArray,
    )

private fun createLineLayer(
    id: String,
    pattern: RouteLinePattern,
    color: PropertyValue<*>,
    width: Expression,
    dashArray: List<Float>,
): LineLayer {
    val layer =
        LineLayer(id, ROUTE_SOURCE_ID)
            .withFilter(Expression.eq(Expression.get(ROUTE_PATTERN_PROPERTY), pattern.name))
            .withProperties(
                color,
                PropertyFactory.lineWidth(width),
                PropertyFactory.lineCap(pattern.lineCap),
                PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
            )

    if (dashArray.isNotEmpty()) {
        layer.setProperties(PropertyFactory.lineDasharray(dashArray.toTypedArray()))
    }

    return layer
}

private fun createIconLayer(): SymbolLayer =
    SymbolLayer(ROUTE_ICON_LAYER_ID, ROUTE_SOURCE_ID)
        .withFilter(Expression.has(ROUTE_ICON_PROPERTY))
        .withProperties(
            PropertyFactory.iconImage(Expression.get(ROUTE_ICON_PROPERTY)),
        )
