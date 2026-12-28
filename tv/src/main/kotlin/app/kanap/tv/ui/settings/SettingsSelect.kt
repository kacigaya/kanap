package app.kanap.tv.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.Checkbox
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kit.theme.Space

@Composable
fun SettingsSelectCard(
    preference: PreferenceSelect,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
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

    Surface(
        onClick = onClick,
        enabled = preference.enabled,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder =
                    Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(10.dp)),
            ),
        scale = ClickableSurfaceScale.None,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Space.S24),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (preference.iconDrawableId != null) {
                Icon(
                    painter = painterResource(id = preference.iconDrawableId!!),
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(24.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = preference.nameStringResource),
                    style = MaterialTheme.typography.titleMedium,
                )

                Spacer(modifier = Modifier.height(Space.S4))
                Text(
                    text = optionsMap.getOrDefault(preference.value, notSetString),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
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
            onClick = {},
        )
    }
}

@Composable
fun SettingsSelectDetailsCard(
    preference: PreferenceSelect,
    onUpdate: (value: String?) -> Unit,
    modifier: Modifier = Modifier,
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

    Surface(modifier = modifier) {
        Column(
            modifier =
                Modifier.padding(
                    horizontal = Space.S24,
                    vertical = Space.S16,
                ),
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
                verticalArrangement =
                    Arrangement.spacedBy(
                        Space.S16 - Space.S4,
                    ),
                contentPadding = PaddingValues(vertical = Space.S4),
            ) {
                items(items = options, key = { it.first ?: "null" }) { option ->
                    SettingsSelectDetailsCardItem(
                        option = option,
                        isSelected = option.first == preference.value,
                        onSelect = onUpdate,
                        isEnabled = preference.enabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSelectDetailsCardItem(
    option: Pair<String?, String>,
    isSelected: Boolean,
    onSelect: (String?) -> Unit,
    isEnabled: Boolean = true,
) {
    Surface(
        onClick = { onSelect(option.first) },
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder =
                    Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(10.dp)),
            ),
        scale = ClickableSurfaceScale.None,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(Space.S4),
        ) {
            RadioButton(selected = isSelected, onClick = null, enabled = isEnabled)
            Spacer(modifier = Modifier.width(Space.S16))
            Text(text = option.second, style = MaterialTheme.typography.bodyLarge)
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
fun SettingsMultiSelectCard(
    preference: PreferenceMultiSelect,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val optionValues = stringArrayResource(preference.optionValues)
    val optionNames = stringArrayResource(preference.options)
    val noneString = stringResource(CoreR.string.none)

    val options =
        remember(preference.nameStringResource) {
            val options = mutableListOf<Pair<String?, String>>()

            options.addAll(optionValues.zip(optionNames))

            options
        }

    val optionsMap = remember(options) { options.toMap() }

    Surface(
        onClick = onClick,
        enabled = preference.enabled,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                disabledContainerColor = MaterialTheme.colorScheme.surface,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder =
                    Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(10.dp)),
            ),
        scale = ClickableSurfaceScale.None,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Space.S24),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (preference.iconDrawableId != null) {
                Icon(
                    painter = painterResource(id = preference.iconDrawableId!!),
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(24.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = preference.nameStringResource),
                    style = MaterialTheme.typography.titleMedium,
                )

                Spacer(modifier = Modifier.height(Space.S4))
                Text(
                    text =
                        preference.value
                            .joinToString(", ") { key -> optionsMap[key].toString() }
                            .ifEmpty { noneString },
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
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
            onClick = {},
        )
    }
}

@Composable
fun SettingsMultiSelectDetailsCard(
    preference: PreferenceMultiSelect,
    onUpdate: (value: Set<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val optionValues = stringArrayResource(preference.optionValues)
    val optionNames = stringArrayResource(preference.options)

    val options = remember(preference.nameStringResource) { optionValues.zip(optionNames) }

    var selectedOptions by remember { mutableStateOf(preference.value) }

    Surface(modifier = modifier) {
        Column(
            modifier =
                Modifier.padding(
                    horizontal = Space.S24,
                    vertical = Space.S16,
                ),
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
                verticalArrangement =
                    Arrangement.spacedBy(
                        Space.S16 - Space.S4,
                    ),
                contentPadding = PaddingValues(vertical = Space.S4),
            ) {
                items(items = options, key = { it.first }) { option ->
                    SettingsMultiSelectDetailsCardItem(
                        option = option,
                        checked = selectedOptions.contains(option.first),
                        onCheckedChange = { key ->
                            selectedOptions =
                                if (selectedOptions.contains(key)) {
                                    selectedOptions - setOfNotNull(key)
                                } else {
                                    selectedOptions + listOfNotNull(key)
                                }

                            onUpdate(selectedOptions)
                        },
                        isEnabled = preference.enabled,
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsMultiSelectDetailsCardItem(
    option: Pair<String?, String>,
    checked: Boolean,
    onCheckedChange: (String?) -> Unit,
    isEnabled: Boolean = true,
) {
    Surface(
        onClick = { onCheckedChange(option.first) },
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder =
                    Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(10.dp)),
            ),
        scale = ClickableSurfaceScale.None,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(Space.S4),
        ) {
            Checkbox(
                checked = checked,
                onCheckedChange = { _ -> onCheckedChange(option.first) },
                enabled = isEnabled,
            )
            Spacer(modifier = Modifier.width(Space.S16))
            Text(text = option.second, style = MaterialTheme.typography.bodyLarge)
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
