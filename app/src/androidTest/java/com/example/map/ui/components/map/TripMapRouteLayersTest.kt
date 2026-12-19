package com.example.map.ui.components.map

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.MapLibre
import org.maplibre.android.style.layers.LineLayer
import org.maplibre.android.style.layers.SymbolLayer

@RunWith(AndroidJUnit4::class)
class TripMapRouteLayersTest {
    @Before
    fun setUp() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            MapLibre.getInstance(InstrumentationRegistry.getInstrumentation().targetContext)
        }
    }

    @Test
    fun outlineIsBelowThePatternsAndIconsAreOnTop() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val layers = createRouteLayers()

            assertEquals(ROUTE_OUTLINE_LAYER_ID, layers.first().id)
            assertEquals(
                RouteLinePattern.entries.map { ROUTE_LAYER_ID_PREFIX + it.name.lowercase() },
                layers.drop(1).dropLast(1).map { it.id },
            )
            assertEquals(SymbolLayer::class, layers.last()::class)
        }
    }

    @Test
    fun everyPatternLayerDrawsOnlyItsOwnRoutes() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val patternLayers = createRouteLayers().filterIsInstance<LineLayer>().drop(1)

            RouteLinePattern.entries.zip(patternLayers).forEach { (pattern, layer) ->
                assertNotNull(layer.filter)
                assertEquals(pattern.lineCap, layer.lineCap.value)
                assertEquals(
                    pattern.dashArray.takeIf { it.isNotEmpty() },
                    layer.lineDasharray.value?.toList(),
                )
            }
        }
    }
}
