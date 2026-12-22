package com.example.map.ui.components.map

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.MapLibre
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.LineLayer

@RunWith(AndroidJUnit4::class)
class TripMapRouteLayersTest {
    @Before
    fun setUp() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            MapLibre.getInstance(InstrumentationRegistry.getInstrumentation().targetContext)
        }
    }

    @Test
    fun outlinesAreBelowThePatternsAndIconsAreOnTop() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val patternNames = RouteLinePattern.entries.map { it.name.lowercase() }

            assertEquals(
                patternNames.map { ROUTE_OUTLINE_LAYER_ID_PREFIX + it } +
                    patternNames.map { ROUTE_LAYER_ID_PREFIX + it } +
                    ROUTE_ICON_LAYER_ID,
                createRouteLayers().map { it.id },
            )
        }
    }

    @Test
    fun everyPatternLayerDrawsOnlyItsOwnRoutes() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            RouteLinePattern.entries.zip(patternLayers()).forEach { (pattern, layer) ->
                assertEquals(filterFor(pattern), layer.filter.toString())
                assertEquals(pattern.lineCap, layer.lineCap.value)
                assertEquals(
                    pattern.dashArray.takeIf { it.isNotEmpty() },
                    layer.lineDasharray.value?.toList(),
                )
            }
        }
    }

    @Test
    fun everyOutlineFollowsTheDashesOfItsPattern() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            RouteLinePattern.entries.zip(outlineLayers()).forEach { (pattern, layer) ->
                assertEquals(filterFor(pattern), layer.filter.toString())
                assertEquals(pattern.lineCap, layer.lineCap.value)
                assertEquals(
                    Expression
                        .product(
                            Expression.number(Expression.get(ROUTE_WIDTH_PROPERTY)),
                            Expression.literal(ROUTE_OUTLINE_WIDTH_RATIO),
                        ).toString(),
                    layer.lineWidth.expression.toString(),
                )

                val outlineDashes =
                    layer.lineDasharray.value
                        ?.toList()
                        .orEmpty()
                assertEquals(pattern.dashArray.size, outlineDashes.size)
                pattern.dashArray.zip(outlineDashes).forEach { (dash, outlineDash) ->
                    assertEquals(dash, outlineDash * ROUTE_OUTLINE_WIDTH_RATIO, 0.0001f)
                }
            }
        }
    }

    private fun outlineLayers(): List<LineLayer> =
        createRouteLayers().filterIsInstance<LineLayer>().filter { it.id.startsWith(ROUTE_OUTLINE_LAYER_ID_PREFIX) }

    private fun patternLayers(): List<LineLayer> =
        createRouteLayers().filterIsInstance<LineLayer>().filterNot { it.id.startsWith(ROUTE_OUTLINE_LAYER_ID_PREFIX) }

    private fun filterFor(pattern: RouteLinePattern): String =
        Expression.eq(Expression.get(ROUTE_PATTERN_PROPERTY), Expression.literal(pattern.name)).toString()
}
