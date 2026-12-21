package com.example.map.data.remote.mapper

import com.example.map.domain.model.user.ReportUserError

fun mapReportUserError(
    statusCode: Int,
    errorCode: String?,
): ReportUserError =
    when (errorCode) {
        "COMMON_005" -> ReportUserError.RATE_LIMITED
        else ->
            when (statusCode) {
                400 -> ReportUserError.VALIDATION
                401, 403 -> ReportUserError.UNAUTHORIZED
                404 -> ReportUserError.NOT_FOUND
                429 -> ReportUserError.RATE_LIMITED
                else -> ReportUserError.UNKNOWN
            }
    }
