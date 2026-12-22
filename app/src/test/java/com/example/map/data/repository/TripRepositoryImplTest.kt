package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.request.trip.UpsertTripRequest
import com.example.map.data.remote.dto.response.trip.TripDetailsResponse
import com.example.map.data.remote.dto.response.trip.TripPageResponse
import com.example.map.data.remote.dto.response.trip.TripRouteCoordinateResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripRouteSegmentResponse
import com.example.map.data.remote.dto.response.trip.TripSummaryResponse
import com.example.map.data.remote.dto.response.trip.VisitedCountryResponse
import com.example.map.data.remote.service.TripApiService
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.TripDraft
import com.example.map.domain.model.trip.TripRoute
import com.example.map.domain.model.trip.TripRouteSegment
import com.example.map.domain.model.trip.TripSaveError
import com.example.map.domain.model.trip.TripSaveResult
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripSummary
import com.example.map.domain.model.trip.TripsError
import com.example.map.domain.model.trip.TripsResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException

class TripRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val service = FakeTripApiService()
    private val repository = TripRepositoryImpl(service, json)

    @Test
    fun mapsSuccessfulPagedResponseAndTransportTypes() =
        runTest {
            service.response =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            PagedResponse(
                                items =
                                    listOf(
                                        TripSummaryResponse(
                                            id = "trip-1",
                                            title = "Wakacje",
                                            description = "Opis",
                                            startDate = "2026-07-01T10:00:00Z",
                                            endDate = "2026-07-10T18:00:00Z",
                                            totalDistance = 1234.5,
                                            transportTypes = listOf("Plane", " car ", "TRAIN", "Ship"),
                                        ),
                                    ),
                                pageNumber = 2,
                                pageSize = 10,
                                totalCount = 25,
                                totalPages = 3,
                                hasPreviousPage = true,
                                hasNextPage = true,
                            ),
                    ),
                )

            val result =
                repository.getUserTrips(
                    pageNumber = 2,
                    pageSize = 10,
                    sortBy = TripSortBy.START_DATE,
                    sortDescending = false,
                    searchTerm = "  Wakacje  ",
                )

            assertEquals(
                TripsResult.Success(
                    PagedData(
                        items =
                            listOf(
                                TripSummary(
                                    id = "trip-1",
                                    title = "Wakacje",
                                    description = "Opis",
                                    startDate = "2026-07-01T10:00:00Z",
                                    endDate = "2026-07-10T18:00:00Z",
                                    totalDistance = 1234.5,
                                    transportTypes =
                                        listOf(
                                            TransportType.PLANE,
                                            TransportType.CAR,
                                            TransportType.TRAIN,
                                            TransportType.OTHER,
                                        ),
                                ),
                            ),
                        pageNumber = 2,
                        pageSize = 10,
                        totalCount = 25,
                        totalPages = 3,
                        hasPreviousPage = true,
                        hasNextPage = true,
                    ),
                ),
                result,
            )
            assertEquals(2, service.lastPageNumber)
            assertEquals(10, service.lastPageSize)
            assertEquals("startDate", service.lastSortBy)
            assertEquals(false, service.lastSortDescending)
            assertEquals("Wakacje", service.lastSearchTerm)
        }

    @Test
    fun normalizesBlankSearchTermToNull() =
        runTest {
            repository.getUserTrips(searchTerm = "    ")

            assertNull(service.lastSearchTerm)
        }

    @Test
    fun mapsRateLimitErrorCode() =
        runTest {
            service.response =
                errorResponse(
                    status = 429,
                    errorCode = "COMMON_005",
                    message = "Too many requests",
                )

            assertEquals(
                TripsResult.Failure(TripsError.RATE_LIMITED, "Too many requests"),
                repository.getUserTrips(),
            )
        }

    @Test
    fun mapsRateLimitStatusWithoutErrorCode() =
        runTest {
            service.response = errorResponse(status = 429)

            assertEquals(
                TripsResult.Failure(TripsError.RATE_LIMITED),
                repository.getUserTrips(),
            )
        }

    @Test
    fun mapsUnauthorizedStatuses() =
        runTest {
            service.response = errorResponse(status = 401)
            assertEquals(
                TripsResult.Failure(TripsError.UNAUTHORIZED),
                repository.getUserTrips(),
            )

            service.response = errorResponse(status = 403)
            assertEquals(
                TripsResult.Failure(TripsError.UNAUTHORIZED),
                repository.getUserTrips(),
            )
        }

    @Test
    fun mapsNetworkFailure() =
        runTest {
            service.exception = IOException("offline")

            assertEquals(
                TripsResult.Failure(TripsError.NETWORK),
                repository.getUserTrips(),
            )
        }

    @Test
    fun mapsUnknownErrorWithBackendMessage() =
        runTest {
            service.response =
                errorResponse(
                    status = 500,
                    errorCode = "SERVER_500",
                    message = "Server error",
                )

            assertEquals(
                TripsResult.Failure(TripsError.UNKNOWN, "Server error"),
                repository.getUserTrips(),
            )
        }

    @Test
    fun rethrowsCancellationException() =
        runTest {
            service.exception = CancellationException("cancelled")

            try {
                repository.getUserTrips()
                fail("Expected CancellationException to be rethrown")
            } catch (_: CancellationException) {
            }
        }

    @Test
    fun getTripRoutesMapsResponseAndForwardsRequestedYear() =
        runTest {
            service.routesResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            listOf(
                                TripRouteResponse(
                                    tripId = "trip-1",
                                    title = "Wyjazd",
                                    startDate = "2026-05-01T00:00:00Z",
                                    segments =
                                        listOf(
                                            TripRouteSegmentResponse(
                                                segmentId = "segment-1",
                                                orderIndex = 0,
                                                transportType = "CAR",
                                                distanceKm = 300.0,
                                                isFallbackRoute = true,
                                                originName = "Wrocław",
                                                destinationName = "Warszawa",
                                                coordinates =
                                                    listOf(
                                                        TripRouteCoordinateResponse(51.1079, 17.0385),
                                                        TripRouteCoordinateResponse(52.2297, 21.0122),
                                                    ),
                                            ),
                                        ),
                                ),
                            ),
                    ),
                )

            val result = repository.getTripRoutes(year = 2026)

            assertEquals(2026, service.lastRequestedYear)
            assertEquals(
                listOf(
                    TripRoute(
                        tripId = "trip-1",
                        segments =
                            listOf(
                                TripRouteSegment(
                                    segmentId = "segment-1",
                                    orderIndex = 0,
                                    transportType = TripTransportType.CAR,
                                    distanceKm = 300.0,
                                    isFallbackRoute = true,
                                    originName = "Wrocław",
                                    destinationName = "Warszawa",
                                    coordinates =
                                        listOf(
                                            GeoPoint(51.1079, 17.0385),
                                            GeoPoint(52.2297, 21.0122),
                                        ),
                                ),
                            ),
                    ),
                ),
                result,
            )
        }

    @Test
    fun getTripRoutesReturnsEmptyListForSuccessfulEmptyResponse() =
        runTest {
            service.routesResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data = emptyList(),
                    ),
                )

            assertEquals(emptyList<TripRoute>(), repository.getTripRoutes(year = 2026))
            assertEquals(2026, service.lastRequestedYear)
        }

    @Test
    fun getTripRoutesThrowsIOExceptionForApiError() =
        runTest {
            service.routesResponse =
                routeErrorResponse(
                    status = 503,
                    message = "Nie udało się pobrać tras.",
                )

            try {
                repository.getTripRoutes(year = 2026)
                fail("Expected IOException")
            } catch (exception: IOException) {
                assertEquals("Nie udało się pobrać tras.", exception.message)
            }
        }

    @Test
    fun savingSendsTheTripAndReturnsSuccess() =
        runTest {
            assertEquals(TripSaveResult.Success, repository.createTrip(tripDraft))
            assertEquals(TripSaveResult.Success, repository.updateTrip("trip-1", tripDraft))

            assertEquals(listOf("Wyjazd", "Wyjazd"), service.savedRequests.map { it.title })
        }

    @Test
    fun savingMapsApiErrors() =
        runTest {
            mapOf(
                (400 to "TRIP_011") to TripSaveError.INVALID_WAYPOINTS,
                (400 to "TRIP_004") to TripSaveError.INVALID_DATA,
                (403 to null) to TripSaveError.UNAUTHORIZED,
                (429 to "COMMON_005") to TripSaveError.RATE_LIMITED,
                (429 to null) to TripSaveError.RATE_LIMITED,
                (500 to null) to TripSaveError.UNKNOWN,
            ).forEach { (response, expected) ->
                val (status, errorCode) = response
                service.saveResponse = { saveErrorResponse(status, errorCode) }

                assertEquals(TripSaveResult.Failure(expected), repository.createTrip(tripDraft))
                assertEquals(
                    TripSaveResult.Failure(expected),
                    repository.updateTrip("trip-1", tripDraft),
                )
            }
        }

    @Test
    fun savingTellsTimeoutApartFromNoConnection() =
        runTest {
            service.saveResponse = { throw InterruptedIOException("timeout") }
            assertEquals(
                TripSaveResult.Failure(TripSaveError.TIMEOUT),
                repository.createTrip(tripDraft),
            )

            service.saveResponse = { throw IOException("offline") }
            assertEquals(
                TripSaveResult.Failure(TripSaveError.NETWORK),
                repository.createTrip(tripDraft),
            )
        }

    private val tripDraft =
        TripDraft(
            title = "Wyjazd",
            description = null,
            startDateMillis = 0L,
            endDateMillis = null,
            segments = emptyList(),
        )

    private fun saveErrorResponse(
        status: Int,
        errorCode: String?,
    ): Response<ApiEnvelope<JsonObject>> =
        Response.error(
            status,
            json
                .encodeToString(ApiEnvelope<JsonObject>(isSuccess = false, errorCode = errorCode))
                .toResponseBody("application/json".toMediaType()),
        )

    private fun routeErrorResponse(
        status: Int,
        message: String,
    ): Response<ApiEnvelope<List<TripRouteResponse>>> {
        val body =
            json.encodeToString(
                ApiEnvelope<List<TripRouteResponse>>(
                    isSuccess = false,
                    message = message,
                ),
            )

        return Response.error(
            status,
            body.toResponseBody("application/json".toMediaType()),
        )
    }

    private fun errorResponse(
        status: Int,
        errorCode: String? = null,
        message: String? = null,
    ): Response<ApiEnvelope<PagedResponse<TripSummaryResponse>>> {
        val body =
            json.encodeToString(
                ApiEnvelope<PagedResponse<TripSummaryResponse>>(
                    isSuccess = false,
                    message = message,
                    errorCode = errorCode,
                ),
            )
        return Response.error(
            status,
            body.toResponseBody("application/json".toMediaType()),
        )
    }
}

