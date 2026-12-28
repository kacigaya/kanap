package app.kanap.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kit.theme.Space
import app.kit.ui.FilterChips
import app.kit.ui.RadioRow
import app.kit.ui.SearchField
import kotlinx.coroutines.launch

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
