package app.kanap.tv.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.preview.dummyDiscoveredServer
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.setup.AddServerAction
import app.kanap.viewmodel.setup.AddServerEvent
import app.kanap.viewmodel.setup.AddServerState
import app.kanap.viewmodel.setup.AddServerViewModel
import app.kit.theme.Space

@Composable
fun AddServerScreen(onSuccess: () -> Unit, viewModel: AddServerViewModel = viewModel()) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(true) { viewModel.discoverServers() }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is AddServerEvent.Success -> onSuccess()
        }
    }

    AddServerScreenLayout(state = state, onAction = { action -> viewModel.onAction(action) })
}

@Composable
private fun AddServerScreenLayout(state: AddServerState, onAction: (AddServerAction) -> Unit) {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }

    var serverAddress by rememberSaveable { mutableStateOf("") }

    val doConnect = { onAction(AddServerAction.OnConnectClick(serverAddress)) }

    LaunchedEffect(true) { focusRequester.requestFocus() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
        ) {
            Text(
                text = stringResource(id = CoreR.string.add_server),
                style = MaterialTheme.typography.displayMedium,
            )
            Spacer(modifier = Modifier.height(Space.S24))
            AnimatedVisibility(state.discoveredServers.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(Space.S24),
                    contentPadding = PaddingValues(horizontal = Space.S24),
                ) {
                    items(state.discoveredServers) { discoveredServer ->
                        DiscoveredServerItem(
                            name = discoveredServer.name,
                            onClick = {
                                serverAddress = discoveredServer.address
                                onAction(AddServerAction.OnConnectClick(discoveredServer.address))
                            },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Space.S8))
            OutlinedTextField(
                value = serverAddress,
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_server),
                        contentDescription = null,
                    )
                },
                onValueChange = { serverAddress = it },
                label = {
                    Text(text = stringResource(id = CoreR.string.edit_text_server_address_hint))
                },
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                keyboardActions = KeyboardActions(onGo = { doConnect() }),
                isError = state.error != null,
                enabled = !state.isLoading,
                supportingText = {
                    if (state.error != null) {
                        Text(
                            text = state.error!!.joinToString { it.asString(context.resources) },
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                modifier = Modifier.width(360.dp).focusRequester(focusRequester),
            )
            Spacer(modifier = Modifier.height(Space.S16))
            Box {
                Button(
                    onClick = { doConnect() },
                    enabled = !state.isLoading,
                    modifier = Modifier.width(360.dp),
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        if (state.isLoading) {
                            CircularProgressIndicator(
                                color = LocalContentColor.current,
                                modifier = Modifier.size(24.dp).align(Alignment.CenterStart),
                            )
                        }
                        Text(
                            text = stringResource(id = CoreR.string.add_server_btn_connect),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
        }
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun AddServerScreenLayoutPreview() {
    KanapTheme { AddServerScreenLayout(state = AddServerState(), onAction = {}) }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun AddServerScreenLayoutDiscoveredPreview() {
    KanapTheme {
        AddServerScreenLayout(
            state = AddServerState(discoveredServers = listOf(dummyDiscoveredServer)),
            onAction = {},
        )
    }
}
