package com.example.map.data.remote.dto.request.auth

import kotlinx.serialization.Serializable

@Serializable
data class ResendVerificationCodeRequest(
    val email: String,
)
