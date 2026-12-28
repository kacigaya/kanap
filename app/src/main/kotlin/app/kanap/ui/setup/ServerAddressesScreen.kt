package app.kanap.ui.setup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.ServerAddress
import app.kanap.preview.dummyServerAddress
import app.kanap.ui.components.BaseDialog
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.setup.ServerAddressesAction
import app.kanap.viewmodel.setup.ServerAddressesState
import app.kanap.viewmodel.setup.ServerAddressesViewModel
import app.kit.theme.Space
import app.kit.ui.ConfirmDialog
import app.kit.ui.KitScreen
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow

@Composable
fun ServerAddressesScreen(
    serverId: String,
    navigateBack: () -> Unit,
    viewModel: ServerAddressesViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadAddresses(serverId) }

    ServerAddressesLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is ServerAddressesAction.OnBackClick -> navigateBack()
                else -> Unit
            }
            viewModel.onAction(action)
        },
    )
}

@Composable
fun ServerAddressesLayout(state: ServerAddressesState, onAction: (ServerAddressesAction) -> Unit) {
    var selectedAddress by remember { mutableStateOf<ServerAddress?>(null) }
    var openAddDialog by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        KitScreen(
            title = stringResource(CoreR.string.addresses),
            backIcon = painterResource(CoreR.drawable.ic_arrow_left),
            backLabel = stringResource(CoreR.string.back),
            onBack = { onAction(ServerAddressesAction.OnBackClick) },
            contentPadding =
                PaddingValues(
                    start = Space.ScreenMargin,
                    top = Space.S8,
                    end = Space.ScreenMargin,
                    bottom = 104.dp,
                ),
        ) {
            item(key = "addresses") {
                SettingsGroup {
                    state.addresses.forEachIndexed { index, address ->
                        SettingsRow(
                            title = address.address,
                            index = index,
                            count = state.addresses.size,
                            trailing = {
                                IconButton(
                                    onClick = { selectedAddress = address },
                                    shapes = IconButtonDefaults.shapes(),
                                ) {
                                    Icon(
                                        painter = painterResource(CoreR.drawable.ic_trash),
                                        contentDescription =
                                            stringResource(CoreR.string.remove_server_address),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            text = { Text(stringResource(CoreR.string.add_address)) },
            icon = {
                Icon(painter = painterResource(CoreR.drawable.ic_plus), contentDescription = null)
            },
            onClick = { openAddDialog = true },
            modifier = Modifier.align(Alignment.BottomEnd).safeDrawingPadding().padding(Space.S16),
        )
    }

    if (openAddDialog) {
        AddServerAddressDialog(
            onAdd = { address ->
                onAction(ServerAddressesAction.AddAddress(address))
                openAddDialog = false
            },
            onDismiss = { openAddDialog = false },
        )
    }

    selectedAddress?.let { address ->
        ConfirmDialog(
            title = stringResource(CoreR.string.remove_server_address),
            text = stringResource(CoreR.string.remove_server_address_dialog_text, address.address),
            confirmLabel = stringResource(CoreR.string.remove),
            cancelLabel = stringResource(CoreR.string.cancel),
            onConfirm = {
                selectedAddress = null
                onAction(ServerAddressesAction.DeleteAddress(address.id))
            },
            onDismiss = { selectedAddress = null },
        )
    }
}

@PreviewScreenSizes
@Composable
private fun ServerAddressesLayoutPreview() {
    KanapTheme {
        ServerAddressesLayout(
            state = ServerAddressesState(addresses = listOf(dummyServerAddress)),
            onAction = {},
        )
    }
}

@Composable
fun AddServerAddressDialog(onAdd: (address: String) -> Unit, onDismiss: () -> Unit) {
    var textFieldValue by remember { mutableStateOf(TextFieldValue(text = "")) }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(true) { focusRequester.requestFocus() }

    BaseDialog(
        title = stringResource(CoreR.string.add_server_address),
        onDismiss = onDismiss,
        negativeButton = {
            TextButton(onClick = onDismiss) { Text(text = stringResource(CoreR.string.cancel)) }
        },
        positiveButton = {
            TextButton(
                onClick = { onAdd(textFieldValue.text) },
                enabled = textFieldValue.text.isNotBlank(),
            ) {
                Text(text = stringResource(CoreR.string.add))
            }
        },
    ) { contentPadding ->
        TextField(
            value = textFieldValue,
            onValueChange = { textFieldValue = it },
            modifier =
                Modifier.padding(contentPadding).fillMaxWidth().focusRequester(focusRequester),
            placeholder = { Text("http://<server_ip>:8096") },
            keyboardOptions =
                KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
            singleLine = true,
            shape = TextFieldDefaults.roundedShape,
            colors = TextFieldDefaults.tonalColors(),
        )
    }
}

@Preview
@Composable
private fun AddServerAddressDialogPreview() {
    KanapTheme { AddServerAddressDialog(onAdd = {}, onDismiss = {}) }
}
