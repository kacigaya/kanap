package app.kanap.viewmodel.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.kanap.data.Preference as PreferenceBackend
import app.kanap.data.model.Permission

interface PreferenceItem {
    val nameStringResource: Int
    val descriptionStringRes: Int?
        get() = null

    val iconDrawableId: Int?
        get() = null

    val enabled: Boolean
        get() = true

    val dependencies: List<PreferenceBackend<Boolean>>
        get() = emptyList()

    val supportedDeviceTypes: List<DeviceType>
        get() = DeviceType.entries

    val minSdk: Int?
        get() = null
}

data class PreferenceGroup(
    @param:StringRes val nameStringResource: Int? = null,
    val preferences: List<PreferenceItem>,
)

data class PreferenceCategory(
    @param:StringRes override val nameStringResource: Int,
    @param:StringRes override val descriptionStringRes: Int? = null,
    @param:DrawableRes override val iconDrawableId: Int? = null,
    override val supportedDeviceTypes: List<DeviceType> = DeviceType.entries,
    val onClick: (PreferenceItem) -> Unit = {},
    val nestedPreferenceGroups: List<PreferenceGroup> = emptyList(),
) : PreferenceItem

data class PreferenceSwitch(
    @param:StringRes override val nameStringResource: Int,
    @param:StringRes override val descriptionStringRes: Int? = null,
    @param:DrawableRes override val iconDrawableId: Int? = null,
    override val enabled: Boolean = true,
    override val dependencies: List<PreferenceBackend<Boolean>> = emptyList(),
    override val supportedDeviceTypes: List<DeviceType> = DeviceType.entries,
    val onClick: (PreferenceSwitch) -> Unit = {},
    val backendPreference: PreferenceBackend<Boolean>,
    val value: Boolean = false,
) : PreferenceItem

data class PreferenceSelect(
    @param:StringRes override val nameStringResource: Int,
    @param:StringRes override val descriptionStringRes: Int? = null,
    @param:DrawableRes override val iconDrawableId: Int? = null,
    override val enabled: Boolean = true,
    override val dependencies: List<PreferenceBackend<Boolean>> = emptyList(),
    override val supportedDeviceTypes: List<DeviceType> = DeviceType.entries,
    val onUpdate: (String?) -> Unit = {},
    val backendPreference: PreferenceBackend<String?>,
    val options: Int,
    val optionValues: Int,
    val optionsIncludeNull: Boolean = false,
    val value: String? = null,
) : PreferenceItem

data class PreferenceMultiSelect(
    @param:StringRes override val nameStringResource: Int,
    @param:DrawableRes override val iconDrawableId: Int? = null,
    override val enabled: Boolean = true,
    override val dependencies: List<PreferenceBackend<Boolean>> = emptyList(),
    val backendPreference:
        PreferenceBackend<Set<String>>, // Backend preference stores a Set<String>
    val options: Int, // Resource ID for the array of entry strings
    val optionValues: Int, // Resource ID for the array of entry values
    val value: Set<String> = emptySet(), // The current value is a Set of strings
) : PreferenceItem

data class PreferenceIntInput(
    @param:StringRes override val nameStringResource: Int,
    @param:StringRes override val descriptionStringRes: Int? = null,
    override val enabled: Boolean = true,
    override val dependencies: List<PreferenceBackend<Boolean>> = emptyList(),
    val backendPreference: PreferenceBackend<Int>,
    @param:StringRes val suffixRes: Int? = null,
    val value: Int = -1,
) : PreferenceItem

data class PreferenceLongInput(
    @param:StringRes override val nameStringResource: Int,
    override val enabled: Boolean = true,
    override val dependencies: List<PreferenceBackend<Boolean>> = emptyList(),
    val backendPreference: PreferenceBackend<Long>,
    @param:StringRes val suffixRes: Int? = null,
    val value: Long = -1L,
) : PreferenceItem

data class PreferenceAppLanguage(
    @param:StringRes override val nameStringResource: Int,
    @param:DrawableRes override val iconDrawableId: Int? = null,
    override val enabled: Boolean = true,
) : PreferenceItem

/** A [Permission] presented as a row in the settings Permissions category. */
data class PreferencePermission(val permission: Permission) : PreferenceItem {
    override val nameStringResource: Int
        get() = permission.nameStringResource

    override val descriptionStringRes: Int?
        get() = permission.descriptionStringRes

    override val iconDrawableId: Int
        get() = permission.iconDrawableId

    override val minSdk: Int
        get() = permission.minSdk
}

data class PreferenceFileEdit(
    @param:StringRes override val nameStringResource: Int,
    @param:StringRes override val descriptionStringRes: Int? = null,
    @param:DrawableRes override val iconDrawableId: Int? = null,
    val filePath: String,
    val onClick: (PreferenceFileEdit) -> Unit = {},
) : PreferenceItem

enum class DeviceType {
    PHONE,
    TV,
}
