package com.example.map.data.local

import com.example.map.domain.model.geo.CountryPolygon
import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.model.geo.GeoPoint
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

private const val ISO_PROPERTY = "iso"
private const val ISO_ALPHA_2_LENGTH = 2
private const val MIN_RING_POINTS = 4

fun parseCountryShapes(geoJson: String): Map<String, CountryShape> {
    val root = Json.parseToJsonElement(geoJson) as? JsonObject ?: return emptyMap()
    val features = root["features"] as? JsonArray ?: return emptyMap()

    return features
        .mapNotNull { it.toCountryShapeOrNull() }
        .associateBy { it.isoCode }
}

private fun JsonElement.toCountryShapeOrNull(): CountryShape? {
    val feature = this as? JsonObject ?: return null
    val properties = feature["properties"] as? JsonObject ?: return null
    val isoCode =
        (properties[ISO_PROPERTY] as? JsonPrimitive)
            ?.contentOrNull
            ?.trim()
            ?.uppercase()
            ?.takeIf { code -> code.length == ISO_ALPHA_2_LENGTH && code.all { it in 'A'..'Z' } }
            ?: return null
    val geometry = feature["geometry"] as? JsonObject ?: return null
    val polygons = geometry.toPolygons().takeIf { it.isNotEmpty() } ?: return null

    return CountryShape(isoCode = isoCode, polygons = polygons)
}

private fun JsonObject.toPolygons(): List<CountryPolygon> {
    val coordinates = this["coordinates"] as? JsonArray ?: return emptyList()

    return when ((this["type"] as? JsonPrimitive)?.contentOrNull) {
        "Polygon" -> listOfNotNull(coordinates.toPolygonOrNull())
        "MultiPolygon" -> coordinates.mapNotNull { (it as? JsonArray)?.toPolygonOrNull() }
        else -> emptyList()
    }
}

private fun JsonArray.toPolygonOrNull(): CountryPolygon? {
    val rings = map { (it as? JsonArray)?.toRingOrNull() }
    val outline = rings.firstOrNull() ?: return null

    return CountryPolygon(outline = outline, holes = rings.drop(1).filterNotNull())
}

private fun JsonArray.toRingOrNull(): List<GeoPoint>? {
    val points = map { (it as? JsonArray)?.toGeoPointOrNull() ?: return null }
    return points.takeIf { it.size >= MIN_RING_POINTS }
}

private fun JsonArray.toGeoPointOrNull(): GeoPoint? {
    if (size < 2) return null
    val longitude = (this[0] as? JsonPrimitive)?.doubleOrNull ?: return null
    val latitude = (this[1] as? JsonPrimitive)?.doubleOrNull ?: return null
    if (latitude !in -90.0..90.0 || longitude !in -180.0..180.0) return null

    return GeoPoint(latitude = latitude, longitude = longitude)
}
