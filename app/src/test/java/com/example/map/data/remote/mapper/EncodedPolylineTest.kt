package com.example.map.data.remote.mapper

import com.example.map.domain.model.geo.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EncodedPolylineTest {
    @Test
    fun decodesTheReferenceExample() {
        assertEquals(
            listOf(
                GeoPoint(38.5, -120.2),
                GeoPoint(40.7, -120.95),
                GeoPoint(43.252, -126.453),
            ),
            decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`@"),
        )
    }

    @Test
    fun decodesALineEncodedByTheApi() {
        assertEquals(
            listOf(GeoPoint(52.2297, 21.0122), GeoPoint(52.52, 13.405)),
            decodePolyline("sbx}Hg}f_Ckuw@~wlm@"),
        )
    }

    @Test
    fun decodesALineAcrossTheAntimeridian() {
        assertEquals(
            listOf(GeoPoint(-17.7134, 178.065), GeoPoint(-13.8333, -171.75)),
            decodePolyline("vsbkBgiy}`@sytVvfbvaA"),
        )
    }

    @Test
    fun decodesTheEdgesOfTheMap() {
        assertEquals(
            listOf(GeoPoint(90.0, 180.0), GeoPoint(-90.0, -180.0)),
            decodePolyline("_cidP_gsia@~fsia@~ngtcA"),
        )
    }

    @Test
    fun decodesAnEmptyStringAsNoPoints() {
        assertEquals(emptyList<GeoPoint>(), decodePolyline(""))
    }

    @Test
    fun rejectsAValueCutInTheMiddle() {
        assertNull(decodePolyline("_p~iF~ps|U_ulLnnqC_mqNvxq`"))
    }

    @Test
    fun rejectsALatitudeWithoutALongitude() {
        assertNull(decodePolyline("_p~iF"))
    }

    @Test
    fun rejectsCharactersOutsideTheEncoding() {
        assertNull(decodePolyline("_p~iF ~ps|U"))
    }

    @Test
    fun rejectsCoordinatesOutsideTheMap() {
        assertNull(decodePolyline("acidP?"))
    }

    @Test
    fun rejectsValuesTooLongForACoordinate() {
        assertNull(decodePolyline("~~~~~~~??"))
    }
}
