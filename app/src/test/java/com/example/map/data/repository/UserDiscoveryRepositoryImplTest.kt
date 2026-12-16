package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.response.user.UserSummaryResponse
import com.example.map.data.remote.service.UserDiscoveryApiService
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import retrofit2.Response
import java.io.IOException

class UserDiscoveryRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val service = FakeUserDiscoveryApiService()
    private val repository = UserDiscoveryRepositoryImpl(service, json)

    @Test
    fun mapsSuccessfulPagedResponseAndTrimsSearchTerm() =
        runTest {
            service.response =
                Response.success(
                    ApiEnvelope(
                        isSuccess = true,
                        data =
                            PagedResponse(
                                items =
                                    listOf(
                                        UserSummaryResponse(
                                            userId = "user-1",
                                            firstName = "Jan",
                                            lastName = "Kowalski",
                                        ),
                                    ),
                                pageNumber = 2,
                                pageSize = 20,
                                totalCount = 45,
                                totalPages = 3,
                                hasPreviousPage = true,
                                hasNextPage = true,
                            ),
                    ),
                )

            val result =
                repository.searchUsers(
                    searchTerm = "  Jan  ",
                    pageNumber = 2,
                    pageSize = 20,
                )

            assertEquals(
                UserSearchResult.Success(
                    PagedData(
                        items =
                            listOf(
                                UserSummary(
                                    id = "user-1",
                                    firstName = "Jan",
                                    lastName = "Kowalski",
                                ),
                            ),
                        pageNumber = 2,
                        pageSize = 20,
                        totalCount = 45,
                        totalPages = 3,
                        hasPreviousPage = true,
                        hasNextPage = true,
                    ),
                ),
                result,
            )
            assertEquals("Jan", service.lastSearchTerm)
            assertEquals(2, service.lastPageNumber)
            assertEquals(20, service.lastPageSize)
        }

    @Test
    fun normalizesBlankSearchTermToNull() =
        runTest {
            repository.searchUsers(searchTerm = "    ")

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
                UserSearchResult.Failure(UserSearchError.RATE_LIMITED, "Too many requests"),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun mapsRateLimitStatusWithoutErrorCode() =
        runTest {
            service.response = errorResponse(status = 429)

            assertEquals(
                UserSearchResult.Failure(UserSearchError.RATE_LIMITED),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun mapsUnauthorizedStatuses() =
        runTest {
            service.response = errorResponse(status = 401)
            assertEquals(
                UserSearchResult.Failure(UserSearchError.UNAUTHORIZED),
                repository.searchUsers("Jan"),
            )

            service.response = errorResponse(status = 403)
            assertEquals(
                UserSearchResult.Failure(UserSearchError.UNAUTHORIZED),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun mapsNetworkFailure() =
        runTest {
            service.exception = IOException("offline")

            assertEquals(
                UserSearchResult.Failure(UserSearchError.NETWORK),
                repository.searchUsers("Jan"),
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
                UserSearchResult.Failure(UserSearchError.UNKNOWN, "Server error"),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun rethrowsCancellationException() =
        runTest {
            service.exception = CancellationException("cancelled")

            try {
                repository.searchUsers("Jan")
                fail("Expected CancellationException to be rethrown")
            } catch (_: CancellationException) {
            }
        }

    private fun errorResponse(
        status: Int,
        errorCode: String? = null,
        message: String? = null,
    ): Response<ApiEnvelope<PagedResponse<UserSummaryResponse>>> {
        val body =
            json.encodeToString(
                ApiEnvelope<PagedResponse<UserSummaryResponse>>(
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

private class FakeUserDiscoveryApiService : UserDiscoveryApiService {
    var response: Response<ApiEnvelope<PagedResponse<UserSummaryResponse>>> =
        Response.success(
            ApiEnvelope(
                isSuccess = true,
                data = PagedResponse(),
            ),
        )
    var exception: Exception? = null

    var lastSearchTerm: String? = null
    var lastPageNumber: Int? = null
    var lastPageSize: Int? = null

    override suspend fun searchUsers(
        searchTerm: String?,
        pageNumber: Int?,
        pageSize: Int?,
    ): Response<ApiEnvelope<PagedResponse<UserSummaryResponse>>> {
        lastSearchTerm = searchTerm
        lastPageNumber = pageNumber
        lastPageSize = pageSize
        exception?.let { throw it }
        return response
    }
}
