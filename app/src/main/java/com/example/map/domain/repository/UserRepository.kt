package com.example.map.domain.repository

import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.model.user.UserSearchResult

interface UserRepository {
    suspend fun searchUsers(
        searchTerm: String,
        pageNumber: Int? = null,
        pageSize: Int? = null,
    ): UserSearchResult

    suspend fun reportUser(
        userId: String,
        reason: String,
    ): ReportUserResult
}
