package app.kanap.tv.ui

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.tv.material3.Border
import androidx.tv.material3.Checkbox
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.RadioButton
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.PermissionDefinitions
import app.kanap.data.Preference as PreferenceBackend
import app.kanap.data.Preference
import app.kanap.util.isPermissionGranted
import app.kanap.util.openAppSettings
import app.kanap.util.shouldShowPermissionRationale
import app.kanap.viewmodel.PreferenceCategory
import app.kanap.viewmodel.PreferenceGroup
import app.kanap.viewmodel.PreferenceItem
import app.kanap.viewmodel.PreferenceMultiSelect
import app.kanap.viewmodel.PreferencePermission
import app.kanap.viewmodel.PreferenceSelect
import app.kanap.viewmodel.PreferenceSwitch
import app.kanap.viewmodel.SettingsAction
import app.kit.theme.Space

@Composable
fun SettingsGroupCard(
    group: PreferenceGroup,
    onAction: (SettingsAction) -> Unit,
    modifier: Modifier = Modifier,
    onFocusChange: (FocusState, PreferenceItem) -> Unit = { _, _ -> },
) {
    Column {
        group.nameStringResource?.let {
            Text(
                text = stringResource(it),
                modifier = Modifier.padding(start = Space.S16),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(modifier.height(Space.S8))
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = modifier.fillMaxWidth(),
        ) {
            Column {
                group.preferences.fastForEachIndexed { index, preference ->
                    when (preference) {
                        is PreferenceCategory ->
                            SettingsCategoryCard(
                                preference = preference,
                                modifier =
                                    Modifier.fillMaxWidth().onFocusChanged {
                                        onFocusChange(it, preference)
                                    },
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
                                },
                                modifier =
                                    Modifier.fillMaxWidth().onFocusChanged {
                                        onFocusChange(it, preference)
                                    },
                            )
                        is PreferenceSelect ->
                            SettingsSelectCard(
                                preference = preference,
                                onClick = {},
                                modifier =
                                    Modifier.fillMaxWidth().onFocusChanged {
                                        onFocusChange(it, preference)
                                    },
                            )
                        is PreferenceMultiSelect ->
                            SettingsMultiSelectCard(
                                preference = preference,
                                onClick = {},
                                modifier =
                                    Modifier.fillMaxWidth().onFocusChanged {
                                        onFocusChange(it, preference)
                                    },
                            )
                        is PreferencePermission ->
                            SettingsPermissionCard(
                                preference = preference,
                                modifier =
                                    Modifier.fillMaxWidth().onFocusChanged {
                                        onFocusChange(it, preference)
                                    },
                            )
                    }
                    if (index < group.preferences.lastIndex) {
                        HorizontalDivider(color = DividerDefaults.color.copy(alpha = 0.2f))
                    }
                }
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
                                backendPreference = PreferenceBackend("", false),
                            ),
                            PreferenceSelect(
                                nameStringResource = CoreR.string.pref_player_mpv_hwdec,
                                dependencies = listOf(PreferenceBackend("", false)),
                                backendPreference = PreferenceBackend("", ""),
                                options = CoreR.array.mpv_hwdec,
                                optionValues = CoreR.array.mpv_hwdec,
                            ),
                            PreferenceSelect(
                                nameStringResource = CoreR.string.pref_player_mpv_vo,
                                dependencies = listOf(PreferenceBackend("", false)),
                                backendPreference = PreferenceBackend("", ""),
                                options = CoreR.array.mpv_vos,
                                optionValues = CoreR.array.mpv_vos,
                            ),
                            PreferenceSelect(
                                nameStringResource = CoreR.string.pref_player_mpv_ao,
                                dependencies = listOf(PreferenceBackend("", false)),
                                backendPreference = PreferenceBackend("", ""),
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
fun SettingsCategoryCard(preference: PreferenceCategory, modifier: Modifier = Modifier) {
    Surface(
        onClick = { preference.onClick(preference) },
        enabled = preference.enabled,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
                focusedContainerColor = MaterialTheme.colorScheme.surface,
            ),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder =
                    Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(10.dp)),
            ),
        scale = ClickableSurfaceScale.None,
        modifier = modifier,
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
            } else {
                Spacer(modifier = Modifier.size(24.dp))
            }

            Spacer(modifier = Modifier.width(24.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = preference.nameStringResource),
                    style = MaterialTheme.typography.titleMedium,
                )
                preference.descriptionStringRes?.let {
                    Spacer(modifier = Modifier.height(Space.S4))
                    Text(
                        text = stringResource(id = it),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
        }
    }
}

@Preview
@Composable
private fun SettingsCategoryCardPreview() {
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
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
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
            horizontalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            if (preference.iconDrawableId != null) {
                Icon(
                    painter = painterResource(id = preference.iconDrawableId!!),
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = preference.nameStringResource),
                    style = MaterialTheme.typography.titleMedium,
                )
                preference.descriptionStringRes?.let {
                    Spacer(modifier = Modifier.height(Space.S4))
                    Text(
                        text = stringResource(id = it),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            Switch(checked = preference.value, onCheckedChange = null)
        }
    }
}

@Preview
@Composable
private fun SettingsSwitchCardPreview() {
    KanapTheme {
        SettingsSwitchCard(
            preference =
                PreferenceSwitch(
                    nameStringResource = CoreR.string.settings_use_cache_title,
                    iconDrawableId = null,
                    backendPreference = Preference("", false),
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
                    iconDrawableId = null,
                    enabled = false,
                    backendPreference = Preference("", false),
                ),
            onClick = {},
        )
    }
}

@Preview
@Composable
private fun SettingsSwitchCardDescriptionPreview() {
    KanapTheme {
        SettingsSwitchCard(
            preference =
                PreferenceSwitch(
                    nameStringResource = CoreR.string.settings_use_cache_title,
                    descriptionStringRes = CoreR.string.settings_use_cache_summary,
                    iconDrawableId = null,
                    backendPreference = Preference("", false),
                ),
            onClick = {},
        )
    }
}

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

@Composable
fun SettingsPermissionCard(
    preference: PreferencePermission,
    modifier: Modifier = Modifier,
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

    Surface(
        onClick = {
            if (!isGranted) {
                launcher.launch(preference.permission.id)
            }
        },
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
            horizontalArrangement = Arrangement.spacedBy(Space.S8),
        ) {
            Icon(
                painter = painterResource(id = preference.iconDrawableId),
                contentDescription = null,
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(id = preference.nameStringResource),
                    style = MaterialTheme.typography.titleMedium,
                )
                preference.descriptionStringRes?.let {
                    Spacer(modifier = Modifier.height(Space.S4))
                    Text(
                        text = stringResource(id = it),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }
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
