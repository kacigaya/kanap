package app.kanap.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.User
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.setup.UsersAction
import app.kanap.viewmodel.setup.UsersState
import app.kanap.viewmodel.setup.UsersViewModel
import app.kit.theme.Space
import app.kit.ui.ConfirmDialog
import java.util.UUID

@Composable
fun UsersScreen(
    navigateToHome: () -> Unit,
    onChangeServerClick: () -> Unit,
    onAddClick: () -> Unit,
    onBackClick: () -> Unit,
    onPublicUserClick: (String) -> Unit,
    showBack: Boolean = true,
    viewModel: UsersViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadUsers() }

    ObserveAsEvents(viewModel.events) { navigateToHome() }

    UsersScreenLayout(
        state = state,
        showBack = showBack,
        onAction = { action ->
            when (action) {
                is UsersAction.OnChangeServerClick -> onChangeServerClick()
                is UsersAction.OnAddClick -> onAddClick()
                is UsersAction.OnBackClick -> onBackClick()
                is UsersAction.OnPublicUserClick -> onPublicUserClick(action.username)
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
internal fun UsersScreenLayout(
    state: UsersState,
    showBack: Boolean = true,
    onAction: (UsersAction) -> Unit,
) {
    var deleteUser by remember { mutableStateOf<User?>(null) }

    RootLayout {
        Column(
            modifier =
                Modifier.padding(horizontal = 24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .align(Alignment.Center),
        ) {
            Spacer(modifier = Modifier.weight(0.2f))
            SetupHeader(stringResource(CoreR.string.users))
            Text(
                text = stringResource(CoreR.string.server_subtitle, state.serverName ?: ""),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(24.dp))
            if (state.users.isEmpty() && state.publicUsers.isEmpty()) {
                Text(
                    text = stringResource(CoreR.string.users_no_users),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 128.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Space.S16),
                    verticalArrangement = Arrangement.spacedBy(Space.S24),
                ) {
                    itemsIndexed(state.users, key = { _, user -> user.id }) { index, user ->
                        UserItem(
                            name = user.name,
                            image = state.images[user.id],
                            index = index,
                            onClick = { onAction(UsersAction.OnUserClick(userId = user.id)) },
                            onLongClick = { deleteUser = user },
                        )
                    }
                    itemsIndexed(state.publicUsers, key = { _, user -> user.id }) { index, user ->
                        UserItem(
                            name = user.name,
                            image = state.images[user.id],
                            index = state.users.size + index,
                            modifier = Modifier.alpha(0.7f),
                            onClick = {
                                onAction(UsersAction.OnPublicUserClick(username = user.name))
                            },
                        )
                    }
                    item(key = "add") {
                        AddUserItem(onClick = { onAction(UsersAction.OnAddClick) })
                    }
                }
            }
        }
        if (showBack) {
            BackButton(
                onClick = { onAction(UsersAction.OnBackClick) },
                contentDescription = stringResource(CoreR.string.back),
            )
        }
        ChangeServerButton(onClick = { onAction(UsersAction.OnChangeServerClick) })
        if (state.users.isEmpty() && state.publicUsers.isEmpty()) {
            ExtendedFloatingActionButton(
                onClick = { onAction(UsersAction.OnAddClick) },
                icon = { Icon(painterResource(CoreR.drawable.ic_plus), contentDescription = null) },
                text = { Text(text = stringResource(CoreR.string.users_btn_add_user)) },
                modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
            )
        }

        deleteUser?.let { user ->
            ConfirmDialog(
                title = stringResource(CoreR.string.remove_user_dialog),
                text = stringResource(CoreR.string.remove_user_dialog_text, user.name),
                confirmLabel = stringResource(CoreR.string.remove),
                cancelLabel = stringResource(CoreR.string.cancel),
                onConfirm = {
                    deleteUser = null
                    onAction(UsersAction.OnDeleteUser(user.id))
                },
                onDismiss = { deleteUser = null },
            )
        }
    }
}

@PreviewScreenSizes
@Composable
private fun UsersScreenLayoutPreview() {
    KanapTheme {
        UsersScreenLayout(
            state =
                UsersState(
                    users = listOf(User(id = UUID.randomUUID(), name = "Bob", serverId = "")),
                    publicUsers =
                        listOf(User(id = UUID.randomUUID(), name = "Alice", serverId = "")),
                ),
            onAction = {},
        )
    }
}
