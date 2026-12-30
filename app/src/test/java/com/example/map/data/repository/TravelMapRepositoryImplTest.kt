package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.response.trip.TravelMapResponse
import com.example.map.data.remote.service.TravelMapApiService
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.travelmap.TravelMap
import com.example.map.domain.model.travelmap.TravelMapCountry
import com.example.map.domain.model.travelmap.TravelMapError
import com.example.map.domain.model.travelmap.TravelMapResult
import com.example.map.domain.model.travelmap.TravelMapSegment
import com.example.map.domain.model.travelmap.TravelMapTrip
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class TravelMapRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val service = FakeTravelMapApiService()
    private val repository = TravelMapRepositoryImpl(travelMapApiService = service, json = json)

    @Test
    fun readsTheTravelMapPayloadSentByTheApi() =
        runTest {
            service.response = Response.success(json.decodeFromString(API_PAYLOAD))

            val result = repository.getTravelMap()

            assertEquals(
                TravelMapResult.Success(
                    TravelMap(
                        countries =
                            listOf(
                                TravelMapCountry(
                                    isoCode = "PL",
                                    tripCount = 2,
                                    firstVisitedAt = "2024-05-01T00:00:00",
                                    lastVisitedAt = "2024-08-20T00:00:00",
                                ),
                                TravelMapCountry(
                                    isoCode = "DE",
                                    tripCount = 1,
                                    firstVisitedAt = "2024-05-01T00:00:00",
                                    lastVisitedAt = "2024-05-05T00:00:00",
                                ),
                            ),
                        trips =
                            listOf(
                                TravelMapTrip(
                                    tripId = "7d6c2f1e-0000-4000-8000-000000000001",
                                    title = "Berlin",
                                    startDate = "2024-05-01T00:00:00",
                                    endDate = "2024-05-05T00:00:00",
                                    totalDistanceKm = 573.4,
                                    segments =
                                        listOf(
                                            TravelMapSegment(
                                                segmentId = "7d6c2f1e-0000-4000-8000-000000000002",
                                                orderIndex = 0,
                                                transportType = TripTransportType.TRAIN,
                                                isFallbackRoute = false,
                                                points = listOf(GeoPoint(52.2297, 21.0122), GeoPoint(52.52, 13.405)),
                                            ),
                                        ),
                                ),
                            ),
                    ),
                ),
                result,
            )
        }

    @Test
    fun sendsTheTrimmedUserIdAndYear() =
        runTest {
            repository.getTravelMap(userId = "  user-1  ", year = 2024)

            assertEquals("user-1", service.lastUserId)
            assertEquals(2024, service.lastYear)
        }

    @Test
    fun sendsNoUserIdOrYearForTheOwnAllTimeMap() =
        runTest {
            repository.getTravelMap(userId = "   ", year = null)

            assertNull(service.lastUserId)
            assertNull(service.lastYear)
        }

    @Test
    fun mapsApiErrorsWithTheirMessage() =
        runTest {
            service.response = errorResponse(404, "COMMON_002", "Profile is private")
            assertEquals(
                TravelMapResult.Failure(TravelMapError.NOT_FOUND, "Profile is private"),
                repository.getTravelMap(userId = "user-2"),
            )

            service.response = errorResponse(429, "COMMON_005", "Too many")
            assertEquals(
                TravelMapResult.Failure(TravelMapError.RATE_LIMITED, "Too many"),
                repository.getTravelMap(),
            )

            service.response = errorResponse(401, null, null)
            assertEquals(
                TravelMapResult.Failure(TravelMapError.UNAUTHORIZED, null),
                repository.getTravelMap(),
            )
        }

    @Test
    fun treatsASuccessWithoutDataAsUnknown() =
        runTest {
            service.response = Response.success(ApiEnvelope(isSuccess = true, data = null))

            assertEquals(
                TravelMapResult.Failure(TravelMapError.UNKNOWN, null),
                repository.getTravelMap(),
            )
        }

    @Test
    fun mapsNetworkAndUnexpectedFailures() =
        runTest {
            service.exception = IOException("Offline")
            assertEquals(
                TravelMapResult.Failure(TravelMapError.NETWORK, null),
                repository.getTravelMap(),
            )

            service.exception = IllegalStateException("Unexpected")
            assertEquals(
                TravelMapResult.Failure(TravelMapError.UNKNOWN, "Unexpected"),
                repository.getTravelMap(),
            )
        }

    @Test
    fun rethrowsCancellation() =
        runTest {
            service.exception = CancellationException("Cancelled")

            val error = runCatching { repository.getTravelMap() }.exceptionOrNull()

            assertTrue(error is CancellationException)
        }

    private fun errorResponse(
        status: Int,
        errorCode: String?,
        message: String?,
    ): Response<ApiEnvelope<TravelMapResponse>> {
        val codePart = errorCode?.let { ",\"errorCode\":\"$it\"" }.orEmpty()
        val messagePart = message?.let { ",\"message\":\"$it\"" }.orEmpty()
        val body = "{\"isSuccess\":false$codePart$messagePart}"
        return Response.error(status, body.toResponseBody("application/json".toMediaType()))
    }

    private companion object {
        const val API_PAYLOAD =
            """
            {
              "isSuccess": true,
              "statusCode": 200,
              "data": {
                "visitedCountries": [
                  { "isoCode": "PL", "tripCount": 2, "firstVisitedAt": "2024-05-01T00:00:00", "lastVisitedAt": "2024-08-20T00:00:00" },
                  { "isoCode": "DE", "tripCount": 1, "firstVisitedAt": "2024-05-01T00:00:00", "lastVisitedAt": "2024-05-05T00:00:00" }
                ],
                "trips": [
                  {
                    "tripId": "7d6c2f1e-0000-4000-8000-000000000001",
                    "title": "Berlin",
                    "startDate": "2024-05-01T00:00:00",
                    "endDate": "2024-05-05T00:00:00",
                    "totalDistanceKm": 573.4,
                    "segments": [
                      {
                        "segmentId": "7d6c2f1e-0000-4000-8000-000000000002",
                        "orderIndex": 0,
                        "transportType": "Train",
                        "isFallbackRoute": false,
                        "encodedPolyline": "sbx}Hg}f_Ckuw@~wlm@"
                      }
                    ]
                  }
                ],
                "places": [
                  { "placeId": "7d6c2f1e-0000-4000-8000-000000000003", "name": "Warszawa", "latitude": 52.2297, "longitude": 21.0122, "countryCode": "PL" }
                ],
                "bounds": { "minLatitude": 52.2297, "minLongitude": 13.405, "maxLatitude": 52.52, "maxLongitude": 21.0122 }
              }
            }
            """
    }
}

private class FakeTravelMapApiService : TravelMapApiService {
    var response: Response<ApiEnvelope<TravelMapResponse>> =
        Response.success(ApiEnvelope(isSuccess = true, data = TravelMapResponse()))
    var exception: Exception? = null
    var lastUserId: String? = null
    var lastYear: Int? = null

    override suspend fun getTravelMap(
        userId: String?,
        year: Int?,
    ): Response<ApiEnvelope<TravelMapResponse>> {
        lastUserId = userId
        lastYear = year
        exception?.let { throw it }
        return response
    }
}
