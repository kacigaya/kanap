package app.kanap.tv.ui.settings

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DividerDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusState
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastForEachIndexed
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.SurfaceDefaults
import androidx.tv.material3.Switch
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.Preference as PreferenceBackend
import app.kanap.data.Preference
import app.kanap.data.model.PermissionDefinitions
import app.kanap.tv.ui.components.DecorativeIcon
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.tv.ui.components.focusBorder
import app.kanap.tv.ui.components.surfaceColors
import app.kanap.util.isPermissionGranted
import app.kanap.util.openAppSettings
import app.kanap.util.shouldShowPermissionRationale
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.PreferenceItem
import app.kanap.viewmodel.settings.PreferenceMultiSelect
import app.kanap.viewmodel.settings.PreferencePermission
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kanap.viewmodel.settings.PreferenceSwitch
import app.kit.theme.Space

@Composable
fun SettingsGroupCard(
    group: PreferenceGroup,
    onUpdate: (PreferenceItem) -> Unit,
    onFocusChange: (FocusState, PreferenceItem) -> Unit = { _, _ -> },
) {
    Column {
        group.nameStringResource?.let {
            Text(
                text = stringResource(it),
                modifier = Modifier.padding(start = Space.S16),
                style = MaterialTheme.typography.titleSmall,
            )
            Spacer(Modifier.height(Space.S8))
        }
        Surface(
            shape = MaterialTheme.shapes.medium,
            colors = SurfaceDefaults.colors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                group.preferences.fastForEachIndexed { index, preference ->
                    val modifier =
                        Modifier.fillMaxWidth().onFocusChanged { onFocusChange(it, preference) }
                    when (preference) {
                        is PreferenceCategory ->
                            SettingsCategoryCard(preference = preference, modifier = modifier)
                        is PreferenceSwitch ->
                            SettingsSwitchCard(
                                preference = preference,
                                onClick = { onUpdate(preference.copy(value = !preference.value)) },
                                modifier = modifier,
                            )
                        is PreferenceSelect ->
                            SettingsSelectCard(preference = preference, modifier = modifier)
                        is PreferenceMultiSelect ->
                            SettingsMultiSelectCard(preference = preference, modifier = modifier)
                        is PreferencePermission ->
                            SettingsPermissionCard(preference = preference, modifier = modifier)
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
            onUpdate = {},
        )
    }
}

@Composable
internal fun SettingsCardSurface(
    onClick: () -> Unit,
    enabled: Boolean,
    modifier: Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    content: @Composable RowScope.() -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(10.dp)),
        colors = surfaceColors(MaterialTheme.colorScheme.surface),
        border = focusBorder(RoundedCornerShape(10.dp)),
        scale = ClickableSurfaceScale.None,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(Space.S24),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = horizontalArrangement,
            content = content,
        )
    }
}

@Composable
private fun RowScope.SettingsCardText(preference: PreferenceItem) {
    Column(modifier = Modifier.weight(1f)) {
        Text(
            text = stringResource(id = preference.nameStringResource),
            style = MaterialTheme.typography.titleMedium,
        )
        preference.descriptionStringRes?.let {
            Spacer(modifier = Modifier.height(Space.S4))
            Text(text = stringResource(id = it), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun SettingsCategoryCard(preference: PreferenceCategory, modifier: Modifier = Modifier) {
    SettingsCardSurface(
        onClick = { preference.onClick(preference) },
        enabled = preference.enabled,
        modifier = modifier,
    ) {
        preference.iconDrawableId?.let { DecorativeIcon(it) }
            ?: Spacer(modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(24.dp))
        SettingsCardText(preference)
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
    SettingsCardSurface(
        onClick = onClick,
        enabled = preference.enabled,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        preference.iconDrawableId?.let {
            DecorativeIcon(it)
            Spacer(modifier = Modifier.width(16.dp))
        }
        SettingsCardText(preference)

        Switch(checked = preference.value, onCheckedChange = null)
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
fun SettingsPermissionCard(
    preference: PreferencePermission,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var isGranted by remember {
        mutableStateOf(isPermissionGranted(context, preference.permission))
    }

    // Refresh the status when returning to the screen, e.g. after visiting the system settings.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        isGranted = isPermissionGranted(context, preference.permission)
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

    SettingsCardSurface(
        onClick = {
            if (!isGranted) {
                launcher.launch(preference.permission.id)
            }
        },
        enabled = preference.enabled,
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        DecorativeIcon(preference.iconDrawableId)
        Spacer(modifier = Modifier.width(16.dp))
        SettingsCardText(preference)
        Icon(
            painter =
                painterResource(
                    if (isGranted) CoreR.drawable.ic_check else CoreR.drawable.ic_x,
                ),
            contentDescription =
                stringResource(
                    if (isGranted) CoreR.string.permission_status_granted
                    else CoreR.string.permission_status_denied,
                ),
            tint =
                if (isGranted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.error,
        )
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
