package com.example.map.domain.validation

object PlaceValidation {
    private val isoAlpha2 = Regex("[A-Z]{2}")

    fun isValidLatitude(value: Double): Boolean =
        value.isFinite() && value in -90.0..90.0

    fun isValidLongitude(value: Double): Boolean =
        value.isFinite() && value in -180.0..180.0

    fun normalizeCountryCode(value: String?): String? =
        value
            ?.trim()
            ?.uppercase()
            ?.takeIf { isoAlpha2.matches(it) }
}
