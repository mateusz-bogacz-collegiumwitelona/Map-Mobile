package com.example.map.ui.components.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.user.ReportUserError
import com.example.map.domain.validation.ReportReasonValidator
import com.example.map.ui.screens.user.PublicProfileUiState
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.DangerRed
import com.example.map.ui.theme.ErrorRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray

@Composable
fun ReportUserDialog(
    uiState: PublicProfileUiState,
    onReasonChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {
            if (!uiState.isSubmittingReport) {
                onDismiss()
            }
        },
        title = {
            Text(
                text = "Zgłoś użytkownika",
                color = Color.White,
                fontSize = 20.sp,
            )
        },
        text = {
            Column {
                Text(
                    text =
                        "Twoje zgłoszenie jest w 100% anonimowe. " +
                            "Zgłaszany użytkownik nie dowie się, kto je wysłał.",
                    color = TextGray,
                    fontSize = 14.sp,
                    modifier = Modifier.testTag("report_anonymity_note"),
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = uiState.reportReason,
                    onValueChange = onReasonChange,
                    enabled = !uiState.isSubmittingReport,
                    minLines = 3,
                    maxLines = 5,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .testTag("report_reason_input"),
                    placeholder = {
                        Text(
                            text = "Opisz powód zgłoszenia (min. 5 znaków)...",
                            color = TextGray,
                            fontSize = 14.sp,
                        )
                    },
                    isError = uiState.isReasonTooShort || uiState.reportError != null,
                    colors =
                        OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            disabledTextColor = TextGray,
                            focusedBorderColor = ButtonLight,
                            unfocusedBorderColor = BackgroundDark,
                            errorBorderColor = ErrorRed,
                            cursorColor = ButtonLight,
                        ),
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text =
                            if (uiState.isReasonTooShort) {
                                "Wymagane minimum ${ReportReasonValidator.MIN_LENGTH} znaków"
                            } else {
                                ""
                            },
                        color = ErrorRed,
                        fontSize = 12.sp,
                    )

                    Text(
                        text = "${uiState.trimmedLength} / ${ReportReasonValidator.MAX_LENGTH}",
                        color = TextGray,
                        fontSize = 12.sp,
                        modifier = Modifier.testTag("report_char_counter"),
                    )
                }

                if (uiState.reportError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = reportUserErrorMessage(uiState.reportError, uiState.reportErrorMessage),
                        color = ErrorRed,
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("report_error_message"),
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                modifier = Modifier.testTag("report_submit_button"),
                enabled = uiState.canSubmitReport,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = DangerRed,
                        contentColor = BackgroundDark,
                        disabledContainerColor = DangerRed.copy(alpha = 0.4f),
                        disabledContentColor = BackgroundDark.copy(alpha = 0.7f),
                    ),
                shape = RoundedCornerShape(8.dp),
            ) {
                if (uiState.isSubmittingReport) {
                    CircularProgressIndicator(
                        modifier =
                            Modifier
                                .size(18.dp)
                                .testTag("report_submit_loading"),
                        color = BackgroundDark,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(text = "Wyślij zgłoszenie", fontSize = 14.sp)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("report_cancel_button"),
                enabled = !uiState.isSubmittingReport,
                colors =
                    ButtonDefaults.textButtonColors(
                        contentColor = TextGray,
                        disabledContentColor = TextGray.copy(alpha = 0.4f),
                    ),
            ) {
                Text(text = "Anuluj", fontSize = 14.sp)
            }
        },
        containerColor = SurfaceGray,
        titleContentColor = Color.White,
        textContentColor = TextGray,
    )
}

private fun reportUserErrorMessage(
    error: ReportUserError,
    backendMessage: String?,
): String =
    when (error) {
        ReportUserError.NETWORK -> "Brak połączenia z internetem."
        ReportUserError.UNAUTHORIZED -> "Sesja wygasła. Zaloguj się ponownie."
        ReportUserError.RATE_LIMITED -> "Zbyt wiele zgłoszeń. Spróbuj ponownie później."
        ReportUserError.NOT_FOUND -> "Nie znaleziono użytkownika."
        ReportUserError.VALIDATION ->
            when (backendMessage) {
                "You cannot report yourself." -> "Nie możesz zgłosić samego siebie."
                "You cannot report an administrator." -> "Nie można zgłosić administratora."
                else -> backendMessage ?: "Powód zgłoszenia musi mieć od 5 do 500 znaków."
            }
        ReportUserError.UNKNOWN -> backendMessage ?: "Nie udało się wysłać zgłoszenia."
    }
