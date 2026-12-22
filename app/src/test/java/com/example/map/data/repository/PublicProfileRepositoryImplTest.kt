package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.auth.ConfirmEmailChangeRequest
import com.example.map.data.remote.dto.request.profile.ChangeEmailRequest
import com.example.map.data.remote.dto.request.profile.EditUserNamesRequest
import com.example.map.data.remote.dto.request.trip.UpsertTripRequest
import com.example.map.data.remote.dto.response.profile.UserProfileDataResponse
import com.example.map.data.remote.dto.response.trip.TripDetailsResponse
import com.example.map.data.remote.dto.response.trip.TripDetailsSegmentResponse
import com.example.map.data.remote.dto.response.trip.TripPageResponse
import com.example.map.data.remote.dto.response.trip.TripPointResponse
import com.example.map.data.remote.dto.response.trip.TripRouteCoordinateResponse
import com.example.map.data.remote.dto.response.trip.TripRouteResponse
import com.example.map.data.remote.dto.response.trip.TripRouteSegmentResponse
import com.example.map.data.remote.dto.response.trip.TripSummaryResponse
import com.example.map.data.remote.dto.response.trip.VisitedCountryResponse
import com.example.map.data.remote.service.TripApiService
import com.example.map.data.remote.service.UserApiService
import com.example.map.domain.model.TripTransportType
import com.example.map.domain.model.trip.TransportType
import com.example.map.domain.model.trip.VisitedCountrySummary
import com.example.map.domain.model.user.PublicProfileError
import com.example.map.domain.model.user.PublicProfileResult
import com.example.map.domain.model.user.PublicTripDetailsResult
import com.example.map.domain.model.user.PublicTripsResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class PublicProfileRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val userService = FakePublicUserApiService()
    private val tripService = FakePublicTripApiService()
    private val repository =
        PublicProfileRepositoryImpl(
            userApiService = userService,
            tripApiService = tripService,
            json = json,
        )

    @Test
    fun mapsPublicProfileAndPassesUserId() =
        runTest {
            userService.profileResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            UserProfileDataResponse(
                                userId = "user-42",
                                firstName = "Jan",
                                lastName = "Kowalski",
                                bio = "Podróżnik",
                                isPublic = true,
                            ),
                    ),
                )

            val result = repository.getProfile("user-42")

            assertEquals(
                PublicProfileResult.Success(
                    com.example.map.domain.model.user.PublicUserProfile(
                        id = "user-42",
                        firstName = "Jan",
                        lastName = "Kowalski",
                        bio = "Podróżnik",
                        isPublic = true,
                    ),
                ),
                result,
            )
            assertEquals("user-42", userService.lastUserId)
        }

    @Test
    fun mapsPrivateOrMissingProfileToUnavailable() =
        runTest {
            userService.profileResponse =
                errorResponse(
                    status = 404,
                    errorCode = "COMMON_002",
                    message = "User was not found.",
                )

            assertEquals(
                PublicProfileResult.Failure(
                    PublicProfileError.UNAVAILABLE,
                    "User was not found.",
                ),
                repository.getProfile("user-42"),
            )
        }

    @Test
    fun mapsUnauthorizedStatuses() =
        runTest {
            userService.profileResponse = errorResponse(status = 401)
            assertEquals(
                PublicProfileResult.Failure(PublicProfileError.UNAUTHORIZED),
                repository.getProfile("user-42"),
            )

            userService.profileResponse = errorResponse(status = 403)
            assertEquals(
                PublicProfileResult.Failure(PublicProfileError.UNAUTHORIZED),
                repository.getProfile("user-42"),
            )
        }

    @Test
    fun mapsRateLimitedStatusAndErrorCode() =
        runTest {
            userService.profileResponse = errorResponse(status = 429)
            assertEquals(
                PublicProfileResult.Failure(PublicProfileError.RATE_LIMITED),
                repository.getProfile("user-42"),
            )

            userService.profileResponse =
                errorResponse(
                    status = 400,
                    errorCode = "COMMON_005",
                    message = "Too many requests",
                )
            assertEquals(
                PublicProfileResult.Failure(
                    PublicProfileError.RATE_LIMITED,
                    "Too many requests",
                ),
                repository.getProfile("user-42"),
            )
        }

    @Test
    fun mapsNetworkFailure() =
        runTest {
            userService.exception = IOException("offline")

            assertEquals(
                PublicProfileResult.Failure(PublicProfileError.NETWORK),
                repository.getProfile("user-42"),
            )
        }

    @Test
    fun mapsTripsWithDistanceTransportTypesAndOrder() =
        runTest {
            tripService.routesResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            listOf(
                                TripRouteResponse(
                                    tripId = "trip-1",
                                    title = "Wakacje",
                                    startDate = "2026-01-01T00:00:00Z",
                                    endDate = "2026-01-05T00:00:00Z",
                                    segments =
                                        listOf(
                                            TripRouteSegmentResponse(
                                                segmentId = "segment-1",
                                                orderIndex = 1,
                                                transportType = "Train",
                                                distanceKm = 200.0,
                                                isFallbackRoute = false,
                                                originName = "Warszawa",
                                                destinationName = "Kraków",
                                                coordinates =
                                                    listOf(
                                                        TripRouteCoordinateResponse(52.2297, 21.0122),
                                                        TripRouteCoordinateResponse(50.0647, 19.9450),
                                                    ),
                                            ),
                                            TripRouteSegmentResponse(
                                                segmentId = "segment-2",
                                                orderIndex = 0,
                                                transportType = "Car",
                                                distanceKm = 100.5,
                                                isFallbackRoute = true,
                                                originName = "Wrocław",
                                                destinationName = "Warszawa",
                                            ),
                                        ),
                                ),
                            ),
                    ),
                )

            val result = repository.getTrips("user-42")

            assertEquals("user-42", tripService.lastUserId)
            val trips = (result as PublicTripsResult.Success).trips
            assertEquals(1, trips.size)

            val trip = trips.single()
            assertEquals("trip-1", trip.id)
            assertEquals(300.5, trip.totalDistanceKm, 0.0)
            assertEquals(listOf(TransportType.CAR, TransportType.TRAIN), trip.transportTypes)
            assertEquals(
                listOf("Wrocław", "Warszawa"),
                trip.segments.map { it.originName },
            )
            assertEquals(TripTransportType.CAR, trip.segments.first().transportType)
            assertEquals(true, trip.segments.first().isFallbackRoute)
            assertEquals(
                listOf(
                    com.example.map.domain.model.geo
                        .GeoPoint(52.2297, 21.0122),
                    com.example.map.domain.model.geo
                        .GeoPoint(50.0647, 19.9450),
                ),
                trip.segments.last().coordinates,
            )
        }

    @Test
    fun mapsTripsUnavailableForPrivateProfile() =
        runTest {
            tripService.routesResponse = errorResponse(status = 404)

            assertEquals(
                PublicTripsResult.Failure(PublicProfileError.UNAVAILABLE),
                repository.getTrips("user-42"),
            )
        }

    @Test
    fun forwardsYearAndUserIdWhenFetchingPublicRoutes() =
        runTest {
            tripService.routesResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data = emptyList(),
                    ),
                )

            repository.getTrips("user-42", year = 2026)

            assertEquals("user-42", tripService.lastUserId)
            assertEquals(2026, tripService.lastRequestedYear)
        }

    @Test
    fun mapsTripDetailsAndForwardsTripId() =
        runTest {
            tripService.tripDetailsResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            TripDetailsResponse(
                                id = "trip-1",
                                title = "Wakacje",
                                description = "Opis wyjazdu",
                                startDate = "2026-01-01T00:00:00Z",
                                endDate = "2026-01-05T00:00:00Z",
                                segments =
                                    listOf(
                                        TripDetailsSegmentResponse(
                                            orderIndex = 0,
                                            segmentId = "segment-1",
                                            transportType = "Train",
                                            distanceKm = 12.5,
                                            isFallbackRoute = false,
                                            origin = TripPointResponse("place-1", "Warszawa", 52.2297, 21.0122),
                                            destination =
                                                TripPointResponse(
                                                    "place-2",
                                                    "Kraków",
                                                    50.0647,
                                                    19.9450,
                                                ),
                                        ),
                                    ),
                            ),
                    ),
                )

            val result = repository.getTripDetails("trip-1")

            assertEquals("trip-1", tripService.lastTripId)
            val trip = (result as PublicTripDetailsResult.Success).trip
            assertEquals("trip-1", trip.id)
            assertEquals("Wakacje", trip.draft.title)
            assertEquals("Opis wyjazdu", trip.draft.description)
            assertEquals(
                "segment-1",
                trip.draft.segments
                    .single()
                    .serverSegmentId,
            )
            assertEquals(12.5, trip.segmentDetails.single().distanceKm, 0.0)
            assertEquals("Warszawa", trip.segmentDetails.single().originName)
            assertEquals("Kraków", trip.segmentDetails.single().destinationName)
        }

    @Test
    fun mapsTripDetailsUnavailableForPrivateOrMissingTrip() =
        runTest {
            tripService.tripDetailsResponse = errorResponse(status = 404)

            assertEquals(
                PublicTripDetailsResult.Failure(PublicProfileError.UNAVAILABLE),
                repository.getTripDetails("missing"),
            )
        }

    @Test
    fun mapsVisitedCountries() =
        runTest {
            tripService.countriesResponse =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            listOf(
                                VisitedCountryResponse(
                                    countryCode = "PL",
                                    countryName = "Polska",
                                ),
                                VisitedCountryResponse(
                                    countryCode = "DE",
                                    countryName = "Niemcy",
                                ),
                            ),
                    ),
                )

            val result = repository.getVisitedCountries("user-42")

            assertEquals("user-42", tripService.lastUserId)
            assertEquals(
                listOf(
                    VisitedCountrySummary(code = "PL", name = "Polska"),
                    VisitedCountrySummary(code = "DE", name = "Niemcy"),
                ),
                (result as com.example.map.domain.model.user.PublicCountriesResult.Success)
                    .countries,
            )
        }

    @Test
    fun rethrowsCancellationException() =
        runTest {
            userService.exception = CancellationException("cancelled")

            try {
                repository.getProfile("user-42")
                fail("Expected CancellationException to be rethrown")
            } catch (_: CancellationException) {
                // Cancellation must reach Retrofit so the HTTP call is cancelled.
            }
        }

    private fun <T> errorResponse(
        status: Int,
        errorCode: String? = null,
        message: String? = null,
    ): Response<ApiEnvelope<T>> {
        val body =
            json.encodeToString(
                ApiEnvelope<Unit>(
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

private class FakePublicUserApiService : UserApiService {
    var profileResponse: Response<ApiEnvelope<UserProfileDataResponse>> =
        Response.success(ApiEnvelope(isSuccess = true, data = UserProfileDataResponse()))
    var exception: Exception? = null
    var lastUserId: String? = null

    override suspend fun getProfile(userId: String?): Response<ApiEnvelope<UserProfileDataResponse>> {
        lastUserId = userId
        exception?.let { throw it }
        return profileResponse
    }

    override suspend fun updateNames(request: EditUserNamesRequest): Response<ApiEnvelope<Unit>> =
        error("Nie używane w testach profilu publicznego.")

    override suspend fun setVisibility(isPublic: Boolean): Response<ApiEnvelope<Unit>> = error("Nie używane w testach profilu publicznego.")

    override suspend fun requestEmailChange(request: ChangeEmailRequest): Response<ApiEnvelope<Unit>> =
        error("Nie używane w testach profilu publicznego.")

    override suspend fun confirmEmailChange(request: ConfirmEmailChangeRequest): Response<ApiEnvelope<Unit>> =
        error("Nie używane w testach profilu publicznego.")

    override suspend fun deleteAccount(): Response<ApiEnvelope<Unit>> = error("Nie używane w testach profilu publicznego.")
}

private class FakePublicTripApiService : TripApiService {
    var routesResponse: Response<ApiEnvelope<List<TripRouteResponse>>> =
        Response.success(ApiEnvelope(isSuccess = true, data = emptyList()))
    var countriesResponse: Response<ApiEnvelope<List<VisitedCountryResponse>>> =
        Response.success(ApiEnvelope(isSuccess = true, data = emptyList()))
    var tripDetailsResponse: Response<ApiEnvelope<TripDetailsResponse>> =
        Response.success(
            ApiEnvelope(
                isSuccess = true,
                data =
                    TripDetailsResponse(
                        id = "trip-1",
                        title = "Trip",
                        startDate = "2026-01-01T00:00:00Z",
                    ),
            ),
        )
    var exception: Exception? = null
    var lastUserId: String? = null
    var lastRequestedYear: Int? = null
    var lastTripId: String? = null

    override suspend fun getTripRoutes(
        year: Int?,
        userId: String?,
    ): Response<ApiEnvelope<List<TripRouteResponse>>> {
        lastUserId = userId
        lastRequestedYear = year
        exception?.let { throw it }
        return routesResponse
    }

    override suspend fun getVisitedCountries(userId: String?): Response<ApiEnvelope<List<VisitedCountryResponse>>> {
        lastUserId = userId
        exception?.let { throw it }
        return countriesResponse
    }

    override suspend fun getTrips(
        pageNumber: Int,
        pageSize: Int,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?,
    ): Response<ApiEnvelope<TripPageResponse>> = error("Nie używane w testach profilu publicznego.")

    override suspend fun getUserTrips(
        pageNumber: Int?,
        pageSize: Int?,
        sortBy: String?,
        sortDescending: Boolean,
        searchTerm: String?,
        userId: String?,
    ): Response<ApiEnvelope<com.example.map.data.remote.dto.common.PagedResponse<TripSummaryResponse>>> =
        error("Nie używane w testach profilu publicznego.")

    override suspend fun getTripDetails(tripId: String): Response<ApiEnvelope<TripDetailsResponse>> {
        lastTripId = tripId
        exception?.let { throw it }
        return tripDetailsResponse
    }

    override suspend fun createTrip(request: UpsertTripRequest): Response<ApiEnvelope<kotlinx.serialization.json.JsonObject>> =
        error("Nie używane w testach profilu publicznego.")

    override suspend fun updateTrip(
        tripId: String,
        request: UpsertTripRequest,
    ): Response<ApiEnvelope<kotlinx.serialization.json.JsonObject>> = error("Nie używane w testach profilu publicznego.")

    override suspend fun deleteTrip(tripId: String): Response<ApiEnvelope<Unit>> = error("Nie używane w testach profilu publicznego.")
}
