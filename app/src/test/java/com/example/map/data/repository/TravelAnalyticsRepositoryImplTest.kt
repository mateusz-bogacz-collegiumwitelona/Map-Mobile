package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.request.trip.UpsertTripRequest
import com.example.map.data.remote.dto.response.analytics.TransportDistanceResponse
import com.example.map.data.remote.dto.response.analytics.TravelAnalyticsResponse
import com.example.map.data.remote.dto.response.trip.TripDetailsResponse
import com.example.map.data.remote.dto.response.trip.TripPageResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripSummaryResponse
import com.example.map.data.remote.dto.response.trip.VisitedCountryResponse
import com.example.map.data.remote.service.AnalyticsApiService
import com.example.map.data.remote.service.TripApiService
import com.example.map.domain.model.analytics.AvailableYearsResult
import com.example.map.domain.model.analytics.TransportDistances
import com.example.map.domain.model.analytics.TravelAnalytics
import com.example.map.domain.model.analytics.TravelAnalyticsError
import com.example.map.domain.model.analytics.TravelAnalyticsResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response

class TravelAnalyticsRepositoryImplTest {

    private val json = Json { ignoreUnknownKeys = true }
    private val analyticsService = FakeAnalyticsApiService()
    private val tripService = FakeAnalyticsTripApiService()
    private val repository = TravelAnalyticsRepositoryImpl(
        analyticsApiService = analyticsService,
        tripApiService = tripService,
        json = json
    )

    @Test
    fun mapsSuccessfulAnalyticsResponseAndForwardsParameters() = runTest {
        analyticsService.response = Response.success(
            ApiEnvelope(
                isSuccess = true,
                data = TravelAnalyticsResponse(
                    completedTrips = 7,
                    totalDistanceKm = 1234.5,
                    distanceByTransport = TransportDistanceResponse(
                        carKm = 100.25,
                        planeKm = 900.5,
                        trainKm = 50.0,
                        otherKm = 183.75
                    ),
                    uniquePlacesCount = 12,
                    visitedCountriesCount = 4
                )
            )
        )

        val result = repository.getTravelAnalytics(
            userId = "  user-1  ",
            year = 2024
        )

        assertEquals(
            TravelAnalyticsResult.Success(
                TravelAnalytics(
                    totalTrips = 7,
                    totalDistanceKm = 1234.5,
                    transportDistances = TransportDistances(
                        carKm = 100.25,
                        planeKm = 900.5,
                        trainKm = 50.0,
                        otherKm = 183.75
                    ),
                    visitedCountriesCount = 4,
                    uniquePlacesCount = 12
                )
            ),
            result
        )
        assertEquals("user-1", analyticsService.lastUserId)
        assertEquals(2024, analyticsService.lastYear)
    }

    @Test
    fun sendsNullUserIdAndYearForAllTimeOwnerScope() = runTest {
        analyticsService.response = successResponse()

        repository.getTravelAnalytics(userId = "   ", year = null)

        assertEquals(null, analyticsService.lastUserId)
        assertEquals(null, analyticsService.lastYear)
    }

    @Test
    fun mapsAnalyticsApiErrors() = runTest {
        analyticsService.response = errorResponse(404, "COMMON_002", "Not found")
        assertEquals(
            TravelAnalyticsResult.Failure(TravelAnalyticsError.NOT_FOUND, "Not found"),
            repository.getTravelAnalytics()
        )

        analyticsService.response = errorResponse(429, "COMMON_005", "Too many")
        assertEquals(
            TravelAnalyticsResult.Failure(TravelAnalyticsError.RATE_LIMITED, "Too many"),
            repository.getTravelAnalytics()
        )

        analyticsService.response = errorResponse(401, null, null)
        assertEquals(
            TravelAnalyticsResult.Failure(TravelAnalyticsError.UNAUTHORIZED, null),
            repository.getTravelAnalytics()
        )

        analyticsService.response = errorResponse(403, null, null)
        assertEquals(
            TravelAnalyticsResult.Failure(TravelAnalyticsError.UNAUTHORIZED, null),
            repository.getTravelAnalytics()
        )

        analyticsService.response = errorResponse(500, "OTHER", "Server error")
        assertEquals(
            TravelAnalyticsResult.Failure(TravelAnalyticsError.UNKNOWN, "Server error"),
            repository.getTravelAnalytics()
        )
    }

