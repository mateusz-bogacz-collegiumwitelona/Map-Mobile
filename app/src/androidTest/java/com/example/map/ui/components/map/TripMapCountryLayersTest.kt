package com.example.map.ui.components.map

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.MapLibre
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.LineLayer

@RunWith(AndroidJUnit4::class)
class TripMapCountryLayersTest {
    @Before
    fun setUp() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            MapLibre.getInstance(InstrumentationRegistry.getInstrumentation().targetContext)
        }
    }

    @Test
    fun fillIsDrawnUnderTheOutlineFromTheCountrySource() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val (fill, outline) = createCountryLayers(highlightedCountryCode = null)

            assertEquals(COUNTRY_FILL_LAYER_ID, fill.id)
            assertEquals(COUNTRY_OUTLINE_LAYER_ID, outline.id)
            assertEquals(COUNTRY_SOURCE_ID, (fill as FillLayer).sourceId)
            assertEquals(COUNTRY_SOURCE_ID, (outline as LineLayer).sourceId)
            assertEquals(COUNTRY_FILL_COLOR.lowercase(), fill.fillColorAsInt.toHexColor())
        }
    }

    @Test
    fun withoutAHighlightEveryCountryLooksTheSame() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val (fill, outline) = createCountryLayers(highlightedCountryCode = null)

            assertEquals(COUNTRY_FILL_OPACITY, requireNotNull((fill as FillLayer).fillOpacity.value), 0.0001f)
            assertEquals(COUNTRY_OUTLINE_WIDTH, requireNotNull((outline as LineLayer).lineWidth.value), 0.0001f)
        }
    }

    @Test
    fun theHighlightedCountryGetsAStrongerFillAndAThickerOutline() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val (fill, outline) = createCountryLayers(highlightedCountryCode = "PL")

            assertEquals(
                highlightFor("PL", HIGHLIGHTED_COUNTRY_FILL_OPACITY, COUNTRY_FILL_OPACITY),
                (fill as FillLayer).fillOpacity.expression.toString(),
            )
            assertEquals(
                highlightFor("PL", HIGHLIGHTED_COUNTRY_OUTLINE_WIDTH, COUNTRY_OUTLINE_WIDTH),
                (outline as LineLayer).lineWidth.expression.toString(),
            )
        }
    }

    private fun highlightFor(
        isoCode: String,
        highlighted: Float,
        normal: Float,
    ): String =
        Expression
            .switchCase(
                Expression.eq(Expression.get(COUNTRY_ISO_PROPERTY), Expression.literal(isoCode)),
                Expression.literal(highlighted),
                Expression.literal(normal),
            ).toString()

    private fun Int.toHexColor(): String = "#%06x".format(this and 0xFFFFFF)
}
