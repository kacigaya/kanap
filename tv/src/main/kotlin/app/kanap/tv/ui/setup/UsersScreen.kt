package app.kanap.tv.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.jellyfin.JellyfinApi
import app.kanap.preview.dummyUsers
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.setup.UsersAction
import app.kanap.viewmodel.setup.UsersEvent
import app.kanap.viewmodel.setup.UsersState
import app.kanap.viewmodel.setup.UsersViewModel
import app.kit.theme.Space

@Composable
fun UsersScreen(
    navigateToHome: () -> Unit,
    onChangeServerClick: () -> Unit,
    onAddClick: () -> Unit,
    onPublicUserClick: (String) -> Unit,
    viewModel: UsersViewModel = viewModel(),
) {
    val context = LocalContext.current
    val api = JellyfinApi.getInstance(context)
    val state by viewModel.state.collectAsState()

    LaunchedEffect(true) { viewModel.loadUsers() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is UsersEvent.NavigateToHome -> navigateToHome()
        }
    }

    UsersScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is UsersAction.OnChangeServerClick -> onChangeServerClick()
                is UsersAction.OnAddClick -> onAddClick()
                is UsersAction.OnPublicUserClick -> onPublicUserClick(action.username)
                else -> Unit
            }
            viewModel.onAction(action)
        },
        baseUrl = api.api.baseUrl ?: "",
    )
}

@Composable
private fun UsersScreenLayout(state: UsersState, onAction: (UsersAction) -> Unit, baseUrl: String) {
    val focusRequester = remember { FocusRequester() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
        ) {
            Text(
                text = stringResource(id = CoreR.string.users),
                style = MaterialTheme.typography.displayMedium,
            )
            Text(
                text = stringResource(CoreR.string.server_subtitle, state.serverName ?: ""),
                style = MaterialTheme.typography.titleMedium,
                color = Color(0xFFBDBDBD),
            )
            Spacer(modifier = Modifier.height(Space.S32))
            if (state.users.isEmpty() && state.publicUsers.isEmpty()) {
                Text(
                    text = stringResource(id = CoreR.string.users_no_users),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.S24),
                    contentPadding = PaddingValues(Space.S24),
                    modifier = Modifier.focusRequester(focusRequester),
                ) {
                    items(state.users) {
                        UserItem(
                            user = it,
                            modifier = Modifier.padding(8.dp),
                            onClick = { user -> onAction(UsersAction.OnUserClick(user.id)) },
                            baseUrl = baseUrl,
                        )
                    }
                    items(state.publicUsers) {
                        UserItem(
                            user = it,
                            modifier = Modifier.alpha(0.7f).padding(8.dp),
                            onClick = { user ->
                                onAction(UsersAction.OnPublicUserClick(username = user.name))
                            },
                            baseUrl = baseUrl,
                        )
                    }
                }
                LaunchedEffect(true) { focusRequester.requestFocus() }
            }
            Spacer(modifier = Modifier.height(Space.S32))
            OutlinedButton(onClick = { onAction(UsersAction.OnAddClick) }) {
                Text(text = stringResource(id = CoreR.string.users_btn_add_user))
            }
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun UsersScreenLayoutPreview() {
    KanapTheme {
        UsersScreenLayout(
            state = UsersState(users = dummyUsers, publicUsers = dummyUsers, serverName = "Demo"),
            onAction = {},
            baseUrl = "https://demo.jellyfin.org/stable",
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun UsersScreenLayoutPreviewNoUsers() {
    KanapTheme {
        UsersScreenLayout(
            state = UsersState(serverName = "Demo"),
            onAction = {},
            baseUrl = "https://demo.jellyfin.org/stable",
        )
    }
}
