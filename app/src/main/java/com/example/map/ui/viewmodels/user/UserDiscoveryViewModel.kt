package com.example.map.ui.viewmodels.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import com.example.map.domain.session.UserDiscoverySession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class UserDiscoveryUiState(
    val searchTerm: String = "",
    val users: List<UserSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasSearched: Boolean = false,
    val hasNextPage: Boolean = false,
    val currentPage: Int = 0,
    val error: UserSearchError? = null,
    val errorMessage: String? = null,
) {
    val isInitialState: Boolean
        get() = searchTerm.isBlank() && !isLoading && !hasSearched && error == null

    val isEmpty: Boolean
        get() = hasSearched && !isLoading && users.isEmpty() && error == null
}

@HiltViewModel
class UserDiscoveryViewModel
    @Inject
    constructor(
        private val userDiscoverySession: UserDiscoverySession,
    ) : ViewModel() {
        private enum class FailedLoadType {
            FIRST_PAGE,
            NEXT_PAGE,
        }

        private val _uiState = MutableStateFlow(UserDiscoveryUiState())
        val uiState: StateFlow<UserDiscoveryUiState> = _uiState.asStateFlow()

        private var fetchJob: Job? = null
        private var debounceJob: Job? = null
        private var lastAppliedQuery: String = ""
        private var requestGeneration: Int = 0
        private var lastFailedLoad: FailedLoadType? = null

        fun onSearchTermChange(value: String) {
            val limitedValue = value.take(MAX_SEARCH_LENGTH)
            _uiState.update { it.copy(searchTerm = limitedValue) }
            debounceJob?.cancel()

            val query = limitedValue.trim()
            if (query.isBlank()) {
                resetToInitialState()
                return
            }

            val current = _uiState.value
            if (
                query == lastAppliedQuery &&
                current.hasSearched &&
                !current.isLoading &&
                fetchJob?.isActive != true
            ) {
                return
            }

            fetchJob?.cancel()
            requestGeneration++
            lastFailedLoad = null
            _uiState.update {
                it.copy(
                    isLoading = true,
                    error = null,
                    errorMessage = null,
                )
            }

            debounceJob =
                viewModelScope.launch {
                    delay(DEBOUNCE_MILLIS)
                    loadFirstPage(query)
                }
        }

        fun clearSearch() {
            _uiState.update { it.copy(searchTerm = "") }
            resetToInitialState()
        }

        fun loadNextPage() {
            if (_uiState.value.error != null) return
            fetchNextPage()
        }

        fun retry() {
            when (lastFailedLoad) {
                FailedLoadType.NEXT_PAGE -> fetchNextPage()

                FailedLoadType.FIRST_PAGE, null -> {
                    val query =
                        lastAppliedQuery.ifBlank {
                            _uiState.value.searchTerm.trim()
                        }

                    if (query.isBlank()) {
                        resetToInitialState()
                    } else {
                        loadFirstPage(query)
                    }
                }
            }
        }

        private fun resetToInitialState() {
            debounceJob?.cancel()
            fetchJob?.cancel()
            requestGeneration++
            lastAppliedQuery = ""
            lastFailedLoad = null

            _uiState.update {
                it.copy(
                    users = emptyList(),
                    isLoading = false,
                    isLoadingMore = false,
                    hasSearched = false,
                    hasNextPage = false,
                    currentPage = 0,
                    error = null,
                    errorMessage = null,
                )
            }
        }

        private fun loadFirstPage(query: String) {
            fetchJob?.cancel()
            val generation = ++requestGeneration
            lastAppliedQuery = query

            _uiState.update {
                it.copy(
                    users = emptyList(),
                    isLoading = true,
                    isLoadingMore = false,
                    hasSearched = true,
                    hasNextPage = false,
                    currentPage = 0,
                    error = null,
                    errorMessage = null,
                )
            }

            fetchJob =
                viewModelScope.launch {
                    val result =
                        userDiscoverySession.searchUsers(
                            searchTerm = query,
                            pageNumber = 1,
                            pageSize = PAGE_SIZE,
                        )

                    if (generation != requestGeneration) return@launch

                    when (result) {
                        is UserSearchResult.Success -> {
                            lastFailedLoad = null
                            _uiState.update {
                                it.copy(
                                    users = result.data.items.distinctBy { user -> user.id },
                                    isLoading = false,
                                    currentPage = result.data.pageNumber,
                                    hasNextPage = result.data.hasNextPage,
                                    error = null,
                                    errorMessage = null,
                                )
                            }
                        }

                        is UserSearchResult.Failure -> {
                            lastFailedLoad = FailedLoadType.FIRST_PAGE
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    error = result.error,
                                    errorMessage = result.message,
                                )
                            }
                        }
                    }
                }
        }

        private fun fetchNextPage() {
            val state = _uiState.value
            if (
                state.isLoading ||
                state.isLoadingMore ||
                !state.hasNextPage ||
                lastAppliedQuery.isBlank() ||
                fetchJob?.isActive == true
            ) {
                return
            }

            val generation = requestGeneration
            val nextPage = state.currentPage + 1

            _uiState.update {
                it.copy(
                    isLoadingMore = true,
                    error = null,
                    errorMessage = null,
                )
            }

            fetchJob =
                viewModelScope.launch {
                    val result =
                        userDiscoverySession.searchUsers(
                            searchTerm = lastAppliedQuery,
                            pageNumber = nextPage,
                            pageSize = PAGE_SIZE,
                        )

                    if (generation != requestGeneration) return@launch

                    when (result) {
                        is UserSearchResult.Success -> {
                            lastFailedLoad = null
                            _uiState.update { current ->
                                val existingIds = current.users.mapTo(HashSet()) { it.id }
                                val newItems =
                                    result.data.items
                                        .distinctBy { it.id }
                                        .filterNot { it.id in existingIds }

                                current.copy(
                                    users = current.users + newItems,
                                    isLoadingMore = false,
                                    currentPage = result.data.pageNumber,
                                    hasNextPage = result.data.hasNextPage,
                                    error = null,
                                    errorMessage = null,
                                )
                            }
                        }

                        is UserSearchResult.Failure -> {
                            lastFailedLoad = FailedLoadType.NEXT_PAGE
                            _uiState.update {
                                it.copy(
                                    isLoadingMore = false,
                                    error = result.error,
                                    errorMessage = result.message,
                                )
                            }
                        }
                    }
                }
        }

        private companion object {
            const val PAGE_SIZE = 20
            const val DEBOUNCE_MILLIS = 350L
            const val MAX_SEARCH_LENGTH = 100
        }
    }
