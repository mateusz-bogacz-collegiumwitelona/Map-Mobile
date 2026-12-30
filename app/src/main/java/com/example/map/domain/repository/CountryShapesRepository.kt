package com.example.map.domain.repository

import com.example.map.domain.model.geo.CountryShape

interface CountryShapesRepository {
    suspend fun getCountryShapes(isoCodes: Collection<String>): List<CountryShape>
}
