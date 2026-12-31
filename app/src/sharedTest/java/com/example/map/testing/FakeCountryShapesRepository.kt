package com.example.map.testing

import com.example.map.domain.model.geo.CountryPolygon
import com.example.map.domain.model.geo.CountryShape
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.repository.CountryShapesRepository

class FakeCountryShapesRepository : CountryShapesRepository {
    val requests = mutableListOf<List<String>>()

    override suspend fun getCountryShapes(isoCodes: Collection<String>): List<CountryShape> {
        requests += isoCodes.toList()
        return isoCodes.distinct().map { countryShape(it) }
    }

    companion object {
        fun countryShape(isoCode: String): CountryShape =
            CountryShape(
                isoCode = isoCode,
                polygons =
                    listOf(
                        CountryPolygon(
                            outline =
                                listOf(
                                    GeoPoint(50.0, 15.0),
                                    GeoPoint(50.0, 16.0),
                                    GeoPoint(51.0, 16.0),
                                    GeoPoint(50.0, 15.0),
                                ),
                        ),
                    ),
            )
    }
}
