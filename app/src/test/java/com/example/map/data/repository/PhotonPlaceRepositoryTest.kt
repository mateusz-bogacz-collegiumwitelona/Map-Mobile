package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.trip.ResolvePlaceRequestDto
import com.example.map.data.remote.dto.response.trip.PhotonFeatureDto
import com.example.map.data.remote.dto.response.trip.PhotonGeometryDto
import com.example.map.data.remote.dto.response.trip.PhotonPropertiesDto
import com.example.map.data.remote.dto.response.trip.PhotonSearchResponseDto
import com.example.map.data.remote.dto.response.trip.PlaceSearchResponse
import com.example.map.data.remote.service.PhotonApi
import com.example.map.data.remote.service.PlaceApi
import com.example.map.domain.model.geo.GeoPoint
import com.example.map.domain.model.trip.PlaceOption
import com.example.map.domain.model.trip.PlaceResolutionResult
import com.example.map.domain.model.trip.PlaceSearchError
import com.example.map.domain.model.trip.PlaceSearchResult
import com.example.map.domain.model.trip.TownNameResult
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

class PhotonPlaceRepositoryTest {
    private val warsaw =
        PlaceOption(
            id = "N:123",
            name = "Warszawa",
            countryName = "Polska",
            countryCode = "PL",
            latitude = 52.2297,
            longitude = 21.0122,
        )

    @Test
    fun searchReturnsMappedPlaces() =
        runTest {
            val repository =
                repository(
                    photonResponse = { Response.success(photonResponse(warsaw)) },
                )

            val result = repository.search("War")

            assertTrue(result is PlaceSearchResult.Success)
            assertEquals(
                listOf(warsaw),
                (result as PlaceSearchResult.Success).places,
            )
        }

    @Test
    fun searchReturnsEmptyWhenProviderHasNoFeatures() =
        runTest {
            val repository =
                repository(
                    photonResponse = { Response.success(PhotonSearchResponseDto()) },
                )

            assertEquals(PlaceSearchResult.Empty, repository.search("Xyz"))
        }

    @Test
    fun searchMapsTooManyRequestsToRateLimitError() =
        runTest {
            val repository =
                repository(
                    photonResponse = { errorResponse(429) },
                )

            assertEquals(
                PlaceSearchResult.Failure(PlaceSearchError.RATE_LIMITED),
                repository.search("War"),
            )
        }

    @Test
    fun searchMapsServerErrorToUnknownError() =
        runTest {
            val repository =
                repository(
                    photonResponse = { errorResponse(500) },
                )

            assertEquals(
                PlaceSearchResult.Failure(PlaceSearchError.UNKNOWN),
                repository.search("War"),
            )
        }

    @Test
    fun searchMapsTimeoutToTimeoutError() =
        runTest {
            val repository =
                repository(
                    photonResponse = { throw SocketTimeoutException("timeout") },
                )

            assertEquals(
                PlaceSearchResult.Failure(PlaceSearchError.TIMEOUT),
                repository.search("War"),
            )
        }

    @Test
    fun searchMapsIoFailureToNetworkError() =
        runTest {
            val repository =
                repository(
                    photonResponse = { throw IOException("offline") },
                )

            assertEquals(
                PlaceSearchResult.Failure(PlaceSearchError.NETWORK),
                repository.search("War"),
            )
        }

    @Test
    fun searchRethrowsCancellation() {
        val repository =
            repository(
                photonResponse = { throw CancellationException("cancelled") },
            )

        assertThrows(CancellationException::class.java) {
            runBlocking { repository.search("War") }
        }
    }

