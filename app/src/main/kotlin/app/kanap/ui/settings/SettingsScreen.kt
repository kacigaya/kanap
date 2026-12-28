package app.kanap.ui.settings

import android.app.Activity
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.kanap.BuildConfig
import app.kanap.core.R as CoreR
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.util.restart
import app.kanap.viewmodel.settings.DeviceType
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.SettingsAction
import app.kanap.viewmodel.settings.SettingsEvent
import app.kanap.viewmodel.settings.SettingsFileEditAction
import app.kanap.viewmodel.settings.SettingsFileEditViewModel
import app.kanap.viewmodel.settings.SettingsState
import app.kanap.viewmodel.settings.SettingsViewModel
import app.kanap.viewmodel.themeMode
import app.kit.theme.ThemeMode
import app.kit.theme.setAppNightMode
import app.kit.ui.ConfirmDialog
import app.kit.ui.KitScreen
import timber.log.Timber

@Composable
fun SettingsScreen(
    indexes: List<Int> = emptyList(),
    navigateToSettings: (indexes: List<Int>) -> Unit,
    navigateToSettingsFileEdit: (filePath: String) -> Unit,
    navigateToServers: () -> Unit,
    navigateToUsers: () -> Unit,
    navigateToAbout: () -> Unit,
    navigateBack: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadPreferences(indexes, DeviceType.PHONE) }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SettingsEvent.NavigateToSettings -> navigateToSettings(event.indexes)
            is SettingsEvent.NavigateToSettingsFileEdit ->
                navigateToSettingsFileEdit(event.filePath)
            is SettingsEvent.NavigateToUsers -> navigateToUsers()
            is SettingsEvent.NavigateToServers -> navigateToServers()
            is SettingsEvent.NavigateToAbout -> navigateToAbout()
            is SettingsEvent.UpdateTheme -> {
                val mode = themeMode(event.theme)
                setAppNightMode(context.applicationContext, mode)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    AppCompatDelegate.setDefaultNightMode(
                        when (mode) {
                            ThemeMode.System -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
                            ThemeMode.Light -> AppCompatDelegate.MODE_NIGHT_NO
                            ThemeMode.Dark -> AppCompatDelegate.MODE_NIGHT_YES
                        },
                    )
                    if (mode == ThemeMode.System) (context as? Activity)?.recreate()
                }
            }
            is SettingsEvent.LaunchIntent -> {
                try {
                    context.startActivity(event.intent)
                } catch (e: Exception) {
                    Timber.e(e)
                }
            }
            is SettingsEvent.RestartActivity -> {
                try {
                    (context as Activity).restart()
                } catch (_: Exception) {}
            }
        }
    }

    SettingsScreenLayout(
        title = indexes.last(),
        state = state,
        onAction = { action ->
            when (action) {
                is SettingsAction.OnBackClick -> navigateBack()
                is SettingsAction.OnUpdate -> {
                    viewModel.onAction(action)
                    viewModel.loadPreferences(indexes, DeviceType.PHONE)
                }
            }
        },
        header = {
            if (indexes.last() == CoreR.string.title_settings && !BuildConfig.DEBUG) {
                item(key = "updates") { UpdateSettings() }
            }
        },
    )
}

@Composable
internal fun SettingsScreenLayout(
    @StringRes title: Int,
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
    header: LazyListScope.() -> Unit = {},
) {
    KitScreen(
        title = stringResource(title),
        backIcon = painterResource(CoreR.drawable.ic_arrow_left),
        backLabel = stringResource(CoreR.string.back),
        onBack = { onAction(SettingsAction.OnBackClick) },
    ) {
        header()
        items(state.preferenceGroups) { group ->
            SettingsGroupCard(group = group, onAction = onAction)
        }
    }
}

@PreviewScreenSizes
@Composable
private fun SettingsScreenLayoutPreview() {
    KanapTheme {
        SettingsScreenLayout(
            title = CoreR.string.title_settings,
            state =
                SettingsState(
                    preferenceGroups =
                        listOf(
                            PreferenceGroup(
                                nameStringResource = null,
                                preferences =
                                    listOf(
                                        PreferenceCategory(
                                            nameStringResource =
                                                CoreR.string.settings_category_language,
                                            iconDrawableId = CoreR.drawable.ic_languages,
                                        ),
                                    ),
                            ),
                            PreferenceGroup(
                                nameStringResource = null,
                                preferences =
                                    listOf(
                                        PreferenceCategory(
                                            nameStringResource =
                                                CoreR.string.settings_category_interface,
                                            iconDrawableId = CoreR.drawable.ic_palette,
                                        ),
                                    ),
                            ),
                        ),
                ),
            onAction = {},
        )
    }
}

@Composable
fun SettingsFileEditScreen(
    filePath: String,
    navigateBack: () -> Unit,
    viewModel: SettingsFileEditViewModel = viewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(filePath) { viewModel.loadFile(filePath = filePath) }

    SettingsFileEditScreenLayout(
        fileName = filePath.split("/").last(),
        initialText = state.initialText,
        onAction = { action ->
            when (action) {
                is SettingsFileEditAction.OnBackClick -> navigateBack()
                else -> viewModel.onAction(action)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsFileEditScreenLayout(
    fileName: String,
    initialText: String,
    onAction: (SettingsFileEditAction) -> Unit,
) {
    val textFieldState = rememberTextFieldState()
    val isModified = initialText != textFieldState.text

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(initialText) {
        textFieldState.setTextAndPlaceCursorAtEnd(initialText)
        focusRequester.requestFocus()
    }

    var showDiscardDialog by remember { mutableStateOf(false) }
    BackHandler(isModified) { showDiscardDialog = true }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreR.string.edit_file_title, fileName)) },
                navigationIcon = {
                    IconButton(
                        shapes = IconButtonDefaults.shapes(),
                        onClick = {
                            if (isModified) showDiscardDialog = true
                            else onAction(SettingsFileEditAction.OnBackClick)
                        },
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_arrow_left),
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    IconButton(
                        shapes = IconButtonDefaults.shapes(),
                        onClick = {
                            val text = textFieldState.text.toString()
                            onAction(SettingsFileEditAction.OnSave(text))
                        },
                        enabled = isModified,
                    ) {
                        Icon(
                            painter = painterResource(CoreR.drawable.ic_save),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        TextField(
            state = textFieldState,
            modifier = Modifier.fillMaxSize().padding(innerPadding).focusRequester(focusRequester),
            textStyle =
                TextStyle(
                    fontSize = 14.sp,
                    fontFamily = FontFamily.Monospace,
                ),
            keyboardOptions = KeyboardOptions(autoCorrectEnabled = false),
            colors =
                TextFieldDefaults.colors(
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                ),
        )
    }

    if (showDiscardDialog) {
        ConfirmDialog(
            title = stringResource(CoreR.string.discard_changes_dialog_title),
            text = stringResource(CoreR.string.discard_changes_dialog_text),
            confirmLabel = stringResource(CoreR.string.discard),
            cancelLabel = stringResource(CoreR.string.cancel),
            onConfirm = { onAction(SettingsFileEditAction.OnBackClick) },
            onDismiss = { showDiscardDialog = false },
        )
    }
}

@Composable
@PreviewScreenSizes
private fun SettingsFileEditScreenLayoutPreview() {
    KanapTheme {
        SettingsFileEditScreenLayout(
            fileName = "mpv.conf",
            initialText = "sample text",
            onAction = {},
        )
    }
}
