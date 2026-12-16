package com.example.map.data.remote.service

import com.example.map.data.remote.dto.request.trip.ResolvePlaceRequestDto
import com.example.map.di.NetworkModule
import kotlinx.coroutines.test.runTest
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class PlaceApiTest {
    private lateinit var mockWebServer: MockWebServer

    @Before
    fun setUp() {
        mockWebServer = MockWebServer()
        mockWebServer.start()
    }

    @After
    fun tearDown() {
        mockWebServer.shutdown()
    }

    @Test
    fun sendsResolveRequestToBackendEndpoint() =
        runTest {
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody(
                        """
                        {
                          "isSuccess": true,
                          "data": {
                            "id": "6c1c6a9e-1b4a-4f4e-9a43-1f6f2b0e5a11",
                            "name": "Wrocław",
                            "countryName": "Poland",
                            "countryCode": "PL",
                            "latitude": 51.1079,
                            "longitude": 17.0385
                          }
                        }
                        """.trimIndent(),
                    ),
            )

            val response =
                placeApi().resolvePlace(
                    ResolvePlaceRequestDto(
                        osmId = "N:123",
                        name = "Wrocław",
                        latitude = 51.1079,
                        longitude = 17.0385,
                        countryCode = "PL",
                    ),
                )

            val request = mockWebServer.takeRequest()
            assertEquals("POST", request.method)
            assertEquals("/api/place/resolve", request.path)

            val body = request.body.readUtf8()
            assertTrue(body.contains("\"osmId\":\"N:123\""))
            assertTrue(body.contains("\"name\":\"Wrocław\""))
            assertTrue(body.contains("\"latitude\":51.1079"))
            assertTrue(body.contains("\"longitude\":17.0385"))
            assertTrue(body.contains("\"countryCode\":\"PL\""))

            val data = response.body()?.data
            assertEquals("6c1c6a9e-1b4a-4f4e-9a43-1f6f2b0e5a11", data?.id)
            assertEquals("Wrocław", data?.name)
            assertEquals("Poland", data?.countryName)
            assertEquals("PL", data?.countryCode)
            assertEquals(51.1079, data?.latitude ?: Double.NaN, 0.000001)
            assertEquals(17.0385, data?.longitude ?: Double.NaN, 0.000001)
        }

    private fun placeApi(): PlaceApi {
        val retrofit: Retrofit =
            Retrofit
                .Builder()
                .baseUrl(mockWebServer.url("/"))
                .addConverterFactory(
                    NetworkModule
                        .provideJson()
                        .asConverterFactory("application/json".toMediaType()),
                ).build()

        return NetworkModule.providePlaceApi(retrofit)
    }
}
