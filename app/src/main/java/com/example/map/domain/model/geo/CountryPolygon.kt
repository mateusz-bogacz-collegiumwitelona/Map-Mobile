package com.example.map.domain.model.geo

data class CountryPolygon(
    val outline: List<GeoPoint>,
    val holes: List<List<GeoPoint>> = emptyList(),
)
