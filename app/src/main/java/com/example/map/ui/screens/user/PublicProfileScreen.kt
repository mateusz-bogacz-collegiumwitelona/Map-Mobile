package com.example.map.ui.screens.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.ui.components.Header
import com.example.map.ui.components.dialog.ReportUserDialog
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.DangerRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.user.PublicProfileUiState
import kotlinx.coroutines.delay

@Composable
fun PublicProfileScreen(
    userId: String,
    displayName: String,
    uiState: PublicProfileUiState = PublicProfileUiState(),
    onOpenReportDialog: () -> Unit = {},
    onDismissReportDialog: () -> Unit = {},
    onReportReasonChange: (String) -> Unit = {},
    onSubmitReport: () -> Unit = {},
    onConsumeSuccessMessage: () -> Unit = {},
    onBackClick: () -> Unit,
    onSettingsClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
) {
    val safeDisplayName = displayName.ifBlank { "Użytkownik" }
    val initials =
        safeDisplayName
            .split(" ")
            .filter { it.isNotBlank() }
            .mapNotNull { it.firstOrNull()?.uppercaseChar() }
            .joinToString("")
            .ifEmpty { "?" }

    LaunchedEffect(uiState.reportSuccessMessage) {
        if (uiState.reportSuccessMessage != null) {
            delay(4_000L)
            onConsumeSuccessMessage()
        }
    }

    if (uiState.isReportDialogVisible) {
        ReportUserDialog(
            uiState = uiState,
            onReasonChange = onReportReasonChange,
            onDismiss = onDismissReportDialog,
            onConfirm = onSubmitReport,
        )
    }

    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark)
                .testTag("public_profile_$userId"),
    ) {
        Header(
            title = "Map",
            onSettingsClick = onSettingsClick,
            onLogoutClick = onLogoutClick,
        )

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Profil użytkownika",
                color = TextGray,
                fontSize = 28.sp,
                modifier = Modifier.weight(1f),
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(role = Role.Button, onClick = onOpenReportDialog)
                            .testTag("public_profile_report_button"),
                    color = SurfaceGray,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Flag,
                        contentDescription = "Zgłoś użytkownika",
                        tint = DangerRed,
                        modifier = Modifier.padding(9.dp),
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    modifier =
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onBackClick)
                            .testTag("public_profile_back_button"),
                    color = ButtonLight,
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Wróć",
                        tint = TextGray,
                        modifier = Modifier.padding(9.dp),
                    )
                }
            }
        }

        if (uiState.reportSuccessMessage != null) {
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SurfaceGray)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("public_profile_report_success_banner"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = uiState.reportSuccessMessage,
                    color = ButtonLight,
                    fontSize = 14.sp,
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = onConsumeSuccessMessage,
                    modifier = Modifier.testTag("public_profile_report_success_dismiss"),
                ) {
                    Text(text = "OK", color = ButtonLight)
                }
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                        .testTag("public_profile_screen"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(80.dp)
                            .clip(CircleShape)
                            .background(SurfaceGray),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = initials,
                        color = ButtonLight,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = safeDisplayName,
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Profil publiczny",
                    color = ButtonLight,
                    fontSize = 14.sp,
                )

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Szczegóły tego profilu i jego podróże będą dostępne wkrótce.",
                    color = TextGray,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
