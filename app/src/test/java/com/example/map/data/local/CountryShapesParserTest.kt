package com.example.map.data.local

import com.example.map.domain.model.geo.CountryPolygon
import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class CountryShapesParserTest {
    @Test
    fun readsPolygonsAndMultiPolygonsByIsoCode() {
        val shapes =
            parseCountryShapes(
                featureCollection(
                    feature("PL", polygon(square(14.0, 49.0, 24.0, 55.0))),
                    feature("ID", multiPolygon(polygon(square(95.0, -6.0, 106.0, 6.0)), polygon(square(110.0, -9.0, 115.0, -6.0)))),
                ),
            )

        assertEquals(setOf("PL", "ID"), shapes.keys)
        assertEquals(
            CountryShape(isoCode = "PL", polygons = listOf(CountryPolygon(outline = squarePoints(14.0, 49.0, 24.0, 55.0)))),
            shapes["PL"],
        )
        assertEquals(2, shapes.getValue("ID").polygons.size)
    }

    @Test
    fun keepsHolesInsideACountry() {
        val shapes =
            parseCountryShapes(
                featureCollection(feature("ZA", polygon(square(16.0, -35.0, 33.0, -22.0), square(27.0, -30.7, 29.5, -28.6)))),
            )

        assertEquals(
            listOf(squarePoints(27.0, -30.7, 29.5, -28.6)),
            shapes.getValue("ZA").polygons.single().holes,
        )
    }

    @Test
    fun normalizesTheIsoCode() {
        val shapes = parseCountryShapes(featureCollection(feature(" pl ", polygon(square(14.0, 49.0, 24.0, 55.0)))))

        assertEquals(setOf("PL"), shapes.keys)
    }

    @Test
    fun skipsFeaturesWithoutAUsableIsoCode() {
        val shapes =
            parseCountryShapes(
                featureCollection(
                    feature("-99", polygon(square(20.0, 42.0, 21.0, 43.0))),
                    feature("POL", polygon(square(14.0, 49.0, 24.0, 55.0))),
                    feature("", polygon(square(14.0, 49.0, 24.0, 55.0))),
                    """{"type":"Feature","properties":{},"geometry":${polygon(square(1.0, 1.0, 2.0, 2.0))}}""",
                ),
            )

        assertEquals(emptyMap<String, CountryShape>(), shapes)
    }

    @Test
    fun dropsBrokenPolygonsButKeepsTheRestOfTheCountry() {
        val shapes =
            parseCountryShapes(
                featureCollection(
                    feature(
                        "ID",
                        multiPolygon(
                            polygon(square(95.0, -6.0, 106.0, 6.0)),
                            polygon("[[1,1],[2,2],[1,1]]"),
                            polygon("[[0,0],[0,200],[1,1],[0,0]]"),
                        ),
                    ),
                ),
            )

        assertEquals(
            listOf(CountryPolygon(outline = squarePoints(95.0, -6.0, 106.0, 6.0))),
            shapes.getValue("ID").polygons,
        )
    }

    @Test
    fun skipsCountriesWithoutAnyUsableShape() {
        val shapes =
            parseCountryShapes(
                featureCollection(
                    feature("AA", polygon("[[1,1],[2,2],[1,1]]")),
                    feature("BB", """{"type":"Point","coordinates":[1,1]}"""),
                ),
            )

        assertEquals(emptyMap<String, CountryShape>(), shapes)
    }

    @Test
    fun readsNothingFromSomethingThatIsNotAFeatureCollection() {
        assertEquals(emptyMap<String, CountryShape>(), parseCountryShapes("[]"))
        assertEquals(emptyMap<String, CountryShape>(), parseCountryShapes("""{"type":"FeatureCollection"}"""))
    }

    private fun featureCollection(vararg features: String): String =
        """{"type":"FeatureCollection","features":[${features.joinToString(",")}]}"""

    private fun feature(
        isoCode: String,
        geometry: String,
    ): String = """{"type":"Feature","properties":{"iso":"$isoCode"},"geometry":$geometry}"""

    private fun polygon(vararg rings: String): String = """{"type":"Polygon","coordinates":[${rings.joinToString(",")}]}"""

    private fun multiPolygon(vararg polygons: String): String {
        val coordinates = polygons.map { it.substringAfter("\"coordinates\":").removeSuffix("}") }
        return """{"type":"MultiPolygon","coordinates":[${coordinates.joinToString(",")}]}"""
    }

    private fun square(
        west: Double,
        south: Double,
        east: Double,
        north: Double,
    ): String = "[[$west,$south],[$east,$south],[$east,$north],[$west,$north],[$west,$south]]"

    private fun squarePoints(
        west: Double,
        south: Double,
        east: Double,
        north: Double,
    ): List<GeoPoint> =
        listOf(
            GeoPoint(south, west),
            GeoPoint(south, east),
            GeoPoint(north, east),
            GeoPoint(north, west),
            GeoPoint(south, west),
        )
}
