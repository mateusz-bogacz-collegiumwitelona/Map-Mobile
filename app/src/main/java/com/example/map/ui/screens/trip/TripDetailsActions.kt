package com.example.map.ui.screens.trip

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.DangerRed
import com.example.map.ui.theme.SurfaceGray

@Composable
internal fun TripActionsMenu(
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box {
        IconButton(
            onClick = { isExpanded = true },
            modifier = Modifier.testTag("trip_details_menu_button"),
        ) {
            Icon(
                imageVector = Icons.Default.MoreVert,
                contentDescription = "Więcej opcji",
                tint = ButtonLight,
            )
        }

        DropdownMenu(
            expanded = isExpanded,
            onDismissRequest = { isExpanded = false },
            containerColor = SurfaceGray,
        ) {
            DropdownMenuItem(
                text = { Text("Edytuj podróż", color = Color.White) },
                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = ButtonLight) },
                onClick = {
                    isExpanded = false
                    onEditClick()
                },
                modifier = Modifier.testTag("trip_details_edit"),
            )
            DropdownMenuItem(
                text = { Text("Usuń podróż", color = DangerRed) },
                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = DangerRed) },
                onClick = {
                    isExpanded = false
                    onDeleteClick()
                },
                modifier = Modifier.testTag("trip_details_delete"),
            )
        }
    }
}

@Composable
internal fun DeleteTripDialog(
    tripTitle: String,
    isDeleting: Boolean,
    errorMessage: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = { if (!isDeleting) onDismiss() },
        title = { Text("Usunąć podróż?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Czy na pewno chcesz usunąć podróż „$tripTitle”?")
                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = DangerRed,
                        modifier = Modifier.testTag("trip_details_delete_error"),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                enabled = !isDeleting,
                modifier = Modifier.testTag("trip_details_delete_confirm"),
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = DangerRed,
                    )
                } else {
                    Text("Usuń", color = DangerRed)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isDeleting,
                modifier = Modifier.testTag("trip_details_delete_cancel"),
            ) {
                Text("Anuluj")
            }
        },
    )
}
