package app.kanap.tv.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedSecureTextField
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.IconButton
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.UiText
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.viewmodel.setup.LoginAction
import app.kanap.viewmodel.setup.LoginEvent
import app.kanap.viewmodel.setup.LoginState
import app.kanap.viewmodel.setup.LoginViewModel
import app.kit.theme.Space

@Composable
fun LoginScreen(
    onSuccess: () -> Unit,
    onChangeServerClick: () -> Unit,
    prefilledUsername: String? = null,
    viewModel: LoginViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(true) {
        viewModel.loadServer()
        viewModel.loadDisclaimer()
        viewModel.loadQuickConnectEnabled()
    }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is LoginEvent.Success -> onSuccess()
        }
    }

    LoginScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is LoginAction.OnChangeServerClick -> onChangeServerClick()
                else -> Unit
            }
            viewModel.onAction(action)
        },
        prefilledUsername = prefilledUsername,
    )
}

@Composable
private fun LoginScreenLayout(
    state: LoginState,
    onAction: (LoginAction) -> Unit,
    prefilledUsername: String? = null,
) {
    var username by rememberSaveable { mutableStateOf(prefilledUsername ?: "") }
    val passwordState = rememberTextFieldState()

    val focusRequester = remember { FocusRequester() }
    val doLogin = { onAction(LoginAction.OnLoginClick(username, passwordState.text.toString())) }

    Box(modifier = Modifier.fillMaxSize()) {
        IconButton(
            onClick = { onAction(LoginAction.OnChangeServerClick) },
            modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
        ) {
            Icon(painter = painterResource(CoreR.drawable.ic_server), contentDescription = null)
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
        ) {
            Text(
                text = stringResource(id = CoreR.string.login),
                style = MaterialTheme.typography.displayMedium,
            )
            Spacer(modifier = Modifier.height(Space.S8))
            Text(
                text =
                    stringResource(
                        CoreR.string.server_subtitle,
                        state.serverName ?: "",
                    ),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(modifier = Modifier.height(Space.S24))
            OutlinedTextField(
                value = username,
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_user),
                        contentDescription = null,
                    )
                },
                onValueChange = { username = it },
                label = {
                    Text(
                        text =
                            stringResource(
                                id = CoreR.string.edit_text_username_hint,
                            ),
                    )
                },
                singleLine = true,
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Next,
                    ),
                isError = state.error != null,
                enabled = !state.isLoading,
                modifier = Modifier.width(360.dp).focusRequester(focusRequester),
            )
            Spacer(modifier = Modifier.height(Space.S16))
            OutlinedSecureTextField(
                state = passwordState,
                leadingIcon = {
                    Icon(
                        painter = painterResource(id = CoreR.drawable.ic_lock),
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text =
                            stringResource(
                                id = CoreR.string.edit_text_password_hint,
                            ),
                    )
                },
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Password,
                        imeAction = ImeAction.Go,
                    ),
                onKeyboardAction = { doLogin() },
                textObfuscationMode = TextObfuscationMode.Hidden,
                isError = state.error != null,
                enabled = !state.isLoading,
                supportingText = {
                    if (state.error != null) {
                        Text(
                            text = state.error!!.asString(),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                modifier = Modifier.width(360.dp),
            )
            Spacer(modifier = Modifier.height(Space.S24))
            Box {
                Button(
                    onClick = { doLogin() },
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
                            text =
                                stringResource(
                                    id = CoreR.string.login_btn_login,
                                ),
                            modifier = Modifier.align(Alignment.Center),
                        )
                    }
                }
            }
            AnimatedVisibility(state.quickConnectEnabled) {
                Column {
                    Spacer(modifier = Modifier.height(Space.S16))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.width(360.dp),
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        )
                        Text(
                            text = stringResource(CoreR.string.or),
                            color = DividerDefaults.color,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(Space.S16))
                    Box {
                        OutlinedButton(
                            onClick = { onAction(LoginAction.OnQuickConnectClick) },
                            modifier = Modifier.width(360.dp),
                        ) {
                            Box(modifier = Modifier.fillMaxWidth()) {
                                if (state.quickConnectCode != null) {
                                    CircularProgressIndicator(
                                        color = LocalContentColor.current,
                                        modifier =
                                            Modifier.size(24.dp).align(Alignment.CenterStart),
                                    )
                                }
                                Text(
                                    text =
                                        if (state.quickConnectCode != null) {
                                            state.quickConnectCode!!
                                        } else {
                                            stringResource(
                                                CoreR.string.login_btn_quick_connect,
                                            )
                                        },
                                    modifier = Modifier.align(Alignment.Center),
                                )
                            }
                        }
                    }
                }
            }
            if (state.disclaimer != null) {
                Text(
                    text = state.disclaimer!!,
                    modifier = Modifier.padding(Space.S24),
                )
            }
        }
    }

    LaunchedEffect(true) { focusRequester.requestFocus() }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun LoginScreenLayoutPreview() {
    KanapTheme {
        LoginScreenLayout(
            state = LoginState(serverName = "Demo Server", quickConnectEnabled = true),
            onAction = {},
        )
    }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun LoginScreenLayoutPreviewError() {
    KanapTheme {
        LoginScreenLayout(
            state =
                LoginState(
                    serverName = "Demo Server",
                    error = UiText.DynamicString("Invalid username or password"),
                ),
            onAction = {},
        )
    }
}
