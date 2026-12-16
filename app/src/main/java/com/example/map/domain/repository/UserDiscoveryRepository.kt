package com.example.map.domain.repository

import com.example.map.domain.model.user.UserSearchResult

interface UserDiscoveryRepository {
    suspend fun searchUsers(
        searchTerm: String,
        pageNumber: Int? = null,
        pageSize: Int? = null,
    ): UserSearchResult
}
