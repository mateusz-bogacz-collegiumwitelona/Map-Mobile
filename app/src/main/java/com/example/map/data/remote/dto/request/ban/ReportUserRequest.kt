package com.example.map.data.remote.dto.request.ban

import kotlinx.serialization.Serializable

@Serializable
data class ReportUserRequest(
    val userId: String,
    val reason: String,
)
