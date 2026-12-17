package com.example.map.ui.components.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.ErrorRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray

@Composable
fun ProfileDetailsSection(
    isReadOnly: Boolean,
    firstName: String = "",
    lastName: String = "",
    displayName: String =
        listOf(firstName, lastName)
            .filter { it.isNotBlank() }
            .joinToString(" "),
    initials: String = displayName.toInitials(),
    bio: String? = null,
    onFirstNameChange: (String) -> Unit = {},
    onLastNameChange: (String) -> Unit = {},
    firstNameError: String? = null,
    lastNameError: String? = null,
    fieldsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    if (isReadOnly) {
        ProfileIdentity(
            displayName = displayName,
            initials = initials,
            bio = bio,
            modifier = modifier,
        )
    } else {
        Column(modifier = modifier) {
            ProfileNameField(
                value = firstName,
                onValueChange = onFirstNameChange,
                label = "Imię",
                error = firstNameError,
                enabled = fieldsEnabled,
                imeAction = ImeAction.Next,
                testTag = "profile_first_name",
            )

            Spacer(modifier = Modifier.height(12.dp))

            ProfileNameField(
                value = lastName,
                onValueChange = onLastNameChange,
                label = "Nazwisko",
                error = lastNameError,
                enabled = fieldsEnabled,
                imeAction = ImeAction.Done,
                testTag = "profile_last_name",
            )
        }
    }
}

@Composable
private fun ProfileIdentity(
    displayName: String,
    initials: String,
    bio: String?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SurfaceGray),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = initials,
                color = ButtonLight,
                fontSize = 22.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = displayName,
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (bio.isNullOrBlank()) {
                Text(
                    text = "Podróże i statystyki użytkownika",
                    color = TextGray,
                    fontSize = 13.sp,
                )
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = bio,
                    color = TextGray,
                    fontSize = 14.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ProfileNameField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    error: String?,
    enabled: Boolean,
    imeAction: ImeAction,
    testTag: String,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(text = label, color = TextGray) },
        singleLine = true,
        enabled = enabled,
        isError = error != null,
        supportingText =
            error?.let { message ->
                { Text(text = message, color = ErrorRed) }
            },
        keyboardOptions = KeyboardOptions(imeAction = imeAction),
        modifier =
            Modifier
                .fillMaxWidth()
                .background(SurfaceGray, RoundedCornerShape(8.dp))
                .testTag(testTag),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Color.Transparent,
                unfocusedBorderColor = Color.Transparent,
                disabledBorderColor = Color.Transparent,
                errorBorderColor = ErrorRed,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                disabledTextColor = Color.White.copy(alpha = 0.6f),
                cursorColor = ButtonLight,
                errorSupportingTextColor = ErrorRed,
            ),
    )
}

private fun String.toInitials(): String =
    split(" ")
        .filter { it.isNotBlank() }
        .mapNotNull { it.firstOrNull()?.uppercaseChar() }
        .joinToString("")
        .ifEmpty { "?" }
