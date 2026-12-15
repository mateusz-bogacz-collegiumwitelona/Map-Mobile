package com.example.map.ui.viewmodels

import com.example.map.domain.model.common.PagedData
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSearchResult
import com.example.map.domain.model.user.UserSummary
import com.example.map.domain.session.UserDiscoverySession
import com.example.map.testing.FakeUserDiscoveryRepository
import com.example.map.ui.viewmodels.user.UserDiscoveryViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class UserDiscoveryViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeUserDiscoveryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeUserDiscoveryRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsInInitialStateWithoutRequestingUsers() =
        runTest(dispatcher) {
            val viewModel = createViewModel()

            assertTrue(viewModel.uiState.value.isInitialState)
            assertFalse(viewModel.uiState.value.isLoading)
            assertTrue(repository.calls.isEmpty())
        }

    @Test
    fun debouncesTypingAndSearchesOnlyLatestQuery() =
        runTest(dispatcher) {
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()

            viewModel.onSearchTermChange("a")
            advanceTimeBy(150)
            viewModel.onSearchTermChange("al")
            advanceTimeBy(150)
            viewModel.onSearchTermChange("ala")
            advanceTimeBy(350)
            advanceUntilIdle()

            assertEquals(1, repository.calls.size)
            assertEquals("ala", repository.calls.single().searchTerm)
            assertEquals(1, repository.calls.single().pageNumber)
            assertEquals(
                listOf("ala-1"),
                viewModel.uiState.value.users
                    .map { it.id },
            )
            assertFalse(viewModel.uiState.value.isLoading)
        }

    @Test
    fun trimsWhitespaceBeforeSearchingButKeepsRawInput() =
        runTest(dispatcher) {
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("  ala  ")
            advanceUntilIdle()

            assertEquals("ala", repository.calls.single().searchTerm)
            assertEquals("  ala  ", viewModel.uiState.value.searchTerm)
        }

    @Test
    fun blankQueryResetsToInitialStateWithoutAnotherRequest() =
        runTest(dispatcher) {
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()
            assertEquals(1, repository.calls.size)

            viewModel.onSearchTermChange("   ")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isInitialState)
            assertTrue(state.users.isEmpty())
            assertFalse(state.isLoading)
            assertEquals(1, repository.calls.size)
        }

    @Test
    fun clearSearchResetsToInitialState() =
        runTest(dispatcher) {
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()
            assertFalse(
                viewModel.uiState.value.users
                    .isEmpty(),
            )

            viewModel.clearSearch()
            advanceUntilIdle()

            assertEquals("", viewModel.uiState.value.searchTerm)
            assertTrue(viewModel.uiState.value.isInitialState)
            assertTrue(
                viewModel.uiState.value.users
                    .isEmpty(),
            )
        }

    @Test
    fun cancelsInFlightRequestWhenQueryChanges() =
        runTest(dispatcher) {
            val staleGate = CompletableDeferred<Unit>()
            repository.gateProvider = { query, _ ->
                if (query == "ala") staleGate else null
            }
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceTimeBy(350)
            runCurrent()
            assertEquals(1, repository.calls.size)

            viewModel.onSearchTermChange("bob")
            advanceUntilIdle()

            assertEquals(1, repository.cancelledCallsCount)
            assertEquals("bob", repository.calls.last().searchTerm)
            assertEquals(
                listOf("bob-1"),
                viewModel.uiState.value.users
                    .map { it.id },
            )
        }

    @Test
    fun ignoresStaleResponseThatArrivesAfterQueryChanged() =
        runTest(dispatcher) {
            val staleGate = CompletableDeferred<Unit>()
            repository.ignoreCancellation = true
            repository.gateProvider = { query, _ ->
                if (query == "ala") staleGate else null
            }
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceTimeBy(350)
            runCurrent()

            viewModel.onSearchTermChange("bob")
            advanceTimeBy(350)
            runCurrent()

            assertEquals(
                listOf("bob-1"),
                viewModel.uiState.value.users
                    .map { it.id },
            )

            staleGate.complete(Unit)
            advanceUntilIdle()

            assertEquals(
                listOf("bob-1"),
                viewModel.uiState.value.users
                    .map { it.id },
            )
        }

    @Test
    fun loadNextPageAppendsItemsAndDeduplicatesById() =
        runTest(dispatcher) {
            repository.resultProvider = { _, page ->
                val items =
                    when (page) {
                        1 -> listOf(user("1"), user("2"))
                        2 -> listOf(user("2"), user("3"))
                        else -> emptyList()
                    }
                success(items = items, page = page, totalPages = 2)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()

            assertTrue(viewModel.uiState.value.hasNextPage)

            viewModel.loadNextPage()
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertEquals(listOf("1", "2", "3"), state.users.map { it.id })
            assertEquals(2, state.currentPage)
            assertFalse(state.hasNextPage)
            assertEquals(2, repository.calls.size)
            assertEquals("ala", repository.calls.last().searchTerm)
            assertEquals(2, repository.calls.last().pageNumber)
        }

    @Test
    fun loadNextPageDoesNotStartOverlappingRequest() =
        runTest(dispatcher) {
            repository.resultProvider = { _, page ->
                success(items = listOf(user("p$page")), page = page, totalPages = 2)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()

            val nextPageGate = CompletableDeferred<Unit>()
            repository.gateProvider = { _, page ->
                if (page == 2) nextPageGate else null
            }

            viewModel.loadNextPage()
            runCurrent()
            assertTrue(viewModel.uiState.value.isLoadingMore)

            viewModel.loadNextPage()
            runCurrent()
            assertEquals(2, repository.calls.size)

            nextPageGate.complete(Unit)
            advanceUntilIdle()

            assertFalse(viewModel.uiState.value.isLoadingMore)
            assertEquals(
                listOf("p1", "p2"),
                viewModel.uiState.value.users
                    .map { it.id },
            )
            assertFalse(viewModel.uiState.value.hasNextPage)

            viewModel.loadNextPage()
            advanceUntilIdle()
            assertEquals(2, repository.calls.size)
        }

    @Test
    fun doesNotLoadNextPageWhenThereIsNoNextPage() =
        runTest(dispatcher) {
            repository.resultProvider = { _, page ->
                success(items = listOf(user("1")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()

            viewModel.loadNextPage()
            advanceUntilIdle()

            assertEquals(1, repository.calls.size)
        }

    @Test
    fun emptyResultShowsEmptyState() =
        runTest(dispatcher) {
            repository.resultProvider = { _, page ->
                success(items = emptyList(), page = page, totalPages = 0)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("nieistniejacy")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue(state.isEmpty)
            assertFalse(state.isInitialState)
            assertNull(state.error)
        }

    @Test
    fun firstPageErrorShowsErrorStateAndRetryReloadsFirstPage() =
        runTest(dispatcher) {
            repository.resultProvider = { _, _ ->
                UserSearchResult.Failure(UserSearchError.NETWORK, "Brak internetu")
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()

            val errorState = viewModel.uiState.value
            assertEquals(UserSearchError.NETWORK, errorState.error)
            assertEquals("Brak internetu", errorState.errorMessage)
            assertFalse(errorState.isLoading)
            assertFalse(errorState.isInitialState)

            repository.resultProvider = { _, page ->
                success(items = listOf(user("1")), page = page, totalPages = 1)
            }

            viewModel.retry()
            advanceUntilIdle()

            val recoveredState = viewModel.uiState.value
            assertNull(recoveredState.error)
            assertEquals(listOf("1"), recoveredState.users.map { it.id })
            assertEquals(2, repository.calls.size)
            assertEquals(1, repository.calls.last().pageNumber)
        }

    @Test
    fun nextPageErrorKeepsItemsAndRetryLoadsTheNextPage() =
        runTest(dispatcher) {
            repository.resultProvider = { _, page ->
                if (page == 1) {
                    success(items = listOf(user("1")), page = 1, totalPages = 2)
                } else {
                    UserSearchResult.Failure(UserSearchError.NETWORK, "Brak internetu")
                }
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()

            viewModel.loadNextPage()
            advanceUntilIdle()

            val errorState = viewModel.uiState.value
            assertEquals(UserSearchError.NETWORK, errorState.error)
            assertEquals(listOf("1"), errorState.users.map { it.id })
            assertEquals(1, errorState.currentPage)

            repository.resultProvider = { _, page ->
                success(items = listOf(user("2")), page = page, totalPages = 2)
            }

            viewModel.retry()
            advanceUntilIdle()

            val recoveredState = viewModel.uiState.value
            assertNull(recoveredState.error)
            assertEquals(listOf("1", "2"), recoveredState.users.map { it.id })
            assertEquals(2, recoveredState.currentPage)
            assertEquals(2, repository.calls.last().pageNumber)
        }

    @Test
    fun limitsSearchInputToBackendMaximumLength() =
        runTest(dispatcher) {
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("a".repeat(120))
            advanceUntilIdle()

            assertEquals(100, viewModel.uiState.value.searchTerm.length)
            assertEquals(
                100,
                repository.calls
                    .single()
                    .searchTerm.length,
            )
        }

    @Test
    fun repeatedWhitespaceOnlyChangeDoesNotTriggerAnotherRequest() =
        runTest(dispatcher) {
            repository.resultProvider = { query, page ->
                success(items = listOf(user("$query-$page")), page = page, totalPages = 1)
            }

            val viewModel = createViewModel()
            viewModel.onSearchTermChange("ala")
            advanceUntilIdle()
            assertEquals(1, repository.calls.size)

            viewModel.onSearchTermChange("ala ")
            advanceUntilIdle()

            assertEquals(1, repository.calls.size)
        }

    private fun createViewModel() =
        UserDiscoveryViewModel(
            UserDiscoverySession(repository),
        )

    private fun user(id: String) =
        UserSummary(
            id = id,
            firstName = "Jan",
            lastName = "Kowalski",
        )

    private fun success(
        items: List<UserSummary>,
        page: Int,
        totalPages: Int,
    ) = UserSearchResult.Success(
        PagedData(
            items = items,
            pageNumber = page,
            pageSize = 20,
            totalCount = totalPages * 20,
            totalPages = totalPages,
            hasPreviousPage = page > 1,
            hasNextPage = page < totalPages,
        ),
    )
}
