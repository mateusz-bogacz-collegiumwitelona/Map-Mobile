package com.example.map.domain.model.analytics

data class TravelAnalytics(
    val totalTrips: Int,
    val totalDistanceKm: Double,
    val transportDistances: TransportDistances,
    val visitedCountriesCount: Int,
    val uniquePlacesCount: Int,
) {
    val hasData: Boolean
        get() =
            totalTrips > 0 ||
                totalDistanceKm > 0.0 ||
                transportDistances.totalKm > 0.0 ||
                visitedCountriesCount > 0 ||
                uniquePlacesCount > 0
}

data class TransportDistances(
    val carKm: Double = 0.0,
    val planeKm: Double = 0.0,
    val trainKm: Double = 0.0,
    val otherKm: Double = 0.0,
) {
    val totalKm: Double
        get() = carKm + planeKm + trainKm + otherKm
}
