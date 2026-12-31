package com.example.map.ui.components.map

import android.graphics.PointF
import com.example.map.domain.model.geo.CountryShape
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.Layer
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.layers.PropertyValue
import org.maplibre.geojson.Feature
import org.maplibre.geojson.FeatureCollection
import org.maplibre.geojson.MultiPolygon

internal const val COUNTRY_SOURCE_ID = "trip-map-country-source"
internal const val COUNTRY_FILL_LAYER_ID = "trip-map-country-fill"
internal const val COUNTRY_OUTLINE_LAYER_ID = "trip-map-country-outline"
internal const val COUNTRY_ISO_PROPERTY = "iso"
internal const val COUNTRY_FILL_COLOR = "#EAB308"
internal const val COUNTRY_OUTLINE_COLOR = "#CA8A04"
internal const val COUNTRY_FILL_OPACITY = 0.28f
internal const val HIGHLIGHTED_COUNTRY_FILL_OPACITY = 0.55f
internal const val COUNTRY_OUTLINE_WIDTH = 1f
internal const val HIGHLIGHTED_COUNTRY_OUTLINE_WIDTH = 2.5f

internal fun List<CountryShape>.toCountryFeatures(): FeatureCollection = FeatureCollection.fromFeatures(mapNotNull { it.toFeatureOrNull() })

private fun CountryShape.toFeatureOrNull(): Feature? {
    if (polygons.isEmpty()) return null

    val coordinates =
        polygons.map { polygon ->
            (listOf(polygon.outline) + polygon.holes).map { ring -> ring.map { it.toMapLibrePoint() } }
        }

    return Feature.fromGeometry(MultiPolygon.fromLngLats(coordinates)).apply {
        addStringProperty(COUNTRY_ISO_PROPERTY, isoCode)
    }
}

internal fun createCountryLayers(highlightedCountryCode: String?): List<Layer> =
    listOf(
        FillLayer(COUNTRY_FILL_LAYER_ID, COUNTRY_SOURCE_ID).withProperties(
            PropertyFactory.fillColor(COUNTRY_FILL_COLOR),
            countryFillOpacity(highlightedCountryCode),
        ),
        LineLayer(COUNTRY_OUTLINE_LAYER_ID, COUNTRY_SOURCE_ID).withProperties(
            PropertyFactory.lineColor(COUNTRY_OUTLINE_COLOR),
            countryOutlineWidth(highlightedCountryCode),
            PropertyFactory.lineJoin(Property.LINE_JOIN_ROUND),
        ),
    )

internal fun Style.showHighlightedCountry(highlightedCountryCode: String?) {
    (getLayer(COUNTRY_FILL_LAYER_ID) as? FillLayer)?.setProperties(countryFillOpacity(highlightedCountryCode))
    (getLayer(COUNTRY_OUTLINE_LAYER_ID) as? LineLayer)?.setProperties(countryOutlineWidth(highlightedCountryCode))
}

internal fun MapLibreMap.selectCountryAt(
    point: PointF,
    onCountryClick: ((String) -> Unit)?,
): Boolean {
    if (onCountryClick == null || style?.getLayer(COUNTRY_FILL_LAYER_ID) == null) return false

    val isoCode =
        queryRenderedFeatures(point, COUNTRY_FILL_LAYER_ID).firstNotNullOfOrNull { feature ->
            feature.takeIf { it.hasProperty(COUNTRY_ISO_PROPERTY) }?.getStringProperty(COUNTRY_ISO_PROPERTY)
        } ?: return false

    onCountryClick(isoCode)
    return true
}

private fun countryFillOpacity(highlightedCountryCode: String?): PropertyValue<Expression> =
    PropertyFactory.fillOpacity(
        highlightAware(highlightedCountryCode, HIGHLIGHTED_COUNTRY_FILL_OPACITY, COUNTRY_FILL_OPACITY),
    )

private fun countryOutlineWidth(highlightedCountryCode: String?): PropertyValue<Expression> =
    PropertyFactory.lineWidth(
        highlightAware(highlightedCountryCode, HIGHLIGHTED_COUNTRY_OUTLINE_WIDTH, COUNTRY_OUTLINE_WIDTH),
    )

private fun highlightAware(
    highlightedCountryCode: String?,
    highlightedValue: Float,
    value: Float,
): Expression =
    if (highlightedCountryCode == null) {
        Expression.literal(value)
    } else {
        Expression.switchCase(
            Expression.eq(Expression.get(COUNTRY_ISO_PROPERTY), Expression.literal(highlightedCountryCode)),
            Expression.literal(highlightedValue),
            Expression.literal(value),
        )
    }
