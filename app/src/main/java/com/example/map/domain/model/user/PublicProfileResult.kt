package com.example.map.domain.model.user

sealed interface PublicProfileResult {
    data class Success(
        val profile: PublicUserProfile,
    ) : PublicProfileResult

    data class Failure(
        val error: PublicProfileError,
        val message: String? = null,
    ) : PublicProfileResult
}
