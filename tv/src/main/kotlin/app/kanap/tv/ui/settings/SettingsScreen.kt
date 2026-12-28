package app.kanap.tv.ui.settings

import android.app.Activity
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.util.ObserveAsEvents
import app.kanap.util.restart
import app.kanap.viewmodel.settings.DeviceType
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kanap.viewmodel.settings.SettingsAction
import app.kanap.viewmodel.settings.SettingsEvent
import app.kanap.viewmodel.settings.SettingsState
import app.kanap.viewmodel.settings.SettingsViewModel
import app.kit.theme.Space
import timber.log.Timber

@Composable
fun SettingsScreen(
    navigateToSubSettings: (indexes: List<Int>) -> Unit,
    navigateToServers: () -> Unit,
    navigateToUsers: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadPreferences(emptyList(), DeviceType.TV) }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SettingsEvent.NavigateToSettings -> navigateToSubSettings(event.indexes)
            is SettingsEvent.NavigateToSettingsFileEdit -> {}
            is SettingsEvent.NavigateToUsers -> navigateToUsers()
            is SettingsEvent.NavigateToServers -> navigateToServers()
            is SettingsEvent.NavigateToAbout -> Unit
            is SettingsEvent.UpdateTheme -> Unit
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
                } catch (e: Exception) {
                    Timber.e(e)
                }
            }
        }
    }

    SettingsScreenLayout(
        state = state,
        onAction = { action ->
            when (action) {
                is SettingsAction.OnUpdate -> {
                    viewModel.onAction(action)
                    viewModel.loadPreferences(emptyList(), DeviceType.TV)
                }
                else -> Unit
            }
        },
    )
}

@Composable
private fun SettingsScreenLayout(state: SettingsState, onAction: (SettingsAction) -> Unit) {
    val focusRequester = remember { FocusRequester() }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S24),
        contentPadding =
            PaddingValues(
                horizontal = Space.S24 * 2,
                vertical = Space.S32,
            ),
        modifier = Modifier.fillMaxSize().focusRequester(focusRequester),
    ) {
        item(span = { GridItemSpan(this.maxLineSpan) }) {
            Text(
                text = stringResource(id = CoreR.string.title_settings),
                style = MaterialTheme.typography.displayMedium,
            )
        }
        items(state.preferenceGroups) { group ->
            SettingsGroupCard(group = group, onAction = onAction)
        }
    }
    LaunchedEffect(true) { focusRequester.requestFocus() }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun SettingsScreenLayoutPreview() {
    KanapTheme {
        SettingsScreenLayout(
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
                                                CoreR.string.settings_category_appearance,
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
fun SettingsSubScreen(
    indexes: List<Int> = emptyList(),
    navigateToSubSettings: (indexes: List<Int>) -> Unit,
    navigateToServers: () -> Unit,
    navigateToUsers: () -> Unit,
    viewModel: SettingsViewModel = viewModel(),
) {
    val context = LocalContext.current

    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(true) { viewModel.loadPreferences(indexes, DeviceType.TV) }

    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is SettingsEvent.NavigateToSettings -> navigateToSubSettings(event.indexes)
            is SettingsEvent.NavigateToSettingsFileEdit -> {}
            is SettingsEvent.NavigateToUsers -> navigateToUsers()
            is SettingsEvent.NavigateToServers -> navigateToServers()
            is SettingsEvent.NavigateToAbout -> Unit
            is SettingsEvent.UpdateTheme -> Unit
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
                } catch (e: Exception) {
                    Timber.e(e)
                }
            }
        }
    }

    SettingsSubScreenLayout(
        title = indexes.last(),
        state = state,
        onAction = { action ->
            when (action) {
                is SettingsAction.OnUpdate -> {
                    viewModel.onAction(action)
                    viewModel.loadPreferences(indexes, DeviceType.TV)
                }
                else -> Unit
            }
        },
    )
}

@Composable
private fun SettingsSubScreenLayout(
    @StringRes title: Int,
    state: SettingsState,
    onAction: (SettingsAction) -> Unit,
) {
    val focusRequester = remember { FocusRequester() }

    var focusedPreference by
        remember(state.preferenceGroups.isNotEmpty()) {
            mutableStateOf(state.preferenceGroups.firstOrNull()?.preferences?.firstOrNull())
        }

    Column(
        modifier =
            Modifier.fillMaxSize()
                .padding(
                    start = Space.S32,
                    top = Space.S24 * 2,
                    end = Space.S32,
                ),
    ) {
        Column {
            Text(text = stringResource(id = title), style = MaterialTheme.typography.displayMedium)
            Text(
                text = stringResource(id = CoreR.string.title_settings),
                style = MaterialTheme.typography.headlineMedium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.S32)) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Space.S24),
                contentPadding = PaddingValues(vertical = Space.S32),
                modifier = Modifier.weight(1f).focusRequester(focusRequester),
            ) {
                items(state.preferenceGroups) { group ->
                    SettingsGroupCard(
                        group = group,
                        onAction = onAction,
                        onFocusChange = { focusState, preference ->
                            if (focusState.isFocused) {
                                focusedPreference = preference
                            }
                        },
                    )
                }
            }
            Box(modifier = Modifier.weight(2f)) {
                focusedPreference?.let { preference ->
                    when (preference) {
                        is PreferenceSelect -> {
                            SettingsSelectDetailsCard(
                                preference = preference,
                                modifier = Modifier.fillMaxSize().padding(bottom = Space.S32),
                                onUpdate = { value ->
                                    onAction(
                                        SettingsAction.OnUpdate(preference.copy(value = value)),
                                    )
                                },
                            )
                        }
                        is PreferenceMultiSelect -> {
                            SettingsMultiSelectDetailsCard(
                                preference = preference,
                                modifier = Modifier.fillMaxSize().padding(bottom = Space.S32),
                                onUpdate = { value ->
                                    onAction(
                                        SettingsAction.OnUpdate(preference.copy(value = value)),
                                    )
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    LaunchedEffect(true) { focusRequester.requestFocus() }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun SettingsSubScreenLayoutPreview() {
    KanapTheme {
        SettingsSubScreenLayout(
            title = CoreR.string.title_settings,
            state =
                SettingsState(
                    preferenceGroups =
                        listOf(
                            PreferenceGroup(
                                preferences =
                                    listOf(
                                        PreferenceSelect(
                                            nameStringResource = CoreR.string.pref_player_mpv_hwdec,
                                            backendPreference = Preference("", ""),
                                            options = CoreR.array.mpv_hwdec,
                                            optionValues = CoreR.array.mpv_hwdec,
                                        ),
                                    ),
                            ),
                        ),
                ),
            onAction = {},
        )
    }
}
