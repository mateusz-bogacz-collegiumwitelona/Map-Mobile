package com.example.map.ui.components.transport

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TransportType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransportStylesTest {
    private val styles = TransportType.entries.map { it.style }

    @Test
    fun everyTransportTypeHasItsOwnColorPatternAndIcon() {
        assertEquals(styles.size, styles.map { it.color }.distinct().size)
        assertEquals(styles.size, styles.map { it.linePattern }.distinct().size)
        assertEquals(styles.size, styles.map { it.icon.name }.distinct().size)
    }

    @Test
    fun colorsAreReadableOnLightAndDarkMap() {
        val lightMapLand = Color(0xFFF8F4F0)
        val darkMapLand = Color(0xFF0C0C0C)

        TransportType.entries.forEach { type ->
            listOf(lightMapLand, darkMapLand).forEach { background ->
                val contrast = contrast(type.style.color, background)
                assertTrue("$type has contrast $contrast", contrast >= 3f)
            }
        }
    }

    @Test
    fun whiteIconIsReadableOnEveryColor() {
        TransportType.entries.forEach { type ->
            val contrast = contrast(Color.White, type.style.color)
            assertTrue("$type has contrast $contrast", contrast >= 3f)
        }
    }

    @Test
    fun tripTransportTypesUseTheSameStyles() {
        assertEquals(TransportType.CAR.style, TripTransportType.CAR.style)
        assertEquals(TransportType.PLANE.style, TripTransportType.PLANE.style)
        assertEquals(TransportType.TRAIN.style, TripTransportType.TRAIN.style)
        assertEquals(TransportType.OTHER.style, TripTransportType.OTHER.style)
    }

    private fun contrast(
        first: Color,
        second: Color,
    ): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())

        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
