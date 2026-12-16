package com.example.map.testing

import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import com.example.map.domain.repository.UserDiscoveryRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

data class RecordedUserSearchCall(
    val searchTerm: String,
    val pageNumber: Int?,
    val pageSize: Int?,
)

class FakeUserDiscoveryRepository : UserDiscoveryRepository {
    val calls = mutableListOf<RecordedUserSearchCall>()
    var cancelledCallsCount = 0

    var gateProvider: (searchTerm: String, pageNumber: Int?) -> CompletableDeferred<Unit>? =
        { _, _ -> null }
    var ignoreCancellation = false

    var resultProvider: (searchTerm: String, pageNumber: Int) -> UserSearchResult =
        { _, page -> UserSearchResult.Success(emptyPage(page)) }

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
}
