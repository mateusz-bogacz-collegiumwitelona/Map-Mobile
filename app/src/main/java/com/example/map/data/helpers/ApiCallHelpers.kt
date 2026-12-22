package com.example.map.data.helpers

import com.example.map.data.remote.dto.common.ApiEnvelope
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import java.io.InterruptedIOException

fun Response<*>.parseErrorEnvelope(json: Json): ApiEnvelope<Unit>? {
    val rawBody = errorBody()?.string()
    if (rawBody.isNullOrBlank()) return null

    return runCatching {
        json.decodeFromString<ApiEnvelope<Unit>>(rawBody)
    }.getOrNull()
}

suspend fun <T, R> executeUnitApiCall(
    json: Json,
    request: suspend () -> Response<ApiEnvelope<T>>,
    onSuccess: () -> R,
    onApiError: (statusCode: Int, errorCode: String?, message: String?) -> R,
    onNetworkError: () -> R,
    onUnknownError: (message: String?) -> R,
    onTimeout: () -> R = onNetworkError,
): R =
    try {
        val response = request()
        val body = response.body()

        if (response.isSuccessful && body?.isSuccess == true) {
            onSuccess()
        } else {
            val errorBody = body ?: response.parseErrorEnvelope(json)
            onApiError(response.code(), errorBody?.errorCode, errorBody?.message)
        }
    } catch (exception: CancellationException) {
        throw exception
    } catch (_: InterruptedIOException) {
        onTimeout()
    } catch (_: IOException) {
        onNetworkError()
    } catch (exception: Exception) {
        onUnknownError(exception.message)
    }

suspend fun <T, R> executeDataApiCall(
    json: Json,
    request: suspend () -> Response<ApiEnvelope<T>>,
    onSuccess: (T) -> R,
    onApiError: (statusCode: Int, errorCode: String?, message: String?) -> R,
    onNetworkError: () -> R,
    onUnknownError: (message: String?) -> R,
): R =
    try {
        val response = request()
        val body = response.body()
        val data = body?.data

        if (response.isSuccessful && body?.isSuccess == true && data != null) {
            onSuccess(data)
        } else {
            val errorBody = body ?: response.parseErrorEnvelope(json)
            onApiError(response.code(), errorBody?.errorCode, errorBody?.message)
        }
    } catch (cex: CancellationException) {
        throw cex
    } catch (_: IOException) {
        onNetworkError()
    } catch (ex: Exception) {
        onUnknownError(ex.message)
    }
