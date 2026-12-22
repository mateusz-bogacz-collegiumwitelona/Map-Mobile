package com.example.map.data.remote.dto.response.user

import kotlinx.serialization.Serializable

@Serializable
data class UserSummaryResponse(
    val userId: String = "",
    val firstName: String = "",
    val lastName: String = "",
)
