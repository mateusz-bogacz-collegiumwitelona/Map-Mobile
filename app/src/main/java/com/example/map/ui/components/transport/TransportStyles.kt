package com.example.map.ui.components.transport

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Commute
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Flight
import androidx.compose.material.icons.filled.Train
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.toTransportType
import com.example.map.domain.model.trip.TransportType
import com.example.map.ui.components.map.RouteLinePattern
import com.example.map.ui.theme.TransportCar
import com.example.map.ui.theme.TransportOther
import com.example.map.ui.theme.TransportPlane
import com.example.map.ui.theme.TransportTrain

val TransportType.style: TransportStyle
    get() =
        when (this) {
            TransportType.CAR ->
                TransportStyle(
                    color = TransportCar,
                    linePattern = RouteLinePattern.SOLID,
                    icon = Icons.Default.DirectionsCar,
                )

            TransportType.PLANE ->
                TransportStyle(
                    color = TransportPlane,
                    linePattern = RouteLinePattern.DOTTED,
                    icon = Icons.Default.Flight,
                )

            TransportType.TRAIN ->
                TransportStyle(
                    color = TransportTrain,
                    linePattern = RouteLinePattern.DASHED,
                    icon = Icons.Default.Train,
                )

            TransportType.OTHER ->
                TransportStyle(
                    color = TransportOther,
                    linePattern = RouteLinePattern.DASH_DOTTED,
                    icon = Icons.Default.Commute,
                )
        }

val TripTransportType.style: TransportStyle
    get() = toTransportType().style
