package com.example.map.data.remote.service

import com.example.map.di.NetworkModule
import kotlinx.coroutines.test.runTest
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit

class PhotonApiTest {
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
    fun encodesQueryParametersAndSendsProviderHeaders() =
        runTest {
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"features":[]}"""),
            )

            photonApi().search("Wrocław, Rynek")

            val request = mockWebServer.takeRequest()
            assertEquals(
                "Wrocław, Rynek",
                request.requestUrl?.queryParameter("q"),
            )
            assertEquals("8", request.requestUrl?.queryParameter("limit"))
            assertEquals("default", request.requestUrl?.queryParameter("lang"))
            assertEquals(
                "MapMobile/1.0 (Android)",
                request.getHeader("User-Agent"),
            )
            assertEquals("application/json", request.getHeader("Accept"))
            assertTrue(request.path.orEmpty().contains("Wroc%C5%82aw"))
        }

    @Test
    fun readsTheCityOfTheNearestAddress() =
        runTest {
            mockWebServer.enqueue(
                MockResponse()
                    .setResponseCode(200)
                    .setHeader("Content-Type", "application/json")
                    .setBody("""{"features":[{"properties":{"name":"Zamek Wawel","city":"Kraków"}}]}"""),
            )

            val response = photonApi().reverse(latitude = 50.0544, longitude = 19.9354)

            val url = mockWebServer.takeRequest().requestUrl
            assertEquals("/reverse", url?.encodedPath)
            assertEquals("50.0544", url?.queryParameter("lat"))
            assertEquals("19.9354", url?.queryParameter("lon"))
            assertEquals("5", url?.queryParameter("limit"))
            assertEquals(
                "Kraków",
                response
                    .body()
                    ?.features
                    ?.single()
                    ?.properties
                    ?.city,
            )
        }

    private fun photonApi(): PhotonApi {
        val retrofit: Retrofit =
            NetworkModule
                .providePhotonRetrofit(
                    NetworkModule.provideJson(),
                    NetworkModule.providePhotonOkHttpClient(),
                ).newBuilder()
                .baseUrl(mockWebServer.url("/"))
                .build()

        return retrofit.create(PhotonApi::class.java)
    }
}
