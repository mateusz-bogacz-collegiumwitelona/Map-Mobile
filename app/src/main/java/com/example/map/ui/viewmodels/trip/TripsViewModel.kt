package com.example.map.ui.viewmodels.trip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.trip.TripSortBy
import com.example.map.domain.model.trip.TripSummary
import com.example.map.domain.model.trip.TripsError
import com.example.map.domain.model.trip.TripsResult
import com.example.map.domain.session.TripSession
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TripsUiState(
    val items: List<TripSummary> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val hasNextPage: Boolean = false,
    val currentPage: Int = 0,
    val error: TripsError? = null,
    val errorMessage: String? = null,
    val searchTerm: String = "",
    val sortBy: TripSortBy? = null,
    val sortDescending: Boolean = true,
) {
    val isEmpty: Boolean
        get() = !isLoading && !isRefreshing && items.isEmpty() && error == null
}

@HiltViewModel
class TripsViewModel
    @Inject
    constructor(
        private val tripSession: TripSession,
    ) : ViewModel() {
        private enum class FailedLoadType {
            FIRST_PAGE,
            REFRESH,
            NEXT_PAGE,
        }

        private val _uiState = MutableStateFlow(TripsUiState(isLoading = true))
        val uiState: StateFlow<TripsUiState> = _uiState.asStateFlow()
        private var fetchJob: Job? = null
        private var searchDebounceJob: Job? = null
        private var lastFetchedSearchTerm: String = ""
        private var lastFailedLoad: FailedLoadType? = null
        private val deletingTripIds = mutableSetOf<String>()

        init {
            loadFirstPage(isRefresh = false)
        }

        fun refresh() {
            searchDebounceJob?.cancel()
            loadFirstPage(isRefresh = true)
        }

        fun retry() {
            when (lastFailedLoad) {
                FailedLoadType.NEXT_PAGE -> loadNextPage()
                FailedLoadType.REFRESH -> loadFirstPage(isRefresh = true)
                FailedLoadType.FIRST_PAGE, null -> loadFirstPage(isRefresh = false)
            }
        }

        fun onSearchChange(term: String) {
            _uiState.update { it.copy(searchTerm = term) }
            searchDebounceJob?.cancel()

            val trimmed = term.trim()
            if (trimmed == lastFetchedSearchTerm) return

            searchDebounceJob =
                viewModelScope.launch {
                    if (trimmed.isNotBlank()) delay(300L)
                    loadFirstPage(isRefresh = false)
                }
        }

        fun onSortChange(
            sortBy: TripSortBy,
            descending: Boolean,
        ) {
            searchDebounceJob?.cancel()
            _uiState.update {
                it.copy(sortBy = sortBy, sortDescending = descending)
            }
            loadFirstPage(isRefresh = false)
        }

        fun loadNextPage() {
            val state = _uiState.value
            if (
                state.isLoading ||
                state.isRefreshing ||
                state.isLoadingMore ||
                !state.hasNextPage ||
                fetchJob?.isActive == true
            ) {
                return
            }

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
                    when (
                        val result =
                            tripSession.getUserTrips(
                                pageNumber = nextPage,
                                pageSize = PAGE_SIZE,
                                sortBy = state.sortBy,
                                sortDescending = state.sortDescending,
                                searchTerm = state.searchTerm.trim(),
                            )
                    ) {
                        is TripsResult.Success -> {
                            lastFailedLoad = null
                            val existingIds = _uiState.value.items.mapTo(HashSet()) { it.id }
                            val newItems = result.data.items.filterNot { it.id in existingIds }

                            _uiState.update {
                                it.copy(
                                    items = it.items + newItems,
                                    isLoadingMore = false,
                                    currentPage = result.data.pageNumber,
                                    hasNextPage = result.data.hasNextPage,
                                )
                            }
                        }

                        is TripsResult.Failure -> {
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

        fun deleteTrip(tripId: String) {
            if (tripId in deletingTripIds) return

            val currentItems = _uiState.value.items
            val tripToRestore = currentItems.firstOrNull { it.id == tripId } ?: return
            deletingTripIds += tripId
            val originalIndex = currentItems.indexOf(tripToRestore)

            _uiState.update { state ->
                state.copy(
                    items = state.items.filterNot { it.id == tripId },
                    error = null,
                    errorMessage = null,
                )
            }

            viewModelScope.launch {
                try {
                    tripSession.deleteTrip(tripId)
                    refresh()
                } catch (exception: CancellationException) {
                    throw exception
                } catch (exception: Exception) {
                    _uiState.update { state ->
                        val restoredItems = state.items.toMutableList()

                        if (restoredItems.none { it.id == tripId }) {
                            restoredItems.add(
                                originalIndex.coerceIn(0, restoredItems.size),
                                tripToRestore,
                            )
                        }

                        state.copy(
                            items = restoredItems,
                            error = TripsError.UNKNOWN,
                            errorMessage =
                                exception.message
                                    ?: "Nie udało się usunąć podróży.",
                        )
                    }
                } finally {
                    deletingTripIds -= tripId
                }
            }
        }

        private fun loadFirstPage(isRefresh: Boolean) {
            fetchJob?.cancel()
            val state = _uiState.value
            val trimmedSearch = state.searchTerm.trim()
            lastFetchedSearchTerm = trimmedSearch

            _uiState.update {
                it.copy(
                    isLoading = !isRefresh,
                    isRefreshing = isRefresh,
                    isLoadingMore = false,
                    error = null,
                    errorMessage = null,
                )
            }

            fetchJob =
                viewModelScope.launch {
                    when (
                        val result =
                            tripSession.getUserTrips(
                                pageNumber = 1,
                                pageSize = PAGE_SIZE,
                                sortBy = state.sortBy,
                                sortDescending = state.sortDescending,
                                searchTerm = trimmedSearch,
                            )
                    ) {
                        is TripsResult.Success -> {
                            lastFailedLoad = null
                            _uiState.update {
                                it.copy(
                                    items = result.data.items,
                                    isLoading = false,
                                    isRefreshing = false,
                                    currentPage = result.data.pageNumber,
                                    hasNextPage = result.data.hasNextPage,
                                    error = null,
                                    errorMessage = null,
                                )
                            }
                        }

                        is TripsResult.Failure -> {
                            lastFailedLoad =
                                if (isRefresh) {
                                    FailedLoadType.REFRESH
                                } else {
                                    FailedLoadType.FIRST_PAGE
                                }
                            _uiState.update {
                                it.copy(
                                    isLoading = false,
                                    isRefreshing = false,
                                    error = result.error,
                                    errorMessage = result.message,
                                )
                            }
                        }
                    }
                }
        }

        private companion object {
            const val PAGE_SIZE = 10
        }
    }
