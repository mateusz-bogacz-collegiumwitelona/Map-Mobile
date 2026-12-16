package com.example.map.data.repository

import com.example.map.data.remote.dto.common.ApiEnvelope
import com.example.map.data.remote.dto.request.ban.ReportUserRequest
import com.example.map.data.remote.service.BanApiService
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.model.user.ReportUserResult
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

class UserReportRepositoryImplTest {
    private val json = Json { ignoreUnknownKeys = true }
    private val service = FakeBanApiService()
    private val repository = UserReportRepositoryImpl(service, json)

    @Test
    fun mapsSuccessfulReportAndTrimsReason() =
        runTest {
            service.response =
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
            assertEquals("user-123", service.lastRequest?.userId)
            assertEquals("Spam i obraźliwe treści", service.lastRequest?.reason)
        }

    @Test
    fun mapsValidationAndBusinessRuleErrors() =
        runTest {
            service.response =
                errorResponse(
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
    fun mapsNotFoundError() =
        runTest {
            service.response =
                errorResponse(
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
    fun mapsUnauthorizedStatuses() =
        runTest {
            service.response = errorResponse(status = 401)
            assertEquals(
                ReportUserResult.Failure(ReportUserError.UNAUTHORIZED),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )

            service.response = errorResponse(status = 403)
            assertEquals(
                ReportUserResult.Failure(ReportUserError.UNAUTHORIZED),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsRateLimitedStatusAndErrorCode() =
        runTest {
            service.response =
                errorResponse(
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
    fun mapsNetworkException() =
        runTest {
            service.exception = IOException("No connection")

            assertEquals(
                ReportUserResult.Failure(ReportUserError.NETWORK),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun mapsUnknownServerError() =
        runTest {
            service.response =
                errorResponse(
                    status = 500,
                    message = "Unexpected error",
                )

            assertEquals(
                ReportUserResult.Failure(ReportUserError.UNKNOWN, "Unexpected error"),
                repository.reportUser("user-123", "Powód zgłoszenia"),
            )
        }

    @Test
    fun rethrowsCancellationException() =
        runTest {
            service.exception = CancellationException("cancelled")

            try {
                repository.reportUser("user-123", "Powód zgłoszenia")
                fail("Expected CancellationException to be rethrown")
            } catch (_: CancellationException) {
            }
        }

    private fun errorResponse(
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
