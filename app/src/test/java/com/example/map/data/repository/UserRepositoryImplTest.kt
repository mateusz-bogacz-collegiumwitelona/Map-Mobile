package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.request.ban.ReportUserRequest
import com.example.map.data.remote.dto.response.user.UserSummaryResponse
import com.example.map.data.remote.service.BanApiService
import com.example.map.data.remote.service.UserDiscoveryApiService
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.model.user.ReportUserResult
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

class UserRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val discoveryService = FakeUserDiscoveryApiService()
    private val banService = FakeBanApiService()
    private val repository = UserRepositoryImpl(discoveryService, banService, json)

    @Test
    fun mapsSuccessfulPagedResponseAndTrimsSearchTerm() =
        runTest {
            discoveryService.response =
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
            assertEquals("Jan", discoveryService.lastSearchTerm)
            assertEquals(2, discoveryService.lastPageNumber)
            assertEquals(20, discoveryService.lastPageSize)
        }

    @Test
    fun normalizesBlankSearchTermToNull() =
        runTest {
            repository.searchUsers(searchTerm = "    ")

            assertNull(discoveryService.lastSearchTerm)
        }

    @Test
    fun mapsSearchRateLimitErrorCode() =
        runTest {
            discoveryService.response =
                searchErrorResponse(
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
    fun mapsSearchRateLimitStatusWithoutErrorCode() =
        runTest {
            discoveryService.response = searchErrorResponse(status = 429)

            assertEquals(
                UserSearchResult.Failure(UserSearchError.RATE_LIMITED),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun mapsSearchUnauthorizedStatuses() =
        runTest {
            discoveryService.response = searchErrorResponse(status = 401)
            assertEquals(
                UserSearchResult.Failure(UserSearchError.UNAUTHORIZED),
                repository.searchUsers("Jan"),
            )

            discoveryService.response = searchErrorResponse(status = 403)
            assertEquals(
                UserSearchResult.Failure(UserSearchError.UNAUTHORIZED),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun mapsSearchNetworkFailure() =
        runTest {
            discoveryService.exception = IOException("offline")

            assertEquals(
                UserSearchResult.Failure(UserSearchError.NETWORK),
                repository.searchUsers("Jan"),
            )
        }

    @Test
    fun mapsSearchUnknownErrorWithBackendMessage() =
        runTest {
            discoveryService.response =
                searchErrorResponse(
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
    fun rethrowsCancellationExceptionOnSearch() =
        runTest {
            discoveryService.exception = CancellationException("cancelled")

            try {
                repository.searchUsers("Jan")
                fail("Expected CancellationException to be rethrown")
            } catch (_: CancellationException) {
            }
        }

    @Test
    fun mapsSuccessfulReportAndTrimsReason() =
        runTest {
            banService.response =
                Response.success(
                    201,
                    ApiEnvelope(
                        isSuccess = true,
                        message = "User reported successfully.",
                        statusCode = 201,
                    ),
                )

            val result =
                repository.reportUser(
                    userId = "user-123",
                    reason = "   Spam i obraźliwe treści   ",
                )

            assertEquals(ReportUserResult.Success, result)
            assertEquals("user-123", banService.lastRequest?.userId)
            assertEquals("Spam i obraźliwe treści", banService.lastRequest?.reason)
        }

    @Test
    fun mapsReportValidationAndBusinessRuleErrors() =
        runTest {
            banService.response =
                reportErrorResponse(
                    status = 400,
                    errorCode = "INVALID_OPERATION",
                    message = "You cannot report yourself.",
                )

            assertEquals(
                ReportUserResult.Failure(
                    error = ReportUserError.VALIDATION,
                    message = "You cannot report yourself.",
                ),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsReportNotFoundError() =
        runTest {
            banService.response =
                reportErrorResponse(
                    status = 404,
                    errorCode = "NOT_FOUND",
                    message = "The user you are trying to report does not exist.",
                )

            assertEquals(
                ReportUserResult.Failure(
                    error = ReportUserError.NOT_FOUND,
                    message = "The user you are trying to report does not exist.",
                ),
                repository.reportUser("missing-user", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsReportUnauthorizedStatuses() =
        runTest {
            banService.response = reportErrorResponse(status = 401)
            assertEquals(
                ReportUserResult.Failure(ReportUserError.UNAUTHORIZED),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )

            banService.response = reportErrorResponse(status = 403)
            assertEquals(
                ReportUserResult.Failure(ReportUserError.UNAUTHORIZED),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsReportRateLimitedStatusAndErrorCode() =
        runTest {
            banService.response =
                reportErrorResponse(
                    status = 429,
                    errorCode = "COMMON_005",
                    message = "Too many requests",
                )

            assertEquals(
                ReportUserResult.Failure(ReportUserError.RATE_LIMITED, "Too many requests"),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsReportNetworkException() =
        runTest {
            banService.exception = IOException("No connection")

            assertEquals(
                ReportUserResult.Failure(ReportUserError.NETWORK),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsReportUnknownServerError() =
        runTest {
            banService.response =
                reportErrorResponse(
                    status = 500,
                    message = "Unexpected error",
                )

            assertEquals(
                ReportUserResult.Failure(ReportUserError.UNKNOWN, "Unexpected error"),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun rethrowsCancellationExceptionOnReport() =
        runTest {
            banService.exception = CancellationException("cancelled")

            try {
                repository.reportUser("user-123", "Powód zgłoszenia")
                fail("Expected CancellationException to be rethrown")
            } catch (_: CancellationException) {
            }
        }

    private fun searchErrorResponse(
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

    private fun reportErrorResponse(
        status: Int,
        errorCode: String? = null,
        message: String? = null,
    ): Response<ApiEnvelope<Unit>> {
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

private class FakeBanApiService : BanApiService {
    var response: Response<ApiEnvelope<Unit>> =
        Response.success(201, ApiEnvelope(isSuccess = true))
    var exception: Exception? = null
    var lastRequest: ReportUserRequest? = null

    override suspend fun reportUser(request: ReportUserRequest): Response<ApiEnvelope<Unit>> {
        lastRequest = request
        exception?.let { throw it }
        return response
    }
}
