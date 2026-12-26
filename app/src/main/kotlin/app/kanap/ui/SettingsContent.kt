package app.kanap.ui

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.util.fastFilterNotNull
import androidx.compose.ui.util.fastForEachIndexed
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import app.kanap.core.R as CoreR
import app.kanap.data.PermissionDefinitions
import app.kanap.data.Preference as PreferenceBackend
import app.kanap.data.Preference
import app.kanap.util.isPermissionGranted
import app.kanap.util.openAppSettings
import app.kanap.util.shouldShowPermissionRationale
import app.kanap.viewmodel.PreferenceAppLanguage
import app.kanap.viewmodel.PreferenceCategory
import app.kanap.viewmodel.PreferenceFileEdit
import app.kanap.viewmodel.PreferenceGroup
import app.kanap.viewmodel.PreferenceIntInput
import app.kanap.viewmodel.PreferenceItem
import app.kanap.viewmodel.PreferenceLongInput
import app.kanap.viewmodel.PreferenceMultiSelect
import app.kanap.viewmodel.PreferencePermission
import app.kanap.viewmodel.PreferenceSelect
import app.kanap.viewmodel.PreferenceSwitch
import app.kanap.viewmodel.SettingsAction
import app.kit.theme.Space
import app.kit.theme.ThemeMode
import app.kit.ui.FilterChips
import app.kit.ui.RadioRow
import app.kit.ui.SearchField
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker
import kotlinx.coroutines.launch

