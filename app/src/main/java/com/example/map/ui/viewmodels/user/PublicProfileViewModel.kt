package com.example.map.ui.viewmodels.user

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.map.domain.model.user.ReportUserResult
import com.example.map.domain.session.UserReportSession
import com.example.map.domain.validation.ReportReasonValidator
import com.example.map.ui.screens.user.PublicProfileUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PublicProfileViewModel
    @Inject
    constructor(
        private val userReportSession: UserReportSession,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow(PublicProfileUiState())
        val uiState: StateFlow<PublicProfileUiState> = _uiState.asStateFlow()

        fun openReportDialog() {
            _uiState.update {
                it.copy(
                    isReportDialogVisible = true,
                    reportReason = "",
                    isSubmittingReport = false,
                    reportError = null,
                    reportErrorMessage = null,
                )
            }
        }

        fun dismissReportDialog() {
            if (_uiState.value.isSubmittingReport) return

            _uiState.update {
                it.copy(
                    isReportDialogVisible = false,
                    reportReason = "",
                    reportError = null,
                    reportErrorMessage = null,
                )
            }
        }

        fun onReportReasonChange(value: String) {
            val limitedValue = value.take(ReportReasonValidator.MAX_LENGTH)
            _uiState.update {
                it.copy(
                    reportReason = limitedValue,
                    reportError = null,
                    reportErrorMessage = null,
                )
            }
        }

        fun submitReport(userId: String) {
            val state = _uiState.value
            if (ReportReasonValidator.validate(state.reportReason) != null || state.isSubmittingReport || userId.isBlank()) {
                return
            }

            _uiState.update {
                it.copy(
                    isSubmittingReport = true,
                    reportError = null,
                    reportErrorMessage = null,
                )
            }

            viewModelScope.launch {
                val result =
                    userReportSession.reportUser(
                        userId = userId,
                        reason = state.reportReason.trim(),
                    )

                when (result) {
                    is ReportUserResult.Success -> {
                        _uiState.update {
                            it.copy(
                                isReportDialogVisible = false,
                                reportReason = "",
                                isSubmittingReport = false,
                                reportError = null,
                                reportErrorMessage = null,
                                reportSuccessMessage = "Zgłoszenie zostało wysłane.",
                            )
                        }
                    }

                    is ReportUserResult.Failure -> {
                        _uiState.update {
                            it.copy(
                                isSubmittingReport = false,
                                reportError = result.error,
                                reportErrorMessage = result.message,
                            )
                        }
                    }
                }
            }
        }

        fun consumeSuccessMessage() {
            _uiState.update { it.copy(reportSuccessMessage = null) }
        }
    }