    @Test
    fun mapsNetworkAndUnknownAnalyticsErrors() = runTest {
        analyticsService.exception = java.io.IOException("Offline")
        assertEquals(
            TravelAnalyticsResult.Failure(TravelAnalyticsError.NETWORK, null),
            repository.getTravelAnalytics()
        )

        analyticsService.exception = IllegalStateException("Unexpected")
        assertEquals(
            TravelAnalyticsResult.Failure(
                TravelAnalyticsError.UNKNOWN,
                "Unexpected"
            ),
            repository.getTravelAnalytics()
        )
    }

    @Test
    fun rethrowsCancellation() = runTest {
        analyticsService.exception = CancellationException("Cancelled")

        try {
            repository.getTravelAnalytics()
            fail("Expected CancellationException")
        } catch (_: CancellationException) {
            // expected
        }
    }

    @Test
    fun derivesDistinctSortedYearsAcrossAllPages() = runTest {
        val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
        tripService.pageProvider = { page, _, _, _, _, _ ->
            when (page) {
                1 -> Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data = PagedResponse(
                            items = listOf(
                                trip("2024-05-10T10:00:00Z"),
                                trip("2023-01-01T00:00:00Z")
                            ),
                            pageNumber = 1,
                            pageSize = 100,
                            totalCount = 5,
                            totalPages = 2,
                            hasNextPage = true
                        )
                    )
                )
                2 -> Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data = PagedResponse(
                            items = listOf(
                                trip("2024-11-20T10:00:00Z"),
                                trip("2022-12-31T23:59:59Z"),
                                trip("invalid-date"),
                                trip("1949-05-01T00:00:00Z"),
                                trip("${currentYear + 1}-02-01T00:00:00Z")
                            ),
                            pageNumber = 2,
                            pageSize = 100,
                            totalCount = 5,
                            totalPages = 2,
                            hasNextPage = false
                        )
                    )
                )
                else -> error("Unexpected page $page")
            }
        }

        val result = repository.getAvailableYears(" user-2 ")

        assertEquals(
            AvailableYearsResult.Success(
                listOf(currentYear + 1, 2024, 2023, 2022)
            ),
            result
        )
        assertEquals(2, tripService.calls.size)
        assertEquals(listOf(1, 2), tripService.calls.map { it.pageNumber })
        assertTrue(tripService.calls.all { it.pageSize == 100 })
        assertTrue(tripService.calls.all { it.sortBy == "startDate" })
        assertTrue(tripService.calls.all { it.sortDescending == true })
        assertTrue(tripService.calls.all { it.userId == "user-2" })
    }

    @Test
    fun collectsYearsFromEveryPageWithoutTruncation() = runTest {
        val totalPages = 105
        tripService.pageProvider = { page, _, _, _, _, _ ->
            val pageNumber = page ?: 1
            Response.success(
                ApiEnvelope(
                    isSuccess = true,
                    data = PagedResponse(
                        items = listOf(
                            trip(
                                if (pageNumber == totalPages) {
                                    "2020-01-01T00:00:00Z"
                                } else {
                                    "2024-01-01T00:00:00Z"
                                },
                            ),
                        ),
                        pageNumber = pageNumber,
                        pageSize = 1,
                        totalCount = totalPages,
                        totalPages = totalPages,
                        hasNextPage = pageNumber < totalPages,
                    ),
                ),
            )
        }

        val result = repository.getAvailableYears()

        assertEquals(AvailableYearsResult.Success(listOf(2024, 2020)), result)
        assertEquals(totalPages, tripService.calls.size)
        assertEquals((1..totalPages).toList(), tripService.calls.map { it.pageNumber })
    }

    @Test
    fun returnsEmptyYearsWhenUserHasNoTrips() = runTest {
        tripService.pageProvider = { _, _, _, _, _, _ ->
            Response.success(
                ApiEnvelope(
                    isSuccess = true,
                    data = PagedResponse(
                        items = emptyList(),
                        pageNumber = 1,
                        pageSize = 100,
                        totalCount = 0,
                        totalPages = 0,
                        hasNextPage = false
                    )
                )
            )
        }

        val result = repository.getAvailableYears()

        assertEquals(AvailableYearsResult.Success(emptyList()), result)
        assertEquals(1, tripService.calls.size)
        assertEquals(null, tripService.calls.single().userId)
    }

    @Test
    fun mapsTripsFailureWhileLoadingYears() = runTest {
        tripService.pageProvider = { page, _, _, _, _, _ ->
            if (page == 1) {
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data = PagedResponse(
                            items = listOf(trip("2024-05-10T10:00:00Z")),
                            pageNumber = 1,
                            pageSize = 100,
                            totalCount = 2,
                            totalPages = 2,
                            hasNextPage = true
                        )
                    )
                )
            } else {
                errorResponse(404, "COMMON_002", "Profile is private")
            }
        }

        val result = repository.getAvailableYears("user-2")

        assertEquals(
            AvailableYearsResult.Failure(
                TravelAnalyticsError.NOT_FOUND,
                "Profile is private"
            ),
            result
        )
    }

    @Test
    fun mapsNetworkFailureWhileLoadingYears() = runTest {
        tripService.exception = java.io.IOException("Offline")

        assertEquals(
            AvailableYearsResult.Failure(TravelAnalyticsError.NETWORK, null),
            repository.getAvailableYears()
        )
    }

    private fun successResponse(): Response<ApiEnvelope<TravelAnalyticsResponse>> =
        Response.success(
            ApiEnvelope(
                isSuccess = true,
                data = TravelAnalyticsResponse()
            )
        )

    private fun <T> errorResponse(
        status: Int,
        errorCode: String?,
        message: String?
    ): Response<ApiEnvelope<T>> {
        val codePart = errorCode?.let { ",\"errorCode\":\"$it\"" }.orEmpty()
        val messagePart = message?.let { ",\"message\":\"$it\"" }.orEmpty()
        val body = "{\"isSuccess\":false$codePart$messagePart}"
        return Response.error(
            status,
            body.toResponseBody("application/json".toMediaType())
        )
    }

    private fun trip(startDate: String) = TripSummaryResponse(
        id = "trip-$startDate",
        title = "Trip",
        startDate = startDate
    )
}

