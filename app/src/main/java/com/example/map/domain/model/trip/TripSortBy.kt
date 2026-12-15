package com.example.map.domain.model.trip

enum class TripSortBy(
    val apiValue: String,
) {
    START_DATE("startDate"),
    END_DATE("endDate"),
    TITLE("title"),
}
