package com.example.map.ui.components.map

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.map.domain.model.trip.TransportType
import com.example.map.ui.components.transport.style
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

private const val EMPTY_STYLE_JSON = """{"version":8,"sources":{},"layers":[]}"""

@RunWith(AndroidJUnit4::class)
class RouteBadgeImagesTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun createsOneImageForEachTransportTypeUsedOnTheMap() {
        val lines =
            (TransportType.entries + TransportType.CAR).mapIndexed { index, type ->
                TripMapPolyline(
                    id = "segment-$index",
                    points = emptyList(),
                    color = type.style.color,
                    icon = type.style.icon,
                )
            }
        var images = emptyMap<String, Bitmap>()

        composeRule.setContent { images = rememberRouteBadgeImages(lines) }
        composeRule.waitForIdle()

        assertEquals(lines.mapNotNull { it.toRouteBadge()?.id }.toSet(), images.keys)
        assertEquals(TransportType.entries.size, images.size)

        lines.forEach { line ->
            val image = images.getValue(requireNotNull(line.toRouteBadge()).id)
            val pixels = IntArray(image.width * image.height)
            image.getPixels(pixels, 0, image.width, 0, 0, image.width, image.height)

            assertTrue(line.color.toArgb() in pixels)
            assertTrue(Color.White.toArgb() in pixels)
        }
    }

    @Test
    fun routesWithoutIconsNeedNoImages() {
        var images = mapOf<String, Bitmap>()
        val line = TripMapPolyline(id = "segment-1", points = emptyList(), color = Color.Black)

        composeRule.setContent { images = rememberRouteBadgeImages(listOf(line)) }
        composeRule.waitForIdle()

        assertTrue(images.isEmpty())
    }

    @Test
    fun keepsImagesTheStyleAlreadyHasAndAddsOnlyTheMissingOnes() {
        val style = loadEmptyStyle()

        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            style.addImage("registered", bitmapOfWidth(4))

            style.addMissingImages(
                mapOf(
                    "registered" to bitmapOfWidth(8),
                    "missing" to bitmapOfWidth(6),
                ),
            )

            assertEquals(4, style.getImage("registered")?.width)
            assertEquals(6, style.getImage("missing")?.width)
        }
    }

    private fun loadEmptyStyle(): Style {
        val loadedStyle = CompletableDeferred<Style>()

        composeRule.setContent {
            AndroidView(
                factory = { context ->
                    MapLibre.getInstance(context)
                    MapView(context).apply {
                        onCreate(null)
                        getMapAsync { map ->
                            map.setStyle(Style.Builder().fromJson(EMPTY_STYLE_JSON)) { style ->
                                loadedStyle.complete(style)
                            }
                        }
                    }
                },
            )
        }

        return runBlocking { withTimeout(10_000) { loadedStyle.await() } }
    }

    private fun bitmapOfWidth(width: Int): Bitmap = Bitmap.createBitmap(width, width, Bitmap.Config.ARGB_8888)
}
