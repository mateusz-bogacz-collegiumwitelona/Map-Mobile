package com.example.map.domain.model.trip

enum class PlaceSearchError {
    TIMEOUT,
    RATE_LIMITED,
    NETWORK,
    INVALID_QUERY,
    UNKNOWN,
}