    @Test
    fun resolveReturnsPlaceWithBackendIdentifier() =
        runTest {
            val resolvedId = "6c1c6a9e-1b4a-4f4e-9a43-1f6f2b0e5a11"
            var capturedRequest: ResolvePlaceRequestDto? = null

            val repository =
                repository(
                    placeResponse = { request ->
                        capturedRequest = request
                        Response.success(
                            ApiEnvelope(
                                isSuccess = true,
                                data =
                                    PlaceSearchResponse(
                                        id = resolvedId,
                                        name = request.name,
                                        countryName = "Polska",
                                        countryCode = request.countryCode,
                                        latitude = request.latitude,
                                        longitude = request.longitude,
                                    ),
                            ),
                        )
                    },
                )

            val result = repository.resolve(warsaw)

            assertTrue(result is PlaceResolutionResult.Success)
            assertEquals(
                resolvedId,
                (result as PlaceResolutionResult.Success).place.id,
            )
            assertEquals("N:123", capturedRequest?.osmId)
            assertEquals("Warszawa", capturedRequest?.name)
            assertEquals(52.2297, capturedRequest?.latitude ?: Double.NaN, 0.000001)
            assertEquals(21.0122, capturedRequest?.longitude ?: Double.NaN, 0.000001)
            assertEquals("PL", capturedRequest?.countryCode)
        }

    @Test
    fun resolveMapsTooManyRequestsToRateLimitError() =
        runTest {
            val repository =
                repository(
                    placeResponse = { errorResponse(429) },
                )

            assertEquals(
                PlaceResolutionResult.Failure(PlaceSearchError.RATE_LIMITED),
                repository.resolve(warsaw),
            )
        }

    @Test
    fun resolveMapsUnsuccessfulEnvelopeToUnknownError() =
        runTest {
            val repository =
                repository(
                    placeResponse = {
                        Response.success(ApiEnvelope(isSuccess = false, message = "error"))
                    },
                )

            assertEquals(
                PlaceResolutionResult.Failure(PlaceSearchError.UNKNOWN),
                repository.resolve(warsaw),
            )
        }

    @Test
    fun resolveMapsServerErrorToUnknownError() =
        runTest {
            val repository =
                repository(
                    placeResponse = { errorResponse(500) },
                )

            assertEquals(
                PlaceResolutionResult.Failure(PlaceSearchError.UNKNOWN),
                repository.resolve(warsaw),
            )
        }

    @Test
    fun resolveMapsTimeoutToTimeoutError() =
        runTest {
            val repository =
                repository(
                    placeResponse = { throw SocketTimeoutException("timeout") },
                )

            assertEquals(
                PlaceResolutionResult.Failure(PlaceSearchError.TIMEOUT),
                repository.resolve(warsaw),
            )
        }

    @Test
    fun resolveMapsIoFailureToNetworkError() =
        runTest {
            val repository =
                repository(
                    placeResponse = { throw IOException("offline") },
                )

            assertEquals(
                PlaceResolutionResult.Failure(PlaceSearchError.NETWORK),
                repository.resolve(warsaw),
            )
        }

    @Test
    fun resolveRethrowsCancellation() {
        val repository =
            repository(
                placeResponse = { throw CancellationException("cancelled") },
            )

        assertThrows(CancellationException::class.java) {
            runBlocking { repository.resolve(warsaw) }
        }
    }

    @Test
    fun resolveRejectsInvalidBackendCoordinates() =
        runTest {
            val repository =
                repository(
                    placeResponse = {
                        Response.success(
                            ApiEnvelope(
                                isSuccess = true,
                                data =
                                    PlaceSearchResponse(
                                        id = "id",
                                        name = "Warszawa",
                                        countryName = "Polska",
                                        countryCode = "PL",
                                        latitude = 200.0,
                                        longitude = 21.0122,
                                    ),
                            ),
                        )
                    },
                )

            assertEquals(
                PlaceResolutionResult.Failure(PlaceSearchError.UNKNOWN),
                repository.resolve(warsaw),
            )
        }

    @Test
    fun findTownNameReturnsTheCity() =
        runTest {
            val repository =
                repository(
                    photonResponse = {
                        Response.success(
                            addressResponse(PhotonPropertiesDto(name = "Zamek Wawel", city = " Kraków ")),
                        )
                    },
                )

            assertEquals(
                TownNameResult.Success("Kraków"),
                repository.findTownName(GeoPoint(50.0544, 19.9354)),
            )
        }

