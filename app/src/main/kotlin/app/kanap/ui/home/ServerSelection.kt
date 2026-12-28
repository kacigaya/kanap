package app.kanap.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.ListItemShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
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
import app.kit.theme.Space
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerSelectionBottomSheet(
    currentServerId: String,
    onUpdate: () -> Unit,
    onManage: () -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
    viewModel: ServersViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadServers() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is ServersEvent.ServerChanged -> onUpdate()
            is ServersEvent.AddressChanged -> onUpdate()
        }
    }

    ServerSelectionBottomSheetLayout(
        currentServerId = currentServerId,
        state = state,
        onManage = onManage,
        onAction = { action -> viewModel.onAction(action) },
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ServerSelectionBottomSheetLayout(
    currentServerId: String,
    state: ServersState,
    onManage: () -> Unit,
    onAction: (action: ServersAction) -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        LazyColumn(
            contentPadding =
                PaddingValues(
                    start = Space.S16,
                    end = Space.S16,
                    bottom = Space.S24,
                ),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            serverItems(
                servers = state.servers,
                currentServerId = currentServerId,
                onClick = { onAction(ServersAction.OnServerClick(it)) },
                onClickAddress = { onAction(ServersAction.OnAddressClick(addressId = it)) },
            )
            item(key = "manage") {
                OutlinedButton(
                    onClick = onManage,
                    shapes = ButtonDefaults.shapes(),
                    modifier = Modifier.fillMaxWidth().padding(top = Space.S16),
                ) {
                    Text(text = stringResource(CoreR.string.manage_servers))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
@Preview
private fun ServerSelectionBottomSheetPreview() {
    KanapTheme {
        ServerSelectionBottomSheetLayout(
            currentServerId = "",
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
            onManage = {},
            onAction = {},
            onDismissRequest = {},
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded),
        )
    }
}

private fun LazyListScope.serverItems(
    servers: List<ServerWithAddresses>,
    currentServerId: String,
    onClick: (serverId: String) -> Unit,
    onClickAddress: (addressId: UUID) -> Unit,
) {
    val rows = servers.flatMap { server ->
        val addresses =
            server.addresses.takeIf { server.server.id == currentServerId && it.size > 1 }.orEmpty()
        listOf(server to null) + addresses.map { server to it }
    }
    itemsIndexed(
        items = rows,
        key = { _, (server, address) -> address?.id?.toString() ?: server.server.id },
    ) { index, (server, address) ->
        val shapes = ListItemDefaults.segmentedShapes(index = index, count = rows.size)
        if (address == null) {
            ServerSelectionItem(
                server = server,
                selected = server.server.id == currentServerId,
                shapes = shapes,
                onClick = { onClick(server.server.id) },
            )
        } else {
            ServerAddressItem(
                address = address.address,
                selected = address.id == server.server.currentServerAddressId,
                shapes = shapes,
                onClick = { onClickAddress(address.id) },
            )
        }
    }
}

@Composable
private fun ServerSelectionItem(
    server: ServerWithAddresses,
    selected: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
) {
    val address =
        server.addresses
            .firstOrNull { it.id == server.server.currentServerAddressId }
            ?.takeIf { !selected || server.addresses.size < 2 }
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        enabled = server.server.currentUserId != null,
        leadingContent = {
            Icon(painter = painterResource(CoreR.drawable.ic_server), contentDescription = null)
        },
        supportingContent =
            address?.let {
                { Text(text = it.address, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        trailingContent = selectedIcon(selected),
        colors = serverColors(),
    ) {
        Text(text = server.server.name, style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun ServerAddressItem(
    address: String,
    selected: Boolean,
    shapes: ListItemShapes,
    onClick: () -> Unit,
) {
    SegmentedListItem(
        selected = selected,
        onClick = onClick,
        shapes = shapes,
        leadingContent = { Spacer(modifier = Modifier.size(Space.S24)) },
        trailingContent = selectedIcon(selected),
        colors = serverColors(),
    ) {
        Text(text = address, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

private fun selectedIcon(selected: Boolean): (@Composable () -> Unit)? =
    if (selected) {
        { Icon(painter = painterResource(CoreR.drawable.ic_check), contentDescription = null) }
    } else {
        null
    }

@Composable
private fun serverColors() =
    ListItemDefaults.segmentedColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
    )
