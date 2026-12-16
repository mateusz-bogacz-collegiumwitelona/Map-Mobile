package com.example.map.domain.model.user

import com.example.map.domain.model.common.PagedData

enum class UserSearchError {
    UNAUTHORIZED,
    RATE_LIMITED,
    NETWORK,
    UNKNOWN,
}

sealed interface UserSearchResult {
    data class Success(
        val data: PagedData<UserSummary>,
    ) : UserSearchResult

    data class Failure(
        val error: UserSearchError,
        val message: String? = null,
    ) : UserSearchResult
}
