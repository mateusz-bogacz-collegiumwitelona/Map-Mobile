package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.response.trip.PhotonFeatureDto
import com.example.map.data.remote.dto.response.trip.PhotonGeometryDto
import com.example.map.data.remote.dto.response.trip.PhotonPropertiesDto
import com.example.map.data.remote.dto.response.trip.PhotonSearchResponseDto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhotonMapperTest {
    @Test
    fun mapsFeatureIntoPlaceOption() {
        val response =
            responseWith(
                feature(
                    name = "Wrocław",
                    country = "Polska",
                    countryCode = "pl",
                    osmId = 123L,
                    osmType = "N",
                    coordinates = listOf(17.0385, 51.1079),
                ),
            )

        val places = PhotonMapper.toPlaceOptions(response)

        assertEquals(1, places.size)
        val place = places.single()
        assertEquals("N:123", place.id)
        assertEquals("Wrocław", place.name)
        assertEquals("Polska", place.countryName)
        assertEquals("PL", place.countryCode)
        assertEquals(51.1079, place.latitude, 0.000001)
        assertEquals(17.0385, place.longitude, 0.000001)
    }

    @Test
    fun skipsFeaturesWithoutName() {
        val response =
            responseWith(
                feature(name = null, coordinates = listOf(17.0, 51.0)),
            )

        assertTrue(PhotonMapper.toPlaceOptions(response).isEmpty())
    }

    @Test
    fun skipsFeaturesWithoutCoordinates() {
        val response =
            responseWith(
                feature(coordinates = emptyList()),
            )

        assertTrue(PhotonMapper.toPlaceOptions(response).isEmpty())
    }

    @Test
    fun skipsFeaturesWithOutOfRangeCoordinates() {
        val response =
            responseWith(
                feature(coordinates = listOf(17.0, 91.0)),
                feature(name = "Other", coordinates = listOf(181.0, 51.0)),
            )

        assertTrue(PhotonMapper.toPlaceOptions(response).isEmpty())
    }

    @Test
    fun skipsFeaturesWithNonFiniteCoordinates() {
        val response =
            responseWith(
                feature(coordinates = listOf(Double.NaN, 51.0)),
                feature(name = "Other", coordinates = listOf(17.0, Double.POSITIVE_INFINITY)),
            )

        assertTrue(PhotonMapper.toPlaceOptions(response).isEmpty())
    }

    @Test
    fun skipsFeaturesWithoutValidIsoCountryCode() {
        val response =
            responseWith(
                feature(countryCode = null),
                feature(name = "Other", countryCode = "POL"),
                feature(name = "Third", countryCode = "1A"),
            )

        assertTrue(PhotonMapper.toPlaceOptions(response).isEmpty())
    }

    @Test
    fun skipsFeaturesWithoutStableIdentifier() {
        val response =
            responseWith(
                feature(osmId = null),
                feature(name = "Other", osmType = null),
            )

        assertTrue(PhotonMapper.toPlaceOptions(response).isEmpty())
    }

    @Test
    fun deduplicatesFeaturesByOsmIdentifier() {
        val response =
            responseWith(
                feature(name = "Wrocław"),
                feature(name = "Wrocław duplicate"),
            )

        val places = PhotonMapper.toPlaceOptions(response)

        assertEquals(1, places.size)
        assertEquals("Wrocław", places.single().name)
    }

    @Test
    fun handlesNullResponse() {
        assertTrue(PhotonMapper.toPlaceOptions(null).isEmpty())
        assertNull(PhotonMapper.toPlaceOptions(PhotonSearchResponseDto()).firstOrNull())
    }

    private fun responseWith(vararg features: PhotonFeatureDto) = PhotonSearchResponseDto(features = features.toList())

    private fun feature(
        name: String? = "Wrocław",
        country: String? = "Polska",
        countryCode: String? = "PL",
        osmId: Long? = 123L,
        osmType: String? = "N",
        coordinates: List<Double> = listOf(17.0385, 51.1079),
    ) = PhotonFeatureDto(
        properties =
            PhotonPropertiesDto(
                name = name,
                country = country,
                countryCode = countryCode,
                osmId = osmId,
                osmType = osmType,
            ),
        geometry = PhotonGeometryDto(coordinates = coordinates),
    )
}
