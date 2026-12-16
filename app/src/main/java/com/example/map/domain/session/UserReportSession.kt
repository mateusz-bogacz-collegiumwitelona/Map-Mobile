package com.example.map.domain.session

import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.repository.UserReportRepository

class UserReportSession(
    private val repository: UserReportRepository,
) {
    suspend fun reportUser(
        userId: String,
        reason: String,
    ): ReportUserResult =
        repository.reportUser(
            userId = userId,
            reason = reason,
        )
}
