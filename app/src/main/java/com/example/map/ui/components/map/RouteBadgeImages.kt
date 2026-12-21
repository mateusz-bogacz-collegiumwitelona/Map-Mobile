package com.example.map.ui.components.map

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.maplibre.android.maps.Style
import kotlin.math.roundToInt

private val BadgeSize = 26.dp
private val BadgeBorder = 1.5.dp
private val BadgeIconPadding = 5.5.dp

@Composable
internal fun rememberRouteBadgeImages(polylines: List<TripMapPolyline>): Map<String, Bitmap> =
    polylines
        .mapNotNull { it.toRouteBadge() }
        .distinct()
        .associate { badge ->
            key(badge) { badge.id to rememberRouteBadgeImage(badge) }
        }

internal fun Style.addMissingImages(images: Map<String, Bitmap>) {
    images.forEach { (id, image) ->
        if (getImage(id) == null) addImage(id, image)
    }
}

@Composable
private fun rememberRouteBadgeImage(badge: RouteBadge): Bitmap {
    val painter = rememberVectorPainter(badge.icon)
    val density = LocalDensity.current

    return remember(badge, painter, density) {
        val sizePx = with(density) { BadgeSize.toPx() }.roundToInt()
        val image = ImageBitmap(sizePx, sizePx)

        CanvasDrawScope().draw(
            density = density,
            layoutDirection = LayoutDirection.Ltr,
            canvas = Canvas(image),
            size = Size(sizePx.toFloat(), sizePx.toFloat()),
        ) {
            drawCircle(color = Color.White)
            drawCircle(
                color = badge.color,
                radius = size.minDimension / 2 - BadgeBorder.toPx(),
            )
            inset(BadgeIconPadding.toPx()) {
                with(painter) {
                    draw(size = size, colorFilter = ColorFilter.tint(Color.White))
                }
            }
        }

        image.asAndroidBitmap()
    }
}
