package com.example.map.ui.viewmodels

import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.session.UserSession
import com.example.map.domain.validation.ReportReasonValidator
import com.example.map.testing.FakeUserRepository
import com.example.map.ui.viewmodels.user.PublicProfileViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class PublicProfileViewModelTest {
    private val dispatcher = StandardTestDispatcher()
    private lateinit var repository: FakeUserRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
        repository = FakeUserRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun startsWithClosedDialogAndEmptyState() {
        val viewModel = createViewModel()
        val state = viewModel.uiState.value

        assertFalse(state.isReportDialogVisible)
        assertEquals("", state.reportReason)
        assertFalse(state.isSubmittingReport)
        assertFalse(state.canSubmitReport)
        assertNull(state.reportError)
        assertNull(state.reportSuccessMessage)
    }

    @Test
    fun openAndDismissReportDialogResetsFormState() {
        val viewModel = createViewModel()

        viewModel.openReportDialog()
        assertTrue(viewModel.uiState.value.isReportDialogVisible)

        viewModel.onReportReasonChange("Nieodpowiednie zachowanie")
        assertEquals("Nieodpowiednie zachowanie", viewModel.uiState.value.reportReason)

        viewModel.dismissReportDialog()
        assertFalse(viewModel.uiState.value.isReportDialogVisible)
        assertEquals("", viewModel.uiState.value.reportReason)
    }

    @Test
    fun validatesReasonLengthAfterTrimmingAndCapsAtMaxLength() {
        val viewModel = createViewModel()
        viewModel.openReportDialog()

        assertFalse(viewModel.uiState.value.canSubmitReport)
        assertFalse(viewModel.uiState.value.isReasonTooShort)

        viewModel.onReportReasonChange("   abcd   ")
        assertEquals(4, viewModel.uiState.value.trimmedLength)
        assertTrue(viewModel.uiState.value.isReasonTooShort)
        assertFalse(viewModel.uiState.value.canSubmitReport)

        viewModel.onReportReasonChange("  abcde  ")
        assertEquals(5, viewModel.uiState.value.trimmedLength)
        assertFalse(viewModel.uiState.value.isReasonTooShort)
        assertTrue(viewModel.uiState.value.canSubmitReport)

        viewModel.onReportReasonChange("x".repeat(550))
        assertEquals(ReportReasonValidator.MAX_LENGTH, viewModel.uiState.value.reportReason.length)
        assertTrue(viewModel.uiState.value.canSubmitReport)
    }

    @Test
    fun submitReportIgnoresInvalidReasonOrBlankUserId() =
        runTest(dispatcher) {
            val viewModel = createViewModel()
            viewModel.openReportDialog()
            viewModel.onReportReasonChange("abc")

            viewModel.submitReport("user-1")
            advanceUntilIdle()
            assertTrue(repository.reportCalls.isEmpty())

            viewModel.onReportReasonChange("Poprawny powód zgłoszenia")
            viewModel.submitReport("   ")
            advanceUntilIdle()
            assertTrue(repository.reportCalls.isEmpty())
        }

    @Test
    fun successfulSubmissionShowsLoadingThenClosesDialogAndSetsSuccessMessage() =
        runTest(dispatcher) {
            val gate = CompletableDeferred<Unit>()
            repository.reportGate = gate

            val viewModel = createViewModel()
            viewModel.openReportDialog()
            viewModel.onReportReasonChange("  Użytkownik publikuje spam  ")

            viewModel.submitReport("user-42")
            runCurrent()

            assertTrue(viewModel.uiState.value.isSubmittingReport)
            assertFalse(viewModel.uiState.value.canSubmitReport)

            viewModel.dismissReportDialog()
            assertTrue(viewModel.uiState.value.isReportDialogVisible)

            gate.complete(Unit)
            advanceUntilIdle()

            val finalState = viewModel.uiState.value
            assertFalse(finalState.isSubmittingReport)
            assertFalse(finalState.isReportDialogVisible)
            assertEquals("", finalState.reportReason)
            assertNull(finalState.reportError)
            assertEquals("Zgłoszenie zostało wysłane.", finalState.reportSuccessMessage)
            assertEquals(1, repository.reportCalls.size)
            assertEquals("user-42", repository.reportCalls.single().userId)
            assertEquals("Użytkownik publikuje spam", repository.reportCalls.single().reason)

            viewModel.consumeSuccessMessage()
            assertNull(viewModel.uiState.value.reportSuccessMessage)
        }

    @Test
    fun failedSubmissionKeepsDialogOpenWithErrorAndClearsErrorOnInputChange() =
        runTest(dispatcher) {
            repository.reportResult =
                ReportUserResult.Failure(
                    error = ReportUserError.NETWORK,
                    message = "Brak internetu",
                )

            val viewModel = createViewModel()
            viewModel.openReportDialog()
            viewModel.onReportReasonChange("Spam na profilu")

            viewModel.submitReport("user-42")
            advanceUntilIdle()

            val errorState = viewModel.uiState.value
            assertTrue(errorState.isReportDialogVisible)
            assertFalse(errorState.isSubmittingReport)
            assertEquals(ReportUserError.NETWORK, errorState.reportError)
            assertEquals("Brak internetu", errorState.reportErrorMessage)
            assertNull(errorState.reportSuccessMessage)

            viewModel.onReportReasonChange("Spam na profilu!")
            assertNull(viewModel.uiState.value.reportError)
            assertNull(viewModel.uiState.value.reportErrorMessage)
        }

    private fun createViewModel() =
        PublicProfileViewModel(
            UserSession(repository),
        )
}
