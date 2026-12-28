package app.kanap.tv.ui.settings

import androidx.annotation.ArrayRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Checkbox
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.tv.ui.components.DecorativeIcon
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.tv.ui.components.OptionItem
import app.kanap.viewmodel.settings.PreferenceItem
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kit.theme.Space

@Composable
fun SettingsSelectCard(preference: PreferenceSelect, modifier: Modifier = Modifier) {
    val options = rememberOptions(preference.optionValues, preference.options)

    SettingsValueCard(
        preference = preference,
        valueText = options.toMap()[preference.value] ?: stringResource(CoreR.string.not_set),
        modifier = modifier,
    )
}

@Composable
private fun rememberOptions(
    @ArrayRes values: Int,
    @ArrayRes names: Int,
): List<Pair<String, String>> {
    val optionValues = stringArrayResource(values)
    val optionNames = stringArrayResource(names)
    return remember(values, names) { optionValues.zip(optionNames) }
}

@Composable
private fun SettingsValueCard(preference: PreferenceItem, valueText: String, modifier: Modifier) {
    SettingsCardSurface(onClick = {}, enabled = preference.enabled, modifier = modifier) {
        preference.iconDrawableId?.let {
            DecorativeIcon(it)
            Spacer(modifier = Modifier.width(24.dp))
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(id = preference.nameStringResource),
                style = MaterialTheme.typography.titleMedium,
            )

            Spacer(modifier = Modifier.height(Space.S4))
            Text(text = valueText, style = MaterialTheme.typography.labelMedium)
        }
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
        )
    }
}

@Composable
fun SettingsSelectDetailsCard(
    preference: PreferenceSelect,
    onUpdate: (value: String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val notSetString = stringResource(CoreR.string.not_set)
    val namedOptions = rememberOptions(preference.optionValues, preference.options)
    val options =
        buildList<Pair<String?, String>> {
            if (preference.optionsIncludeNull) add(null to notSetString)
            addAll(namedOptions)
        }

    SettingsDetailsCard(preference = preference, modifier = modifier) {
        items(items = options, key = { it.first ?: "null" }) { option ->
            OptionItem(
                text = option.second,
                onClick = { onUpdate(option.first) },
                control = {
                    RadioButton(
                        selected = option.first == preference.value,
                        onClick = null,
                        enabled = preference.enabled,
                    )
                },
            )
        }
    }
}

@Composable
private fun SettingsDetailsCard(
    preference: PreferenceItem,
    modifier: Modifier,
    content: LazyListScope.() -> Unit,
) {
    Surface(modifier = modifier) {
        Column(
            modifier = Modifier.padding(horizontal = Space.S24, vertical = Space.S16),
        ) {
            Text(
                text = stringResource(id = preference.nameStringResource),
                style = MaterialTheme.typography.headlineMedium,
            )
            preference.descriptionStringRes?.let {
                Spacer(modifier = Modifier.height(Space.S8))
                Text(text = stringResource(id = it), style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(modifier = Modifier.height(Space.S24))
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(Space.S16 - Space.S4),
                contentPadding = PaddingValues(vertical = Space.S4),
                content = content,
            )
        }
    }
}

@Preview
@Composable
private fun SettingsSelectDetailsCardPreview() {
    KanapTheme {
        SettingsSelectDetailsCard(
            preference =
                PreferenceSelect(
                    nameStringResource = CoreR.string.settings_preferred_audio_language,
                    backendPreference = Preference("", ""),
                    options = CoreR.array.languages,
                    optionValues = CoreR.array.languages_values,
                ),
            onUpdate = {},
        )
    }
}

@Composable
fun SettingsMultiSelectCard(preference: PreferenceMultiSelect, modifier: Modifier = Modifier) {
    val options = rememberOptions(preference.optionValues, preference.options).toMap()
    val noneString = stringResource(CoreR.string.none)

    SettingsValueCard(
        preference = preference,
        valueText = preference.value.joinToString { options[it].toString() }.ifEmpty { noneString },
        modifier = modifier,
    )
}

@Preview
@Composable
private fun SettingsMultiSelectCardPreview() {
    KanapTheme {
        SettingsMultiSelectCard(
            preference =
                PreferenceMultiSelect(
                    nameStringResource = CoreR.string.settings_preferred_audio_language,
                    iconDrawableId = CoreR.drawable.ic_speaker,
                    backendPreference = Preference("", emptySet()),
                    options = CoreR.array.languages,
                    optionValues = CoreR.array.languages_values,
                ),
        )
    }
}

@Composable
fun SettingsMultiSelectDetailsCard(
    preference: PreferenceMultiSelect,
    onUpdate: (value: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val options = rememberOptions(preference.optionValues, preference.options)

    var selectedOptions by remember { mutableStateOf(preference.value) }

    SettingsDetailsCard(preference = preference, modifier = modifier) {
        items(items = options, key = { it.first }) { (key, name) ->
            val onToggle = {
                selectedOptions =
                    if (key in selectedOptions) selectedOptions - key else selectedOptions + key
                onUpdate(selectedOptions)
            }
            OptionItem(
                text = name,
                onClick = onToggle,
                control = {
                    Checkbox(
                        checked = key in selectedOptions,
                        onCheckedChange = { onToggle() },
                        enabled = preference.enabled,
                    )
                },
            )
        }
    }
}

@Preview
@Composable
private fun SettingsMultiSelectDetailsCardPreview() {
    KanapTheme {
        SettingsMultiSelectDetailsCard(
            preference =
                PreferenceMultiSelect(
                    nameStringResource = CoreR.string.pref_player_mpv_hwdec,
                    backendPreference = Preference("", emptySet()),
                    options = CoreR.array.mpv_hwdec,
                    optionValues = CoreR.array.mpv_hwdec,
                ),
            onUpdate = {},
        )
    }
}
