package com.example.map.domain.model

import com.example.map.domain.model.trip.TransportType

enum class TripTransportType(
    val apiValue: String,
    val label: String,
) {
    CAR("Car", "Samochód"),
    PLANE("Plane", "Samolot"),
    TRAIN("Train", "Pociąg"),
    OTHER("Other", "Inny"),
}

fun TripTransportType.toTransportType(): TransportType =
    when (this) {
        TripTransportType.CAR -> TransportType.CAR
        TripTransportType.PLANE -> TransportType.PLANE
        TripTransportType.TRAIN -> TransportType.TRAIN
        TripTransportType.OTHER -> TransportType.OTHER
    }