private class FakeTripApiService : TripApiService {
    var response: Response<ApiEnvelope<PagedResponse<TripSummaryResponse>>> =
        Response.success(
            ApiEnvelope(
                isSuccess = true,
                data = PagedResponse(),
            ),
        )
    var exception: Exception? = null

    var routesResponse: Response<ApiEnvelope<List<TripRouteResponse>>> =
        Response.success(
            ApiEnvelope(
                isSuccess = true,
                data = emptyList(),
            ),
        )
    var routesException: Exception? = null
    var saveResponse: () -> Response<ApiEnvelope<JsonObject>> = {
        Response.success(ApiEnvelope(isSuccess = true))
    }
    val savedRequests = mutableListOf<UpsertTripRequest>()
    var lastRequestedYear: Int? = null
    var lastPageNumber: Int? = null
    var lastPageSize: Int? = null
    var lastSortBy: String? = null
    var lastSortDescending: Boolean? = null
    var lastSearchTerm: String? = null
    var lastUserId: String? = null

    override suspend fun getUserTrips(
        pageNumber: Int?,
        pageSize: Int?,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?,
        userId: String?,
    ): Response<ApiEnvelope<PagedResponse<TripSummaryResponse>>> {
        lastPageNumber = pageNumber
        lastPageSize = pageSize
        lastSortBy = sortBy
        lastSortDescending = sortDescending
        lastSearchTerm = searchTerm
        lastUserId = userId
        exception?.let { throw it }
        return response
    }

    override suspend fun getTrips(
        pageNumber: Int,
        pageSize: Int,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?,
    ): Response<ApiEnvelope<TripPageResponse>> = throw NotImplementedError()

    override suspend fun getTripRoutes(
        year: Int?,
        userId: String?,
    ): Response<ApiEnvelope<List<TripRouteResponse>>> {
        lastRequestedYear = year
        routesException?.let { throw it }
        return routesResponse
    }

    override suspend fun getTripDetails(tripId: String): Response<ApiEnvelope<TripDetailsResponse>> = throw NotImplementedError()

    override suspend fun createTrip(request: UpsertTripRequest): Response<ApiEnvelope<JsonObject>> {
        savedRequests += request
        return saveResponse()
    }

    override suspend fun updateTrip(
        tripId: String,
        request: UpsertTripRequest,
    ): Response<ApiEnvelope<JsonObject>> {
        savedRequests += request
        return saveResponse()
    }

    override suspend fun deleteTrip(tripId: String): Response<ApiEnvelope<Unit>> = throw NotImplementedError()

    override suspend fun getVisitedCountries(userId: String?): Response<ApiEnvelope<List<VisitedCountryResponse>>> =
        throw NotImplementedError()
}
