package com.example.map.ui.screens.user

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.map.domain.model.user.UserSearchError
import com.example.map.domain.model.user.UserSummary
import com.example.map.ui.components.Header
import com.example.map.ui.theme.BackgroundDark
import com.example.map.ui.theme.ButtonLight
import com.example.map.ui.theme.ErrorRed
import com.example.map.ui.theme.SurfaceGray
import com.example.map.ui.theme.TextGray
import com.example.map.ui.viewmodels.user.UserDiscoveryUiState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun UserDiscoveryScreen(
    uiState: UserDiscoveryUiState,
    onSearchTermChange: (String) -> Unit,
    onClearSearch: () -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onUserClick: (UserSummary) -> Unit,
    onBackClick: () -> Unit,
    onProfileClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onLogoutClick: () -> Unit = {},
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .background(BackgroundDark),
    ) {
        Header(
            title = "Map",
            onProfileClick = onProfileClick,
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
                text = "Inni użytkownicy",
                color = TextGray,
                fontSize = 28.sp,
                modifier = Modifier.weight(1f),
            )

            Surface(
                modifier =
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onBackClick)
                        .testTag("user_discovery_back_button"),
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

        UserSearchField(
            searchTerm = uiState.searchTerm,
            onSearchTermChange = onSearchTermChange,
            onClearSearch = onClearSearch,
        )

        Box(modifier = Modifier.fillMaxSize()) {
            when {
                uiState.isInitialState -> UserDiscoveryInitialState()

                uiState.isLoading && uiState.users.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = ButtonLight,
                            modifier = Modifier.testTag("user_discovery_loading"),
                        )
                    }
                }

                uiState.error != null && uiState.users.isEmpty() -> {
                    UserDiscoveryErrorState(
                        error = uiState.error,
                        backendMessage = uiState.errorMessage,
                        onRetry = onRetry,
                    )
                }

                uiState.isEmpty -> UserDiscoveryEmptyState()

                else ->
                    UserDiscoveryResults(
                        uiState = uiState,
                        onLoadMore = onLoadMore,
                        onRetry = onRetry,
                        onUserClick = onUserClick,
                    )
            }
        }
    }
}

@Composable
private fun UserSearchField(
    searchTerm: String,
    onSearchTermChange: (String) -> Unit,
    onClearSearch: () -> Unit,
) {
    val focusManager = LocalFocusManager.current

    OutlinedTextField(
        value = searchTerm,
        onValueChange = onSearchTermChange,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("user_search_input"),
        placeholder = {
            Text(
                text = "Szukaj po imieniu lub nazwisku",
                color = TextGray,
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = TextGray,
            )
        },
        trailingIcon =
            if (searchTerm.isNotEmpty()) {
                {
                    IconButton(
                        onClick = onClearSearch,
                        modifier = Modifier.testTag("user_search_clear"),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Wyczyść",
                            tint = TextGray,
                        )
                    }
                }
            } else {
                null
            },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions =
            KeyboardActions(
                onSearch = { focusManager.clearFocus() },
            ),
        colors =
            OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = ButtonLight,
                unfocusedBorderColor = SurfaceGray,
                focusedLabelColor = ButtonLight,
                unfocusedLabelColor = TextGray,
                cursorColor = ButtonLight,
            ),
    )
}

@Composable
private fun UserDiscoveryInitialState() {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("user_discovery_initial"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = null,
            tint = TextGray,
            modifier = Modifier.size(48.dp),
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Wpisz imię lub nazwisko, aby znaleźć innych użytkowników.",
            color = TextGray,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UserDiscoveryEmptyState() {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("user_discovery_empty"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Brak użytkowników pasujących do wyszukiwania.",
            color = TextGray,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UserDiscoveryErrorState(
    error: UserSearchError,
    backendMessage: String?,
    onRetry: () -> Unit,
) {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp)
                .testTag("user_discovery_error"),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = userSearchErrorMessage(error, backendMessage),
            color = ErrorRed,
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
        )

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(
            onClick = onRetry,
            modifier = Modifier.testTag("user_discovery_retry"),
        ) {
            Text(text = "Spróbuj ponownie", color = ButtonLight)
        }
    }
}

@Composable
private fun UserDiscoveryResults(
    uiState: UserDiscoveryUiState,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onUserClick: (UserSummary) -> Unit,
) {
    val listState = rememberLazyListState()

    LaunchedEffect(
        listState,
        uiState.hasNextPage,
        uiState.isLoadingMore,
        uiState.isLoading,
        uiState.error,
    ) {
        snapshotFlow {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisible >= totalItems - 3
        }.distinctUntilChanged()
            .filter { it }
            .collect {
                if (
                    uiState.hasNextPage &&
                    !uiState.isLoadingMore &&
                    !uiState.isLoading &&
                    uiState.error == null
                ) {
                    onLoadMore()
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (uiState.isLoading) {
            LinearProgressIndicator(
                color = ButtonLight,
                trackColor = SurfaceGray,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                        .testTag("user_discovery_loading_bar"),
            )
        }

        if (uiState.error != null) {
            UserDiscoveryErrorBanner(
                error = uiState.error,
                backendMessage = uiState.errorMessage,
                onRetry = onRetry,
            )
        }

        LazyColumn(
            state = listState,
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .testTag("user_discovery_list"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(16.dp),
        ) {
            items(items = uiState.users, key = { it.id }) { user ->
                UserCard(
                    user = user,
                    onClick = { onUserClick(user) },
                )
            }

            if (uiState.isLoadingMore) {
                item(key = "loading_more") {
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(
                            color = ButtonLight,
                            modifier =
                                Modifier
                                    .size(28.dp)
                                    .testTag("user_discovery_loading_more"),
                            strokeWidth = 2.5.dp,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserCard(
    user: UserSummary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(SurfaceGray)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(14.dp)
                .testTag("user_card_${user.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier =
                Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(BackgroundDark),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = user.initials,
                color = ButtonLight,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
            )
        }

        Column(
            modifier =
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp),
        ) {
            Text(
                text = user.displayName,
                color = Color.White,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = "Zobacz profil",
                color = TextGray,
                fontSize = 13.sp,
            )
        }

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = TextGray,
        )
    }
}

@Composable
private fun UserDiscoveryErrorBanner(
    error: UserSearchError,
    backendMessage: String?,
    onRetry: () -> Unit,
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(SurfaceGray)
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .testTag("user_discovery_error_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = userSearchErrorMessage(error, backendMessage),
            color = ErrorRed,
            fontSize = 13.sp,
            modifier = Modifier.weight(1f),
        )

        TextButton(
            onClick = onRetry,
            modifier = Modifier.testTag("user_discovery_retry"),
        ) {
            Text(text = "Ponów", color = ButtonLight)
        }
    }
}

private fun userSearchErrorMessage(
    error: UserSearchError,
    backendMessage: String?,
): String =
    when (error) {
        UserSearchError.NETWORK -> "Brak połączenia z internetem."
        UserSearchError.UNAUTHORIZED -> "Sesja wygasła. Zaloguj się ponownie."
        UserSearchError.RATE_LIMITED -> "Zbyt wiele żądań. Odczekaj chwilę."
        UserSearchError.UNKNOWN -> backendMessage ?: "Nie udało się wyszukać użytkowników."
    }
