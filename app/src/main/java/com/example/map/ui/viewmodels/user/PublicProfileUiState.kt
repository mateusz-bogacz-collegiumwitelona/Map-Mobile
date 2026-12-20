package com.example.map.ui.viewmodels.user

import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.validation.ReportReasonError
import com.example.map.domain.validation.ReportReasonValidator

data class PublicProfileUiState(
    val isReportDialogVisible: Boolean = false,
    val reportReason: String = "",
    val isSubmittingReport: Boolean = false,
    val reportError: ReportUserError? = null,
    val reportErrorMessage: String? = null,
    val reportSuccessMessage: String? = null,
) {
    val trimmedLength: Int
        get() = reportReason.trim().length

    val reasonValidationError: ReportReasonError?
        get() =
            if (reportReason.isEmpty()) {
                null
            } else {
                ReportReasonValidator.validate(reportReason)
            }

    val isReasonTooShort: Boolean
        get() = reasonValidationError == ReportReasonError.TOO_SHORT

    val canSubmitReport: Boolean
        get() = ReportReasonValidator.validate(reportReason) == null && !isSubmittingReport
}
