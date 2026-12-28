package app.kanap.ui.explore

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.recalculateWindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.core.R as CoreR
import app.kanap.data.model.UiText
import app.kanap.ui.components.LocalBarSpace
import app.kanap.ui.components.PageTopBar
import app.kanap.ui.setup.LoadingButton
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.ExploreViewModel
import app.kit.theme.Space
import app.kit.ui.ConfirmDialog

@Composable
fun SeerrConnectScreen(
    address: String,
    navigateBack: () -> Unit,
    viewModel: ExploreViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(state.session) { if (state.session != null) navigateBack() }

    SeerrConnectLayout(
        state = state.copy(address = state.address.ifEmpty { address }),
        onAction = viewModel::onAction,
        onBack = navigateBack,
    )
}

@Composable
internal fun SeerrConnectLayout(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize().recalculateWindowInsets(),
        topBar = {
            PageTopBar(title = stringResource(CoreR.string.seerr_connect_title), onBack = onBack)
        },
        contentWindowInsets = WindowInsets.statusBars.union(WindowInsets.displayCutout),
    ) { innerPadding ->
        ConnectForm(
            state = state,
            onAction = onAction,
            modifier = Modifier.padding(innerPadding),
        )
    }
}

@Composable
internal fun SeerrConnectRow(error: UiText?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(horizontal = Space.S24, vertical = Space.S16),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painter = painterResource(CoreR.drawable.ic_compass), contentDescription = null)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(CoreR.string.seerr_connect_title),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = error?.asString() ?: stringResource(CoreR.string.seerr_connect_text),
                color =
                    if (error == null) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Icon(painter = painterResource(CoreR.drawable.ic_arrow_right), contentDescription = null)
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun DisconnectDialog(onDisconnect: () -> Unit, onDismiss: () -> Unit) {
    ConfirmDialog(
        title = stringResource(CoreR.string.seerr_disconnect_title),
        text = stringResource(CoreR.string.seerr_disconnect_text),
        confirmLabel = stringResource(CoreR.string.seerr_disconnect_confirm),
        cancelLabel = stringResource(CoreR.string.cancel),
        onConfirm = onDisconnect,
        onDismiss = onDismiss,
    )
}

@Composable
private fun ConnectForm(
    state: ExploreState,
    onAction: (ExploreAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    var address by rememberSaveable(state.address) { mutableStateOf(state.address) }
    val doConnect = { onAction(ExploreAction.OnConnectClick(address)) }

    Box(modifier = modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier =
                Modifier.widthIn(max = 480.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(Space.S24)
                    .padding(bottom = LocalBarSpace.current),
            verticalArrangement = Arrangement.spacedBy(Space.S16),
        ) {
            Text(
                text = stringResource(CoreR.string.seerr_connect_text),
                style = MaterialTheme.typography.bodyLarge,
            )
            TextField(
                value = address,
                onValueChange = { address = it },
                modifier = Modifier.fillMaxWidth(),
                enabled = !state.isLoading,
                label = { Text(text = stringResource(CoreR.string.seerr_address)) },
                leadingIcon = {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_server),
                        contentDescription = null,
                    )
                },
                supportingText = state.error?.let { error -> { Text(text = error.asString()) } },
                isError = state.error != null,
                keyboardOptions =
                    KeyboardOptions(
                        autoCorrectEnabled = false,
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                    ),
                keyboardActions = KeyboardActions(onGo = { doConnect() }),
                singleLine = true,
                shape = TextFieldDefaults.roundedShape,
                colors = TextFieldDefaults.tonalColors(),
            )
            LoadingButton(
                text = stringResource(CoreR.string.seerr_connect),
                onClick = doConnect,
                isLoading = state.isLoading,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = stringResource(CoreR.string.seerr_connect_notice),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@PreviewScreenSizes
@Composable
private fun SeerrConnectLayoutPreview() {
    KanapTheme { SeerrConnectLayout(state = ExploreState(), onAction = {}, onBack = {}) }
}
