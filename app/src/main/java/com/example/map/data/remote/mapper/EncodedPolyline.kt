package com.example.map.data.remote.mapper

import com.example.map.domain.model.geo.GeoPoint

private const val POLYLINE_FACTOR = 1e5
private const val CHUNK_OFFSET = 63
private const val CHUNK_VALUE_MASK = 0x1f
private const val CHUNK_CONTINUES = 0x20
private const val CHUNK_BITS = 5
private const val MAX_VALUE_SHIFT = 30

fun decodePolyline(encoded: String): List<GeoPoint>? {
    val reader = PolylineReader(encoded)
    val points = mutableListOf<GeoPoint>()
    var latitudeE5 = 0
    var longitudeE5 = 0

    while (reader.hasMore()) {
        latitudeE5 += reader.nextDelta() ?: return null
        longitudeE5 += reader.nextDelta() ?: return null

        val latitude = latitudeE5 / POLYLINE_FACTOR
        val longitude = longitudeE5 / POLYLINE_FACTOR
        if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null

        points += GeoPoint(latitude = latitude, longitude = longitude)
    }

    return points
}

private class PolylineReader(
    private val encoded: String,
) {
    private var index = 0

    fun hasMore(): Boolean = index < encoded.length

    fun nextDelta(): Int? {
        var value = 0
        var shift = 0

        while (index < encoded.length) {
            val chunk = encoded[index++].code - CHUNK_OFFSET
            if (chunk !in 0 until CHUNK_CONTINUES * 2) return null

            value = value or ((chunk and CHUNK_VALUE_MASK) shl shift)
            if (chunk < CHUNK_CONTINUES) {
                return if (value and 1 != 0) (value shr 1).inv() else value shr 1
            }

            shift += CHUNK_BITS
            if (shift >= MAX_VALUE_SHIFT) return null
        }

        return null
    }
}
