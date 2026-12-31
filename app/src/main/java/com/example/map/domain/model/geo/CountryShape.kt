package com.example.map.domain.model.geo

data class CountryShape(
    val isoCode: String,
    val polygons: List<CountryPolygon>,
)
