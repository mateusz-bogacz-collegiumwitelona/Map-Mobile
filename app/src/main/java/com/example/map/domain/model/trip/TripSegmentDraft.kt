package com.example.map.domain.model.trip

import com.example.map.domain.model.TripTransportType

data class TripSegmentDraft(
    val id: Long,
    val serverSegmentId: String? = null,
    val origin: PlaceOption? = null,
    val destination: PlaceOption? = null,
    val transportType: TripTransportType = TripTransportType.CAR,
)
