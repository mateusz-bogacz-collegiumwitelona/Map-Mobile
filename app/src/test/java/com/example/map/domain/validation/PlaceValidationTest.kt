package com.example.map.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaceValidationTest {

    @Test
    fun acceptsCoordinatesWithinValidRanges() {
        assertTrue(PlaceValidation.isValidLatitude(-90.0))
        assertTrue(PlaceValidation.isValidLatitude(90.0))
        assertTrue(PlaceValidation.isValidLatitude(52.2297))
        assertTrue(PlaceValidation.isValidLongitude(-180.0))
        assertTrue(PlaceValidation.isValidLongitude(180.0))
        assertTrue(PlaceValidation.isValidLongitude(21.0122))
    }

    @Test
    fun rejectsCoordinatesOutsideValidRanges() {
        assertFalse(PlaceValidation.isValidLatitude(-90.0001))
        assertFalse(PlaceValidation.isValidLatitude(90.0001))
        assertFalse(PlaceValidation.isValidLongitude(-180.0001))
        assertFalse(PlaceValidation.isValidLongitude(180.0001))
    }

    @Test
    fun rejectsNonFiniteCoordinates() {
        assertFalse(PlaceValidation.isValidLatitude(Double.NaN))
        assertFalse(PlaceValidation.isValidLatitude(Double.POSITIVE_INFINITY))
        assertFalse(PlaceValidation.isValidLongitude(Double.NaN))
        assertFalse(PlaceValidation.isValidLongitude(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun normalizesCountryCodeToUppercaseIsoAlpha2() {
        assertEquals("PL", PlaceValidation.normalizeCountryCode("pl"))
        assertEquals("DE", PlaceValidation.normalizeCountryCode(" De "))
    }

    @Test
    fun rejectsInvalidCountryCodes() {
        assertNull(PlaceValidation.normalizeCountryCode(null))
        assertNull(PlaceValidation.normalizeCountryCode(""))
        assertNull(PlaceValidation.normalizeCountryCode("POL"))
        assertNull(PlaceValidation.normalizeCountryCode("1A"))
    }
}
