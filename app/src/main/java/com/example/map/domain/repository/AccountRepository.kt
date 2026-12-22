package com.example.map.domain.repository

import com.example.map.domain.model.account.AccountDeletionResult
import com.example.map.domain.model.account.EmailChangeResult
import com.example.map.domain.model.user.UserProfile

interface AccountRepository {
    suspend fun requestEmailChange(newEmail: String): EmailChangeResult

    suspend fun confirmEmailChange(code: String): EmailChangeResult

    suspend fun deleteAccount(): AccountDeletionResult

    suspend fun getCurrentUserProfile(): UserProfile
}
