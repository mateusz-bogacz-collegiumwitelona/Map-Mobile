package com.example.map.domain.repository

import com.example.map.domain.model.user.ReportUserResult

interface UserReportRepository {
    suspend fun reportUser(
        userId: String,
        reason: String,
    ): ReportUserResult
}
