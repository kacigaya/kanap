package app.kanap.ui.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.ServerWithAddresses
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyServerAddress
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.setup.ServersAction
import app.kanap.viewmodel.setup.ServersEvent
import app.kanap.viewmodel.setup.ServersState
import app.kanap.viewmodel.setup.ServersViewModel
import app.kit.ui.ActionSheet
import app.kit.ui.ConfirmDialog
import app.kit.ui.SheetAction

@Composable
fun ServersScreen(
    navigateToUsers: () -> Unit,
    navigateToAddresses: (serverId: String) -> Unit,
    onAddClick: () -> Unit,
    onBackClick: () -> Unit,
    showBack: Boolean = true,
    viewModel: ServersViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadServers() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ServersEvent.ServerChanged -> navigateToUsers()
            else -> Unit
        }
    }

    ServersScreenLayout(
        state = state,
        showBack = showBack,
        onAction = { action ->
            when (action) {
                is ServersAction.OnAddClick -> onAddClick()
                is ServersAction.OnBackClick -> onBackClick()
                is ServersAction.NavigateToAddresses -> navigateToAddresses(action.serverId)
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServersScreenLayout(
    state: ServersState,
    showBack: Boolean = true,
    onAction: (ServersAction) -> Unit,
) {
    var openDeleteDialog by remember { mutableStateOf(false) }
    var showBottomSheet by remember { mutableStateOf(false) }
    var selectedServer by remember { mutableStateOf<ServerWithAddresses?>(null) }

    RootLayout {
        Column(
            modifier =
                Modifier.padding(horizontal = 24.dp)
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .align(Alignment.Center),
        ) {
            Spacer(modifier = Modifier.weight(0.2f))
            Image(
                painter = painterResource(id = CoreR.drawable.ic_banner),
                contentDescription = null,
                modifier = Modifier.width(250.dp).align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.height(32.dp))
            Text(
                text = stringResource(CoreR.string.servers),
                modifier = Modifier.semantics { heading() },
                style = MaterialTheme.typography.headlineMediumEmphasized,
            )
            Spacer(modifier = Modifier.height(32.dp))
            if (state.servers.isEmpty()) {
                Text(
                    text = stringResource(CoreR.string.servers_no_servers),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.weight(1f))
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                ) {
                    items(state.servers) { server ->
                        ServerItem(
                            name = server.server.name,
                            address = server.addresses.first().address,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = {
                                onAction(ServersAction.OnServerClick(serverId = server.server.id))
                            },
                            onLongClick = {
                                selectedServer = server
                                showBottomSheet = true
                            },
                        )
                    }
                }
            }
        }
        if (showBack) {
            IconButton(
                shapes = IconButtonDefaults.shapes(),
                onClick = { onAction(ServersAction.OnBackClick) },
                modifier = Modifier.padding(start = 8.dp),
            ) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_arrow_left),
                    contentDescription = null,
                )
            }
        }
        ExtendedFloatingActionButton(
            onClick = { onAction(ServersAction.OnAddClick) },
            icon = { Icon(painterResource(CoreR.drawable.ic_plus), contentDescription = null) },
            text = { Text(text = stringResource(CoreR.string.servers_btn_add_server)) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp),
        )
    }

    if (openDeleteDialog && selectedServer != null) {
        ConfirmDialog(
            title = stringResource(CoreR.string.remove_server_dialog),
            text =
                stringResource(
                    CoreR.string.remove_server_dialog_text,
                    selectedServer!!.server.name,
                ),
            confirmLabel = stringResource(CoreR.string.remove),
            cancelLabel = stringResource(CoreR.string.cancel),
            onConfirm = {
                openDeleteDialog = false
                onAction(ServersAction.DeleteServer(selectedServer!!.server.id))
            },
            onDismiss = { openDeleteDialog = false },
        )
    }

    if (showBottomSheet && selectedServer != null) {
        ActionSheet(
            title = selectedServer!!.server.name,
            actions =
                listOf(
                    SheetAction(
                        label = stringResource(CoreR.string.addresses),
                        icon = painterResource(CoreR.drawable.ic_globe),
                        onClick = {
                            onAction(ServersAction.NavigateToAddresses(selectedServer!!.server.id))
                        },
                    ),
                    SheetAction(
                        label = stringResource(CoreR.string.remove_server_dialog),
                        icon = painterResource(CoreR.drawable.ic_trash),
                        destructive = true,
                        onClick = { openDeleteDialog = true },
                    ),
                ),
            onDismiss = { showBottomSheet = false },
            summary = selectedServer!!.addresses.first().address,
            icon = painterResource(CoreR.drawable.ic_server),
        )
    }
}

@PreviewScreenSizes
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
                                addresses = listOf(dummyServerAddress),
                                user = null,
                            ),
                        ),
                ),
            onAction = {},
        )
    }
}
