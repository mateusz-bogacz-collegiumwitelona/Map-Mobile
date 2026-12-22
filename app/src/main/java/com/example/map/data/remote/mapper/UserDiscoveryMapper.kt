package com.example.map.data.remote.mapper

import com.example.map.data.remote.dto.common.PagedResponse
import com.example.map.data.remote.dto.response.user.UserSummaryResponse
import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSummary

fun PagedResponse<UserSummaryResponse>.toDomain(): PagedData<UserSummary> =
    PagedData(
        items = items.map { it.toDomain() },
        pageNumber = pageNumber,
        pageSize = pageSize,
        totalCount = totalCount,
        totalPages = totalPages,
        hasPreviousPage = hasPreviousPage,
        hasNextPage = hasNextPage,
    )

fun UserSummaryResponse.toDomain(): UserSummary =
    UserSummary(
        id = userId,
        firstName = firstName,
        lastName = lastName,
    )

fun mapUserSearchError(
    statusCode: Int,
    errorCode: String?,
): UserSearchError =
    when (errorCode) {
        "COMMON_005" -> UserSearchError.RATE_LIMITED
        else ->
            when (statusCode) {
                401, 403 -> UserSearchError.UNAUTHORIZED
                429 -> UserSearchError.RATE_LIMITED
                else -> UserSearchError.UNKNOWN
            }
    }
