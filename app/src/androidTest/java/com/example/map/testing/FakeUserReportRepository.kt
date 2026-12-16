package com.example.map.testing

import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.repository.UserReportRepository
import kotlinx.coroutines.CompletableDeferred

class FakeUserReportRepository : UserReportRepository {
    data class Call(
        val userId: String,
        val reason: String,
    )

    val calls = mutableListOf<Call>()
    var result: ReportUserResult = ReportUserResult.Success
    var gate: CompletableDeferred<Unit>? = null

    override suspend fun reportUser(
        userId: String,
        reason: String,
    ): ReportUserResult {
        calls += Call(userId = userId, reason = reason)
        gate?.await()
        return result
    }
}
