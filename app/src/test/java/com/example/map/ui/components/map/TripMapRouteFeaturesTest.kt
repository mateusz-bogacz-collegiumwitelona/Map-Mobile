package com.example.map.ui.components.map

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Train
import androidx.compose.ui.graphics.Color
import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.maplibre.geojson.LineString
import org.maplibre.geojson.Point

class TripMapRouteFeaturesTest {
    private val warsaw = GeoPoint(52.23, 21.01)
    private val berlin = GeoPoint(52.52, 13.40)

    @Test
    fun routeKeepsItsGeometryAndStyle() {
        val line =
            TripMapPolyline(
                id = "segment-1",
                points = listOf(warsaw, berlin),
                color = Color(0xFF12875A),
                width = 5f,
                pattern = RouteLinePattern.DASHED,
                icon = Icons.Default.Train,
            )

        val (feature, badge) = listOf(line).toRouteFeatures().features().orEmpty()
        val coordinates = (feature.geometry() as LineString).coordinates()

        assertEquals(listOf(21.01, 13.40), coordinates.map { it.longitude() })
        assertEquals(listOf(52.23, 52.52), coordinates.map { it.latitude() })
        assertEquals("#12875A", feature.getStringProperty(ROUTE_COLOR_PROPERTY))
        assertEquals(5f, feature.getNumberProperty(ROUTE_WIDTH_PROPERTY).toFloat())
        assertEquals("DASHED", feature.getStringProperty(ROUTE_PATTERN_PROPERTY))
        assertFalse(feature.hasProperty(ROUTE_ICON_PROPERTY))
        assertEquals(line.toRouteBadge()?.id, badge.getStringProperty(ROUTE_ICON_PROPERTY))
        assertEquals(17.205, (badge.geometry() as Point).longitude(), 1e-3)
    }

    @Test
    fun routeWithoutIconHasNoBadge() {
        val line =
            TripMapPolyline(
                id = "segment-1",
                points = listOf(warsaw, berlin),
                color = Color.Black,
            )

        val feature =
            listOf(line)
                .toRouteFeatures()
                .features()
                .orEmpty()
                .single()

        assertFalse(feature.hasProperty(ROUTE_ICON_PROPERTY))
        assertEquals("SOLID", feature.getStringProperty(ROUTE_PATTERN_PROPERTY))
    }

    @Test
    fun noRoutesGiveAnEmptyCollection() {
        assertTrue(
            emptyList<TripMapPolyline>()
                .toRouteFeatures()
                .features()
                .orEmpty()
                .isEmpty(),
        )
    }
}
