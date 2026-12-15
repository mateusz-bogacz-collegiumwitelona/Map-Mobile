package com.example.map.domain.model.trip

data class TripDetails(
    val id: String,
    val draft: TripDraft,
    val segmentDetails: List<TripSegmentDetails> = emptyList(),
)