    @Test
    fun findTownNameHandlesThePointOfTheTownItself() =
        runTest {
            val boundary = PhotonPropertiesDto(name = "powiat", type = "other")
            val town = PhotonPropertiesDto(name = "Nowy Targ", type = "city")
            val address = PhotonPropertiesDto(name = "Hotel", type = "house", city = "Kielce")

            listOf(
                listOf(town, address) to TownNameResult.Success("Nowy Targ"),
                listOf(boundary, address) to TownNameResult.Success("Kielce"),
                listOf(boundary) to TownNameResult.Empty,
            ).forEach { (properties, expected) ->
                val repository =
                    repository(
                        photonResponse = {
                            Response.success(addressResponse(*properties.toTypedArray()))
                        },
                    )

                assertEquals(expected, repository.findTownName(GeoPoint(49.4818, 20.0305)))
            }
        }

    @Test
    fun findTownNameTellsAnUnknownTownFromAFailedRequest() =
        runTest {
            val unknownTown =
                listOf<suspend (String) -> Response<PhotonSearchResponseDto>>(
                    { Response.success(PhotonSearchResponseDto()) },
                    { Response.success(addressResponse(PhotonPropertiesDto(name = "Las"))) },
                )
            val failedRequest =
                listOf<suspend (String) -> Response<PhotonSearchResponseDto>>(
                    { errorResponse(429) },
                    { errorResponse(503) },
                    { throw IOException("offline") },
                )

            unknownTown.forEach { response ->
                assertEquals(
                    TownNameResult.Empty,
                    repository(photonResponse = response).findTownName(GeoPoint(0.0, 0.0)),
                )
            }
            failedRequest.forEach { response ->
                assertEquals(
                    TownNameResult.Failure,
                    repository(photonResponse = response).findTownName(GeoPoint(0.0, 0.0)),
                )
            }
        }

    @Test
    fun findTownNameRethrowsCancellation() {
        val repository = repository(photonResponse = { throw CancellationException("cancelled") })

        assertThrows(CancellationException::class.java) {
            runBlocking { repository.findTownName(GeoPoint(0.0, 0.0)) }
        }
    }

    private fun addressResponse(vararg properties: PhotonPropertiesDto) =
        PhotonSearchResponseDto(
            features = properties.map { PhotonFeatureDto(properties = it) },
        )

    private fun repository(
        photonResponse: (suspend (String) -> Response<PhotonSearchResponseDto>)? = null,
        placeResponse: (suspend (ResolvePlaceRequestDto) -> Response<ApiEnvelope<PlaceSearchResponse>>)? = null,
    ) = PhotonPlaceRepository(
        photonApi = StubPhotonApi(photonResponse ?: { errorResponse(500) }),
        placeApi = StubPlaceApi(placeResponse ?: { errorResponse(500) }),
    )

    private fun photonResponse(place: PlaceOption) =
        PhotonSearchResponseDto(
            features =
                listOf(
                    PhotonFeatureDto(
                        properties =
                            PhotonPropertiesDto(
                                name = place.name,
                                country = place.countryName,
                                countryCode = place.countryCode,
                                osmId = 123L,
                                osmType = "N",
                            ),
                        geometry =
                            PhotonGeometryDto(
                                coordinates = listOf(place.longitude, place.latitude),
                            ),
                    ),
                ),
        )

    private fun <T> errorResponse(code: Int): Response<T> =
        Response.error(
            code,
            "".toResponseBody("application/json".toMediaType()),
        )

    private class StubPhotonApi(
        private val handler: suspend (String) -> Response<PhotonSearchResponseDto>,
    ) : PhotonApi {
        override suspend fun search(
            query: String,
            limit: Int,
            language: String,
        ): Response<PhotonSearchResponseDto> = handler(query)

        override suspend fun reverse(
            latitude: Double,
            longitude: Double,
            limit: Int,
            language: String,
        ): Response<PhotonSearchResponseDto> = handler("")
    }

    private class StubPlaceApi(
        private val handler: suspend (ResolvePlaceRequestDto) -> Response<ApiEnvelope<PlaceSearchResponse>>,
    ) : PlaceApi {
        override suspend fun resolvePlace(request: ResolvePlaceRequestDto): Response<ApiEnvelope<PlaceSearchResponse>> = handler(request)
    }
}
