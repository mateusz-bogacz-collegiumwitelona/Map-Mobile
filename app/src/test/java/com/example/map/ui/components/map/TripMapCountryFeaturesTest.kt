package com.example.map.ui.components.map

import com.example.map.domain.model.geo.CountryPolygon
import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test
import org.maplibre.geojson.MultiPolygon

class TripMapCountryFeaturesTest {
    private val outline =
        listOf(GeoPoint(49.0, 14.0), GeoPoint(49.0, 24.0), GeoPoint(55.0, 24.0), GeoPoint(55.0, 14.0), GeoPoint(49.0, 14.0))
    private val hole =
        listOf(GeoPoint(51.0, 18.0), GeoPoint(51.0, 19.0), GeoPoint(52.0, 19.0), GeoPoint(52.0, 18.0), GeoPoint(51.0, 18.0))

    @Test
    fun everyCountryBecomesOneTaggedMultiPolygon() {
        val features =
            listOf(
                CountryShape("PL", listOf(CountryPolygon(outline, holes = listOf(hole)))),
                CountryShape("DE", listOf(CountryPolygon(outline), CountryPolygon(hole))),
            ).toCountryFeatures().features().orEmpty()

        assertEquals(listOf("PL", "DE"), features.map { it.getStringProperty(COUNTRY_ISO_PROPERTY) })
        assertEquals(listOf(1, 2), features.map { (it.geometry() as MultiPolygon).coordinates().size })
    }

    @Test
    fun keepsTheOutlineFirstAndTheHolesAfterItInLongitudeLatitudeOrder() {
        val feature =
            listOf(CountryShape("PL", listOf(CountryPolygon(outline, holes = listOf(hole)))))
                .toCountryFeatures()
                .features()
                .orEmpty()
                .single()
        val rings = (feature.geometry() as MultiPolygon).coordinates().single()

        assertEquals(outline.map { it.longitude to it.latitude }, rings[0].map { it.longitude() to it.latitude() })
        assertEquals(hole.map { it.longitude to it.latitude }, rings[1].map { it.longitude() to it.latitude() })
    }

    @Test
    fun skipsCountriesWithoutShapes() {
        val features = listOf(CountryShape("XX", emptyList())).toCountryFeatures().features().orEmpty()

        assertEquals(0, features.size)
    }
}
