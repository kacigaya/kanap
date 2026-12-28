package app.kanap.tv.ui.setup

import android.view.KeyEvent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.Server
import app.kanap.data.model.ServerAddress
import app.kanap.data.model.ServerWithAddresses
import app.kanap.preview.dummyDiscoveredServer
import app.kanap.preview.dummyServer
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.setup.ServersAction
import app.kanap.viewmodel.setup.ServersEvent
import app.kanap.viewmodel.setup.ServersState
import app.kanap.viewmodel.setup.ServersViewModel
import app.kit.theme.Space
import java.util.UUID

@Composable
fun ServersScreen(
    navigateToUsers: () -> Unit,
    onAddClick: () -> Unit,
    viewModel: ServersViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(true) { viewModel.loadServers() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ServersEvent.ServerChanged -> navigateToUsers()
            else -> Unit
        }
    }

    ServersScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is ServersAction.OnAddClick -> onAddClick()
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
private fun ServersScreenLayout(state: ServersState, onAction: (ServersAction) -> Unit) {
    var openDeleteDialog by remember { mutableStateOf(false) }
    var selectedServer by remember { mutableStateOf<Server?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
        ) {
            Text(
                text = stringResource(id = CoreR.string.servers),
                style = MaterialTheme.typography.displayMedium,
            )
            Spacer(modifier = Modifier.height(Space.S32))
            if (state.servers.isEmpty()) {
                Text(
                    text = stringResource(id = CoreR.string.servers_no_servers),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.S32),
                    contentPadding = PaddingValues(horizontal = Space.S24),
                ) {
                    items(state.servers) { server ->
                        ServerItem(
                            name = server.server.name,
                            address = server.addresses.first().address,
                            onClick = { onAction(ServersAction.OnServerClick(server.server.id)) },
                            onLongClick = {
                                selectedServer = server.server
                                openDeleteDialog = true
                            },
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Space.S32))
            OutlinedButton(onClick = { onAction(ServersAction.OnAddClick) }) {
                Text(text = stringResource(id = CoreR.string.add_server))
            }
        }
    }

    if (openDeleteDialog && selectedServer != null) {
        var firstInteraction by remember { mutableStateOf(true) }
        AlertDialog(
            title = { Text(text = stringResource(CoreR.string.remove_server_dialog)) },
            text = {
                Text(
                    text =
                        stringResource(
                            CoreR.string.remove_server_dialog_text,
                            selectedServer!!.name,
                        ),
                )
            },
            onDismissRequest = { openDeleteDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        openDeleteDialog = false
                        onAction(ServersAction.DeleteServer(selectedServer!!.id))
                    },
                ) {
                    Text(text = stringResource(CoreR.string.confirm))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { openDeleteDialog = false },
                    modifier =
                        Modifier.onPreviewKeyEvent { event ->
                            // Long press on server would trigger the cancel button. This fixes that
                            // by capturing
                            // the first up event.
                            when (event.nativeKeyEvent.keyCode) {
                                KeyEvent.KEYCODE_DPAD_CENTER,
                                KeyEvent.KEYCODE_ENTER,
                                KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                                    if (firstInteraction) {
                                        if (event.nativeKeyEvent.action == KeyEvent.ACTION_UP) {
                                            firstInteraction = false
                                        }
                                        return@onPreviewKeyEvent true
                                    }
                                }
                            }
                            false
                        },
                ) {
                    Text(text = stringResource(CoreR.string.cancel))
                }
            },
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ServersScreenLayoutPreview() {
    KanapTheme {
        ServersScreenLayout(
            state =
                ServersState(
                    servers =
                        listOf(
                            ServerWithAddresses(
                                server = dummyServer,
                                addresses =
                                    listOf(
                                        ServerAddress(
                                            id = UUID.randomUUID(),
                                            address = dummyDiscoveredServer.address,
                                            serverId = "",
                                        ),
                                    ),
                                user = null,
                            ),
                        ),
                ),
            onAction = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun ServersScreenLayoutPreviewNoServers() {
    KanapTheme { ServersScreenLayout(state = ServersState(), onAction = {}) }
}
