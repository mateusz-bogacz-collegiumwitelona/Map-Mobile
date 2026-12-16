package com.example.map.domain.session

import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.repository.UserDiscoveryRepository

class UserDiscoverySession(
    private val repository: UserDiscoveryRepository,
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
}
