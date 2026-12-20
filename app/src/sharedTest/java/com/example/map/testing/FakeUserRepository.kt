package com.example.map.testing

import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.ProfileUpdateResult
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.model.user.UserProfile
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import com.example.map.domain.repository.ProfileRepository
import com.example.map.domain.repository.UserRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

data class RecordedUserSearchCall(
    val searchTerm: String,
    val pageNumber: Int?,
    val pageSize: Int?,
)

data class RecordedUserReportCall(
    val userId: String,
    val reason: String,
)

class FakeUserRepository :
    UserRepository,
    ProfileRepository {
    val calls = mutableListOf<RecordedUserSearchCall>()
    var cancelledCallsCount = 0

    var gateProvider: (searchTerm: String, pageNumber: Int?) -> CompletableDeferred<Unit>? =
        { _, _ -> null }
    var ignoreCancellation = false

    var resultProvider: (searchTerm: String, pageNumber: Int) -> UserSearchResult =
        { _, page -> UserSearchResult.Success(emptyPage(page)) }

    val reportCalls = mutableListOf<RecordedUserReportCall>()
    var reportResult: ReportUserResult = ReportUserResult.Success
    var reportGate: CompletableDeferred<Unit>? = null

    var remoteProfile: UserProfile? = null
    var updateNamesResult: ProfileUpdateResult = ProfileUpdateResult.Success
    var setVisibilityResult: ProfileUpdateResult = ProfileUpdateResult.Success
    var lastNames: Pair<String, String>? = null
    var lastVisibility: Boolean? = null
    var getProfileCalls = 0
    var getProfileGate: CompletableDeferred<Unit>? = null
    var updateNamesGate: CompletableDeferred<Unit>? = null

    override suspend fun searchUsers(
        searchTerm: String,
        pageNumber: Int?,
        pageSize: Int?,
        ): UserSearchResult {
        calls +=
            RecordedUserSearchCall(
                searchTerm = searchTerm,
                pageNumber = pageNumber,
                pageSize = pageSize,
            )

        val gate = gateProvider(searchTerm, pageNumber)
        if (gate != null) {
            if (ignoreCancellation) {
                withContext(NonCancellable) { gate.await() }
            } else {
                try {
                    gate.await()
                } catch (exception: CancellationException) {
                    cancelledCallsCount++
                    throw exception
                }
            }
        }

        return resultProvider(searchTerm, pageNumber ?: 1)
    }

    override suspend fun reportUser(
        userId: String,
        reason: String,
    ): ReportUserResult {
        reportCalls += RecordedUserReportCall(userId = userId, reason = reason)
        reportGate?.await()
        return reportResult
    }

    override suspend fun getProfile(): UserProfile? {
        getProfileCalls++
        getProfileGate?.await()
        return remoteProfile
    }

    override suspend fun setVisibility(isPublic: Boolean): ProfileUpdateResult {
        lastVisibility = isPublic
        return setVisibilityResult
    }

    private fun emptyPage(page: Int): PagedData<UserSummary> =
        PagedData(
            items = emptyList(),
            pageNumber = page,
            pageSize = 20,
            totalCount = 0,
            totalPages = 0,
            hasPreviousPage = false,
            hasNextPage = false,
        )

    var updateNamesCalls = 0

    override suspend fun updateNames(
        firstName: String,
        lastName: String,
    ): ProfileUpdateResult {
        updateNamesCalls++
        lastNames = firstName to lastName
        updateNamesGate?.await()
        return updateNamesResult
    }
}
