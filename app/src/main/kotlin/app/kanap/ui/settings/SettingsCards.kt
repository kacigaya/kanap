package app.kanap.ui.settings

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.util.fastForEachIndexed
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.data.model.PermissionDefinitions
import app.kanap.ui.theme.KanapTheme
import app.kanap.util.isPermissionGranted
import app.kanap.util.openAppSettings
import app.kanap.util.shouldShowPermissionRationale
import app.kanap.viewmodel.settings.PreferenceAppLanguage
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceFileEdit
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.PreferenceIntInput
import app.kanap.viewmodel.settings.PreferenceItem
import app.kanap.viewmodel.settings.PreferenceLongInput
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferencePermission
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kanap.viewmodel.settings.PreferenceSwitch
import app.kanap.viewmodel.settings.SettingsAction
import app.kit.theme.ThemeMode
import app.kit.ui.SettingsGroup
import app.kit.ui.SettingsRow
import app.kit.ui.ThemePicker

@Composable
fun SettingsGroupCard(group: PreferenceGroup, onAction: (SettingsAction) -> Unit) {
    val count = group.preferences.size
    val update = { preference: PreferenceItem -> onAction(SettingsAction.OnUpdate(preference)) }
    SettingsGroup(title = group.nameStringResource?.let { stringResource(it) }) {
        group.preferences.fastForEachIndexed { index, preference ->
            when (preference) {
                is PreferenceCategory -> SettingsCategoryCard(preference, index, count)
                is PreferenceSwitch ->
                    SettingsSwitchCard(
                        preference = preference,
                        onClick = {
                            update(preference.copy(value = !preference.value))
                            preference.onClick(preference)
                        },
                        index = index,
                        count = count,
                    )
                is PreferenceSelect -> {
                    val onUpdate = { value: String? ->
                        update(preference.copy(value = value))
                        preference.onUpdate(value)
                    }
                    if (preference.nameStringResource == CoreR.string.theme) {
                        SettingsThemeCard(preference, onUpdate, index, count)
                    } else {
                        SettingsSelectCard(preference, onUpdate, index, count)
                    }
                }
                is PreferenceMultiSelect ->
                    SettingsMultiSelectCard(
                        preference = preference,
                        onUpdate = { update(preference.copy(value = it)) },
                        index = index,
                        count = count,
                    )
                is PreferenceIntInput ->
                    SettingsNumberInputCard(
                        preference = preference,
                        value = preference.value,
                        suffixRes = preference.suffixRes,
                        parse = { it.toIntOrNull() },
                        onUpdate = { update(preference.copy(value = it)) },
                        index = index,
                        count = count,
                    )
                is PreferenceLongInput ->
                    SettingsNumberInputCard(
                        preference = preference,
                        value = preference.value,
                        suffixRes = preference.suffixRes,
                        parse = { it.toLongOrNull() },
                        onUpdate = { update(preference.copy(value = it)) },
                        index = index,
                        count = count,
                    )
                is PreferenceAppLanguage -> SettingsAppLanguageCard(preference, index, count)
                is PreferencePermission -> SettingsPermissionCard(preference, index, count)
                is PreferenceFileEdit -> SettingsFileEditCard(preference, index, count)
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
internal fun PreferenceRow(
    preference: PreferenceItem,
    index: Int,
    count: Int,
    title: String = stringResource(preference.nameStringResource),
    summary: String? = preference.descriptionStringRes?.let { stringResource(it) },
    trailing: (@Composable () -> Unit)? = null,
    checked: Boolean? = null,
    onClick: () -> Unit,
) {
    SettingsRow(
        title = title,
        modifier = Modifier.fillMaxWidth(),
        summary = summary,
        icon = preference.iconDrawableId?.let { painterResource(it) },
        index = index,
        count = count,
        enabled = preference.enabled,
        trailing = trailing,
        checked = checked == true,
        onCheckedChange = if (checked == null) null else ({ onClick() }),
        onClick = onClick,
    )
}

@Composable
fun SettingsCategoryCard(preference: PreferenceCategory, index: Int = 0, count: Int = 1) {
    PreferenceRow(preference, index, count) { preference.onClick(preference) }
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
    index: Int = 0,
    count: Int = 1,
) {
    PreferenceRow(
        preference,
        index,
        count,
        checked = preference.enabled && preference.value,
        onClick = onClick,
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
fun SettingsAppLanguageCard(preference: PreferenceItem, index: Int = 0, count: Int = 1) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current

    val currentValue = remember { configuration.locales.get(0).displayName }

    PreferenceRow(preference, index, count, summary = currentValue) {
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
fun SettingsPermissionCard(preference: PreferencePermission, index: Int = 0, count: Int = 1) {
    val context = LocalContext.current
    var isGranted by remember {
        mutableStateOf(isPermissionGranted(context, preference.permission))
    }

    // Refresh the status when returning to the screen, e.g. after visiting the system settings.
    LifecycleResumeEffect(Unit) {
        isGranted = isPermissionGranted(context, preference.permission)
        onPauseOrDispose {}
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
fun SettingsFileEditCard(preference: PreferenceFileEdit, index: Int = 0, count: Int = 1) {
    val fileName = preference.filePath.split("/").last()

    PreferenceRow(
        preference,
        index,
        count,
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