private data class RecordedTripTripsCall(
    val pageNumber: Int?,
    val pageSize: Int?,
    val sortBy: String?,
    val sortDescending: Boolean,
    val searchTerm: String?,
    val userId: String?
)

private class FakeAnalyticsApiService : AnalyticsApiService {
    var response: Response<ApiEnvelope<TravelAnalyticsResponse>> =
        Response.success(ApiEnvelope(isSuccess = true, data = TravelAnalyticsResponse()))
    var exception: Exception? = null
    var lastUserId: String? = null
    var lastYear: Int? = null

    override suspend fun getTravelAnalytics(
        userId: String?,
        year: Int?
    ): Response<ApiEnvelope<TravelAnalyticsResponse>> {
        lastUserId = userId
        lastYear = year
        exception?.let { throw it }
        return response
    }
}

private class FakeAnalyticsTripApiService : TripApiService {
    val calls = mutableListOf<RecordedTripTripsCall>()
    var pageProvider: (
        pageNumber: Int?,
        pageSize: Int?,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?,
        userId: String?
    ) -> Response<ApiEnvelope<PagedResponse<TripSummaryResponse>>> = { _, _, _, _, _, _ ->
        Response.success(
            ApiEnvelope(
                isSuccess = true,
                data = PagedResponse()
            )
        )
    }
    var exception: Exception? = null

    override suspend fun getUserTrips(
        pageNumber: Int?,
        pageSize: Int?,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?,
        userId: String?
    ): Response<ApiEnvelope<PagedResponse<TripSummaryResponse>>> {
        calls += RecordedTripTripsCall(
            pageNumber = pageNumber,
            pageSize = pageSize,
            sortBy = sortBy,
            sortDescending = sortDescending,
            searchTerm = searchTerm,
            userId = userId
        )
        exception?.let { throw it }
        return pageProvider(pageNumber, pageSize, sortBy, sortDescending, searchTerm, userId)
    }

    override suspend fun getTrips(
        pageNumber: Int,
        pageSize: Int,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?
    ): Response<ApiEnvelope<TripPageResponse>> = throw NotImplementedError()

    override suspend fun getTripDetails(tripId: String): Response<ApiEnvelope<TripDetailsResponse>> =
        throw NotImplementedError()

    override suspend fun getTripRoutes(
        year: Int?,
        userId: String?,
    ): Response<ApiEnvelope<List<TripRouteResponse>>> = throw NotImplementedError()

    override suspend fun getVisitedCountries(
        userId: String?,
    ): Response<ApiEnvelope<List<VisitedCountryResponse>>> = throw NotImplementedError()

    override suspend fun createTrip(request: UpsertTripRequest): Response<ApiEnvelope<JsonObject>> =
        throw NotImplementedError()

    override suspend fun updateTrip(
        tripId: String,
        request: UpsertTripRequest
    ): Response<ApiEnvelope<JsonObject>> = throw NotImplementedError()

    override suspend fun deleteTrip(tripId: String): Response<ApiEnvelope<Unit>> =
        throw NotImplementedError()
}
