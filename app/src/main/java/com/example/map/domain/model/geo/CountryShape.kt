package com.example.map.domain.model.geo

data class CountryShape(
    val isoCode: String,
    val polygons: List<CountryPolygon>,
)

data class CountryPolygon(
    val outline: List<GeoPoint>,
    val holes: List<List<GeoPoint>> = emptyList(),
)
