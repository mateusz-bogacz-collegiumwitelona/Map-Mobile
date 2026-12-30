package com.example.map.ui.components.travelmap

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.map.domain.geo.GreatCircle
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.travelmap.TravelMapSegment
import com.example.map.domain.model.travelmap.TravelMapTrip
import com.example.map.domain.model.trip.TransportType
import com.example.map.ui.components.map.APPROXIMATE_ROUTE_LIGHTENING
import com.example.map.ui.components.transport.style
import org.junit.Assert.assertEquals
import org.junit.Test

class TravelMapLinesTest {
    private val warsaw = GeoPoint(52.2297, 21.0122)
    private val poznan = GeoPoint(52.4064, 16.9252)
    private val berlin = GeoPoint(52.52, 13.405)

    @Test
    fun everySegmentBecomesALineThatPointsBackToItsTrip() {
        val lines =
            travelMapLines(
                listOf(
                    trip("a", segment("a1", TripTransportType.TRAIN, warsaw, poznan), segment("a2", TripTransportType.CAR, poznan, berlin)),
                    trip("b", segment("b1", TripTransportType.OTHER, berlin, warsaw)),
                ),
            )

        assertEquals(listOf("travel-a-a1", "travel-a-a2", "travel-b-b1"), lines.lines.map { it.id })
        assertEquals(mapOf("travel-a-a1" to "a", "travel-a-a2" to "a", "travel-b-b1" to "b"), lines.tripIdByLineId)
    }

    @Test
    fun linesUseTheTransportStylesAndKeepRoadGeometry() {
        val line = travelMapLines(listOf(trip("a", segment("a1", TripTransportType.TRAIN, warsaw, poznan, berlin)))).lines.single()
        val style = TransportType.TRAIN.style

        assertEquals(listOf(warsaw, poznan, berlin), line.points)
        assertEquals(style.color, line.color)
        assertEquals(style.linePattern, line.pattern)
        assertEquals(style.icon, line.icon)
        assertEquals(TRAVEL_MAP_LINE_WIDTH, line.width)
    }

    @Test
    fun flightsAreDrawnAsArcsBetweenTheirEnds() {
        val line = travelMapLines(listOf(trip("a", segment("a1", TripTransportType.PLANE, warsaw, berlin, isFallbackRoute = true)))).lines.single()

        assertEquals(GreatCircle.arc(warsaw, berlin), line.points)
    }

    @Test
    fun carRoutesWithoutARoadAreLighter() {
        val approximate =
            travelMapLines(listOf(trip("a", segment("a1", TripTransportType.CAR, warsaw, berlin, isFallbackRoute = true)))).lines.single()
        val road = travelMapLines(listOf(trip("a", segment("a1", TripTransportType.CAR, warsaw, berlin)))).lines.single()
        val carColor = TransportType.CAR.style.color

        assertEquals(lerp(carColor, Color.White, APPROXIMATE_ROUTE_LIGHTENING), approximate.color)
        assertEquals(carColor, road.color)
    }

    @Test
    fun theHighlightedTripIsThickerAndDrawnLast() {
        val lines =
            travelMapLines(
                listOf(
                    trip("a", segment("a1", TripTransportType.TRAIN, warsaw, poznan)),
                    trip("b", segment("b1", TripTransportType.TRAIN, poznan, berlin)),
                ),
                highlightedTripId = "a",
            ).lines

        assertEquals(listOf("travel-b-b1", "travel-a-a1"), lines.map { it.id })
        assertEquals(listOf(TRAVEL_MAP_LINE_WIDTH, HIGHLIGHTED_TRAVEL_MAP_LINE_WIDTH), lines.map { it.width })
    }

    @Test
    fun skipsSegmentsWithoutALine() {
        val lines = travelMapLines(listOf(trip("a", segment("a1", TripTransportType.CAR, warsaw))))

        assertEquals(emptyList<String>(), lines.lines.map { it.id })
        assertEquals(emptyMap<String, String>(), lines.tripIdByLineId)
    }

    private fun trip(
        id: String,
        vararg segments: TravelMapSegment,
    ): TravelMapTrip =
        TravelMapTrip(
            tripId = id,
            title = "Trip $id",
            startDate = "2024-05-01T00:00:00Z",
            endDate = null,
            totalDistanceKm = 0.0,
            segments = segments.toList(),
        )

    private fun segment(
        id: String,
        transportType: TripTransportType,
        vararg points: GeoPoint,
        isFallbackRoute: Boolean = false,
    ): TravelMapSegment =
        TravelMapSegment(
            segmentId = id,
            orderIndex = 0,
            transportType = transportType,
            isFallbackRoute = isFallbackRoute,
            points = points.toList(),
        )
}