@Composable
fun SettingsGroupCard(
    group: PreferenceGroup,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    SettingsGroup(
        modifier = modifier,
        title = group.nameStringResource?.let { stringResource(it) },
    ) {
        group.preferences.fastForEachIndexed { index, preference ->
            when (preference) {
                is PreferenceCategory ->
                    SettingsCategoryCard(
                        preference = preference,
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceSwitch ->
                    SettingsSwitchCard(
                        preference = preference,
                        onClick = {
                            onAction(
                                SettingsAction.OnUpdate(
                                    preference.copy(value = !preference.value),
                                ),
                            )
                            preference.onClick(preference)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceSelect if preference.nameStringResource == CoreR.string.theme ->
                    SettingsThemeCard(
                        preference = preference,
                        onUpdate = { value ->
                            onAction(SettingsAction.OnUpdate(preference.copy(value = value)))
                            preference.onUpdate(value)
                        },
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceSelect ->
                    SettingsSelectCard(
                        preference = preference,
                        onUpdate = { value ->
                            onAction(SettingsAction.OnUpdate(preference.copy(value = value)))
                            preference.onUpdate(value)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceMultiSelect ->
                    SettingsMultiSelectCard(
                        preference = preference,
                        onUpdate = { value ->
                            onAction(SettingsAction.OnUpdate(preference.copy(value = value)))
                            preference.onUpdate(value)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceIntInput ->
                    SettingsIntInputCard(
                        preference = preference,
                        onUpdate = { value ->
                            onAction(SettingsAction.OnUpdate(preference.copy(value = value)))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceLongInput ->
                    SettingsLongInputCard(
                        preference = preference,
                        onUpdate = { value ->
                            onAction(SettingsAction.OnUpdate(preference.copy(value = value)))
                        },
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceAppLanguage ->
                    SettingsAppLanguageCard(
                        preference = preference,
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferencePermission ->
                    SettingsPermissionCard(
                        preference = preference,
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
                is PreferenceFileEdit ->
                    SettingsFileEditCard(
                        preference = preference,
                        modifier = Modifier.fillMaxWidth(),
                        index = index,
                        count = group.preferences.size,
                    )
            }
        }
    }
}

@Preview
@Composable
private fun SettingsGroupCardPreview() {
    KanapTheme {
        SettingsGroupCard(
            group =
                PreferenceGroup(
                    nameStringResource = CoreR.string.mpv_player,
                    preferences =
                        listOf(
                            PreferenceSwitch(
                                nameStringResource = CoreR.string.mpv_player,
                                descriptionStringRes = CoreR.string.mpv_player_summary,
                                backendPreference = Preference("", false),
                            ),
                            PreferenceSelect(
                                nameStringResource = CoreR.string.pref_player_mpv_hwdec,
                                dependencies = listOf(Preference("", false)),
                                backendPreference = Preference("", ""),
                                options = CoreR.array.mpv_hwdec,
                                optionValues = CoreR.array.mpv_hwdec,
                            ),
                            PreferenceSelect(
                                nameStringResource = CoreR.string.pref_player_mpv_vo,
                                dependencies = listOf(Preference("", false)),
                                backendPreference = Preference("", ""),
                                options = CoreR.array.mpv_vos,
                                optionValues = CoreR.array.mpv_vos,
                            ),
                            PreferenceSelect(
                                nameStringResource = CoreR.string.pref_player_mpv_ao,
                                dependencies = listOf(Preference("", false)),
                                backendPreference = Preference("", ""),
                                options = CoreR.array.mpv_aos,
                                optionValues = CoreR.array.mpv_aos,
                            ),
                        ),
                ),
            onAction = {},
        )
    }
}

@Composable
private fun PreferenceRow(
    preference: PreferenceItem,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
    title: String = stringResource(preference.nameStringResource),
    summary: String? = preference.descriptionStringRes?.let { stringResource(it) },
    trailing: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
) {
    SettingsRow(
        title = title,
        modifier = modifier,
        summary = summary,
        icon = preference.iconDrawableId?.let { painterResource(it) },
        index = index,
        count = count,
        enabled = preference.enabled,
        trailing = trailing,
        onClick = onClick,
    )
}

@Composable
fun SettingsCategoryCard(
    preference: PreferenceCategory,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    PreferenceRow(preference, index, count, modifier) { preference.onClick(preference) }
}

@Preview
@Composable
private fun SettingsCategoryCardPreview() {
    KanapTheme {
        SettingsCategoryCard(
            preference =
                PreferenceCategory(nameStringResource = CoreR.string.settings_category_player),
        )
    }
}

@Preview
@Composable
private fun SettingsCategoryCardDescriptionPreview() {
    KanapTheme {
        SettingsCategoryCard(
            preference =
                PreferenceCategory(
                    nameStringResource = CoreR.string.settings_category_player,
                    descriptionStringRes = CoreR.string.settings_category_player,
                ),
        )
    }
}

@Preview
@Composable
private fun SettingsCategoryCardIconPreview() {
    KanapTheme {
        SettingsCategoryCard(
            preference =
                PreferenceCategory(
                    nameStringResource = CoreR.string.settings_category_player,
                    iconDrawableId = CoreR.drawable.ic_play,
                ),
        )
    }
}

@Composable
fun SettingsSwitchCard(
    preference: PreferenceSwitch,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    SettingsRow(
        title = stringResource(preference.nameStringResource),
        modifier = modifier,
        summary = preference.descriptionStringRes?.let { stringResource(it) },
        icon = preference.iconDrawableId?.let { painterResource(it) },
        index = index,
        count = count,
        enabled = preference.enabled,
        checked = preference.enabled && preference.value,
        onCheckedChange = { onClick() },
    )
}

@Preview
@Composable
private fun SettingsSwitchCardPreview() {
    KanapTheme {
        SettingsSwitchCard(
            preference =
                PreferenceSwitch(
                    nameStringResource = CoreR.string.settings_use_cache_title,
                    backendPreference = Preference("", true),
                    value = false,
                ),
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun SettingsSwitchCardDisabledPreview() {
    KanapTheme {
        SettingsSwitchCard(
            preference =
                PreferenceSwitch(
                    nameStringResource = CoreR.string.settings_use_cache_title,
                    backendPreference = Preference("", true),
                    enabled = false,
                ),
            onClick = {},
        )
    }
}

@Composable
fun SettingsThemeCard(
    preference: PreferenceSelect,
    onUpdate: (value: String?) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val values = stringArrayResource(preference.optionValues)
    val names = stringArrayResource(preference.options)
    val modes = ThemeMode.entries.associateWith { it.name.lowercase() }

    ThemePicker(
        themeMode =
            modes.entries.firstOrNull { it.value == preference.value }?.key ?: ThemeMode.System,
        onThemeModeChange = { onUpdate(modes.getValue(it)) },
        title = stringResource(preference.nameStringResource),
        label = { mode ->
            if (mode == ThemeMode.System) stringResource(CoreR.string.theme_auto)
            else names[values.indexOf(modes.getValue(mode))]
        },
        modifier = modifier,
        icon = { mode ->
            painterResource(
                when (mode) {
                    ThemeMode.System -> CoreR.drawable.ic_smartphone
                    ThemeMode.Light -> CoreR.drawable.ic_sun
                    ThemeMode.Dark -> CoreR.drawable.ic_moon
                },
            )
        },
        index = index,
        count = count,
    )
}

@Composable
fun SettingsSelectCard(
    preference: PreferenceSelect,
    onUpdate: (value: String?) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val optionValues = stringArrayResource(preference.optionValues)
    val optionNames = stringArrayResource(preference.options)
    val notSetString = stringResource(CoreR.string.not_set)

    val options =
        remember(preference.nameStringResource) {
            val options = mutableListOf<Pair<String?, String>>()

            if (preference.optionsIncludeNull) {
                options.add(Pair(null, notSetString))
            }
            options.addAll(optionValues.zip(optionNames))

            options
        }

    val optionsMap = remember(options) { options.toMap() }

    var showDialog by remember { mutableStateOf(false) }

    PreferenceRow(
        preference,
        index,
        count,
        modifier,
        summary = optionsMap.getOrDefault(preference.value, notSetString),
    ) {
        showDialog = true
    }

    if (showDialog) {
        SettingsSelectSheet(
            preference = preference,
            options = options,
            onUpdate = { value ->
                showDialog = false
                onUpdate(value)
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

@Preview
@Composable
private fun SettingsSelectCardPreview() {
    KanapTheme {
        SettingsSelectCard(
            preference =
                PreferenceSelect(
                    nameStringResource = CoreR.string.settings_preferred_audio_language,
                    iconDrawableId = CoreR.drawable.ic_speaker,
                    backendPreference = Preference("", ""),
                    options = CoreR.array.languages,
                    optionValues = CoreR.array.languages_values,
                ),
            onUpdate = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSelectSheet(
    preference: PreferenceSelect,
    options: List<Pair<String?, String>>,
    onUpdate: (value: String?) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val searchable = options.size > SEARCHABLE_OPTIONS
    val sheetState = rememberExpandedSheetState()
    val scope = rememberCoroutineScope()
    val listState =
        rememberLazyListState(
            options.indexOfFirst { it.first == preference.value }.coerceAtLeast(0),
        )
    var query by rememberSaveable { mutableStateOf("") }
    val results = options.filter { it.second.contains(query.trim(), ignoreCase = true) }

    LaunchedEffect(query) { if (query.isNotEmpty()) listState.scrollToItem(0) }

    OptionsSheet(
        title = stringResource(preference.nameStringResource),
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        modifier = if (searchable) Modifier.fillMaxHeight() else Modifier,
    ) {
        if (searchable) {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                label = stringResource(CoreR.string.search),
                icon = painterResource(CoreR.drawable.ic_search),
                clearLabel = stringResource(CoreR.string.seerr_clear_search),
                clearIcon = painterResource(CoreR.drawable.ic_x),
                modifier = Modifier.padding(horizontal = Space.S16),
            )
            Text(
                text =
                    if (results.isEmpty()) stringResource(CoreR.string.no_search_results)
                    else pluralStringResource(CoreR.plurals.options, results.size, results.size),
                modifier =
                    Modifier.padding(horizontal = Space.S32, vertical = Space.S8).semantics {
                        liveRegion = LiveRegionMode.Polite
                    },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyColumn(
            modifier = Modifier.selectableGroup(),
            state = listState,
            contentPadding = PaddingValues(start = Space.S16, end = Space.S16, bottom = Space.S24),
            verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap),
        ) {
            itemsIndexed(results, key = { _, option -> option.first ?: "null" }) { index, option ->
                RadioRow(
                    title = option.second,
                    selected = option.first == preference.value,
                    onSelect = {
                        scope
                            .launch { sheetState.hide() }
                            .invokeOnCompletion { onUpdate(option.first) }
                    },
                    index = index,
                    count = results.size,
                )
            }
        }
    }
}

private const val SEARCHABLE_OPTIONS = 10

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun rememberExpandedSheetState() =
    rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
    )

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OptionsSheet(
    title: String,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberExpandedSheetState(),
    content: @Composable ColumnScope.() -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        Column(modifier = modifier.imePadding()) {
            Text(
                text = title,
                modifier =
                    Modifier.padding(start = Space.S32, end = Space.S32, bottom = Space.S12)
                        .semantics { heading() },
                style = MaterialTheme.typography.titleLargeEmphasized,
            )
            content()
        }
    }
}

@Preview
@Composable
private fun SettingsSelectSheetPreview() {
    KanapTheme {
        SettingsSelectSheet(
            preference =
                PreferenceSelect(
                    nameStringResource = CoreR.string.settings_preferred_audio_language,
                    iconDrawableId = CoreR.drawable.ic_speaker,
                    backendPreference = Preference("", ""),
                    options = CoreR.array.languages,
                    optionValues = CoreR.array.languages_values,
                ),
            options = listOf("a" to "Option A", "b" to "Option B", "c" to "Option C"),
            onUpdate = {},
            onDismissRequest = {},
        )
    }
}

@Composable
fun SettingsMultiSelectCard(
    preference: PreferenceMultiSelect,
    onUpdate: (value: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val optionValues = stringArrayResource(preference.optionValues)
    val optionNames = stringArrayResource(preference.options)
    val noneString = stringResource(CoreR.string.none)

    val options = remember(preference.nameStringResource) { optionValues.zip(optionNames) }

    val optionsMap = remember(options) { options.toMap() }

    var showDialog by remember { mutableStateOf(false) }

    PreferenceRow(
        preference,
        index,
        count,
        modifier,
        summary =
            preference.value
                .joinToString(", ") { key -> optionsMap[key].toString() }
                .ifEmpty { noneString },
    ) {
        showDialog = true
    }

    if (showDialog) {
        SettingsMultiSelectSheet(
            preference = preference,
            options = options,
            onUpdate = onUpdate,
            onDismissRequest = { showDialog = false },
        )
    }
}

@Preview
@Composable
private fun SettingsMultiSelectCardPreview() {
    KanapTheme {
        SettingsMultiSelectCard(
            preference =
                PreferenceMultiSelect(
                    nameStringResource = CoreR.string.pref_player_media_segments_skip_button_type,
                    iconDrawableId = CoreR.drawable.ic_speaker,
                    backendPreference = Preference("", setOf("INTRO", "OUTRO")),
                    options = CoreR.array.media_segments_type,
                    optionValues = CoreR.array.media_segments_type_values,
                ),
            onUpdate = {},
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsMultiSelectSheet(
    preference: PreferenceMultiSelect,
    options: List<Pair<String, String>>,
    onUpdate: (value: Set<String>) -> Unit,
    onDismissRequest: () -> Unit,
) {
    var selected by remember { mutableStateOf(preference.value) }

    OptionsSheet(
        title = stringResource(preference.nameStringResource),
        onDismissRequest = onDismissRequest,
    ) {
        FilterChips(
            labels = options.map { it.second },
            selected = options.indices.filterTo(mutableSetOf()) { options[it].first in selected },
            onToggle = { index ->
                val value = options[index].first
                selected = if (value in selected) selected - value else selected + value
                onUpdate(selected)
            },
            modifier = Modifier.padding(start = Space.S32, end = Space.S32, bottom = Space.S24),
        )
    }
}

@Preview
@Composable
private fun SettingsMultiSelectSheetPreview() {
    KanapTheme {
        SettingsMultiSelectSheet(
            preference =
                PreferenceMultiSelect(
                    nameStringResource = CoreR.string.pref_player_media_segments_skip_button_type,
                    backendPreference = Preference("", emptySet()),
                    options = CoreR.array.media_segments_type,
                    optionValues = CoreR.array.media_segments_type_values,
                ),
            options = listOf("a" to "Option A", "b" to "Option B", "c" to "Option C"),
            onUpdate = {},
            onDismissRequest = {},
        )
    }
}

@Composable
fun SettingsIntInputCard(
    preference: PreferenceIntInput,
    onUpdate: (value: Int) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    var showDialog by remember { mutableStateOf(false) }

    val prefix = preference.prefixRes?.let { stringResource(it) }

    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputCard(
        preference = preference,
        text = listOf(prefix, preference.value, suffix).fastFilterNotNull().joinToString(" "),
        onClick = { showDialog = true },
        modifier = modifier,
        index = index,
        count = count,
    )

    if (showDialog) {
        SettingsIntInputDialog(
            preference = preference,
            onUpdate = { value ->
                showDialog = false
                onUpdate(value)
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

@Composable
fun SettingsLongInputCard(
    preference: PreferenceLongInput,
    onUpdate: (value: Long) -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    var showDialog by remember { mutableStateOf(false) }

    val prefix = preference.prefixRes?.let { stringResource(it) }

    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputCard(
        preference = preference,
        text = listOf(prefix, preference.value, suffix).fastFilterNotNull().joinToString(" "),
        onClick = { showDialog = true },
        modifier = modifier,
        index = index,
        count = count,
    )

    if (showDialog) {
        SettingsLongInputDialog(
            preference = preference,
            onUpdate = { value ->
                showDialog = false
                onUpdate(value)
            },
            onDismissRequest = { showDialog = false },
        )
    }
}

@Composable
fun SettingsNumberInputCard(
    preference: PreferenceItem,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    PreferenceRow(preference, index, count, modifier, summary = text, onClick = onClick)
}

@Preview
@Composable
private fun SettingsIntInputCardPreview() {
    KanapTheme {
        SettingsIntInputCard(
            preference =
                PreferenceIntInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    backendPreference = PreferenceBackend("", 0),
                    suffixRes = CoreR.string.mb,
                    value = 25,
                ),
            onUpdate = {},
        )
    }
}

@Preview
@Composable
private fun SettingsLongInputCardPreview() {
    KanapTheme {
        SettingsLongInputCard(
            preference =
                PreferenceLongInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    backendPreference = PreferenceBackend("", 0L),
                    suffixRes = CoreR.string.mb,
                    value = 25,
                ),
            onUpdate = {},
        )
    }
}

@Composable
fun SettingsIntInputDialog(
    preference: PreferenceIntInput,
    onUpdate: (value: Int) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputDialog(
        preference = preference,
        initialValue = preference.value.toString(),
        onUpdate = { value -> value.toIntOrNull()?.let { value -> onUpdate(value) } },
        onDismissRequest = onDismissRequest,
        suffix = suffix,
    )
}

@Composable
fun SettingsLongInputDialog(
    preference: PreferenceLongInput,
    onUpdate: (value: Long) -> Unit,
    onDismissRequest: () -> Unit,
) {
    val suffix = preference.suffixRes?.let { stringResource(it) }

    SettingsNumberInputDialog(
        preference = preference,
        initialValue = preference.value.toString(),
        onUpdate = { value -> value.toLongOrNull()?.let { value -> onUpdate(value) } },
        onDismissRequest = onDismissRequest,
        suffix = suffix,
    )
}

@Composable
fun SettingsNumberInputDialog(
    preference: PreferenceItem,
    initialValue: String,
    onUpdate: (String) -> Unit,
    onDismissRequest: () -> Unit,
    suffix: String? = null,
) {
    var textFieldValue by remember {
        mutableStateOf(
            TextFieldValue(text = initialValue, selection = TextRange(initialValue.length)),
        )
    }

    val focusRequester = remember { FocusRequester() }

    // Only digits pattern
    val pattern = remember { Regex("^\\d+\$") }

    LaunchedEffect(true) { focusRequester.requestFocus() }

    BaseDialog(
        title = stringResource(preference.nameStringResource),
        onDismiss = onDismissRequest,
        negativeButton = {
            TextButton(onClick = onDismissRequest) {
                Text(text = stringResource(CoreR.string.cancel))
            }
        },
        positiveButton = {
            TextButton(onClick = { onUpdate(textFieldValue.text) }) {
                Text(text = stringResource(CoreR.string.save))
            }
        },
    ) { contentPadding ->
        Column(modifier = Modifier.padding(contentPadding)) {
            preference.descriptionStringRes?.let {
                Text(
                    text = stringResource(it),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(Space.S16))
            }
            TextField(
                value = textFieldValue,
                onValueChange = {
                    if (it.text.isEmpty() || it.text.matches(pattern)) {
                        textFieldValue = it
                    }
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                suffix = { suffix?.let { Text(text = it) } },
                keyboardOptions =
                    KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { onUpdate(textFieldValue.text) }),
                singleLine = true,
                shape = TextFieldDefaults.roundedShape,
                colors = TextFieldDefaults.tonalColors(),
            )
        }
    }
}

@Preview
@Composable
private fun SettingsNumberInputDialogPreview() {
    KanapTheme {
        SettingsNumberInputDialog(
            preference =
                PreferenceIntInput(
                    nameStringResource = CoreR.string.settings_cache_size,
                    descriptionStringRes = CoreR.string.settings_cache_size_message,
                    backendPreference = PreferenceBackend("", 0),
                    suffixRes = CoreR.string.mb,
                ),
            initialValue = "20",
            onUpdate = {},
            onDismissRequest = {},
        )
    }
}

@Composable
fun SettingsAppLanguageCard(
    preference: PreferenceItem,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    val currentValue = remember { configuration.locales.get(0).displayName }

    PreferenceRow(preference, index, count, modifier, summary = currentValue) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.startActivity(
                Intent(
                    Settings.ACTION_APP_LOCALE_SETTINGS,
                    "package:${context.packageName}".toUri(),
                ),
            )
        }
    }
}

@Composable
fun SettingsPermissionCard(
    preference: PreferencePermission,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val context = LocalContext.current
    var isGranted by remember {
        mutableStateOf(isPermissionGranted(context, preference.permission))
    }

    // Refresh the status when returning to the screen, e.g. after visiting the system settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isGranted = isPermissionGranted(context, preference.permission)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val launcher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            isGranted = granted
            if (!granted) {
                val activity = context as? Activity
                if (
                    activity != null &&
                        !shouldShowPermissionRationale(activity, preference.permission)
                ) {
                    // The system dialog is suppressed ("don't ask again").
                    openAppSettings(context)
                }
            }
        }

    PreferenceRow(
        preference,
        index,
        count,
        modifier,
        trailing = {
            Icon(
                painter =
                    painterResource(
                        if (isGranted) {
                            CoreR.drawable.ic_check
                        } else {
                            CoreR.drawable.ic_x
                        },
                    ),
                contentDescription =
                    stringResource(
                        if (isGranted) {
                            CoreR.string.permission_status_granted
                        } else {
                            CoreR.string.permission_status_denied
                        },
                    ),
                tint =
                    if (isGranted) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.error
                    },
            )
        },
    ) {
        if (!isGranted) {
            launcher.launch(preference.permission.id)
        }
    }
}

@Preview
@Composable
private fun SettingsPermissionCardPreview() {
    KanapTheme {
        SettingsPermissionCard(
            preference = PreferencePermission(permission = PermissionDefinitions.localNetwork),
        )
    }
}

@Composable
fun SettingsFileEditCard(
    preference: PreferenceFileEdit,
    modifier: Modifier = Modifier,
    index: Int = 0,
    count: Int = 1,
) {
    val fileName = preference.filePath.split("/").last()

    PreferenceRow(
        preference,
        index,
        count,
        modifier,
        title = stringResource(preference.nameStringResource, fileName),
    ) {
        preference.onClick(preference)
    }
}

@Preview
@Composable
private fun SettingsFileEditCardPreview() {
    KanapTheme {
        SettingsFileEditCard(
            preference =
                PreferenceFileEdit(
                    nameStringResource = CoreR.string.settings_category_player,
                    filePath = "",
                ),
        )
    }
}

@Preview
@Composable
private fun SettingsFileEditCardDescriptionPreview() {
    KanapTheme {
        SettingsFileEditCard(
            preference =
                PreferenceFileEdit(
                    nameStringResource = CoreR.string.settings_category_player,
                    descriptionStringRes = CoreR.string.settings_category_player,
                    filePath = "",
                ),
        )
    }
}

@Preview
@Composable
private fun SettingsFileEditCardIconPreview() {
    KanapTheme {
        SettingsFileEditCard(
            preference =
                PreferenceFileEdit(
                    nameStringResource = CoreR.string.settings_category_player,
                    iconDrawableId = CoreR.drawable.ic_play,
                    filePath = "",
                ),
        )
    }
}
