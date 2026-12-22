package com.example.map.domain.session

import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.repository.UserRepository

class UserSession(
    private val repository: UserRepository,
) {
    suspend fun searchUsers(
        searchTerm: String,
        pageNumber: Int? = null,
        pageSize: Int? = null,
    ): UserSearchResult =
        repository.searchUsers(
            searchTerm = searchTerm,
            pageNumber = pageNumber,
            pageSize = pageSize,
        )

    suspend fun reportUser(
        userId: String,
        reason: String,
    ): ReportUserResult =
        repository.reportUser(
            userId = userId,
            reason = reason,
        )
}
