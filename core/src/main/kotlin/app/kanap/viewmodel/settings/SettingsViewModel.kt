package app.kanap.viewmodel.settings

import android.app.Application
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.kanap.core.R
import app.kanap.kanap
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

sealed interface SettingsAction {
    data object OnBackClick : SettingsAction

    data class OnUpdate(val preference: PreferenceItem) : SettingsAction
}

sealed interface SettingsEvent {
    data object NavigateToUsers : SettingsEvent

    data object NavigateToServers : SettingsEvent

    data object NavigateToAbout : SettingsEvent

    data class NavigateToSettings(val indexes: List<Int>) : SettingsEvent

    data class NavigateToSettingsFileEdit(val filePath: String) : SettingsEvent

    data class UpdateTheme(val theme: String) : SettingsEvent

    data class LaunchIntent(val intent: Intent) : SettingsEvent

    data object RestartActivity : SettingsEvent
}

data class SettingsState(
    val isLoading: Boolean = false,
    val preferenceGroups: List<PreferenceGroup> = emptyList(),
)

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val appPreferences = application.kanap.preferences
    private val _state = MutableStateFlow(SettingsState())
    val state = _state.asStateFlow()

    private val eventsChannel = Channel<SettingsEvent>()
    val events = eventsChannel.receiveAsFlow()

    private val catalog =
        SettingsCatalog(appPreferences) { event ->
            viewModelScope.launch { eventsChannel.send(event) }
        }

    fun loadPreferences(indexes: List<Int> = emptyList(), deviceType: DeviceType) {
        viewModelScope.launch {
            var preferences = catalog.groups

            // Show preferences based on the name of the parent
            for (index in indexes) {
                // If index is root (Settings) don't search for category
                if (index == R.string.title_settings) {
                    break
                }
                val preference =
                    preferences
                        .flatMap { it.preferences }
                        .filterIsInstance<PreferenceCategory>()
                        .find { it.nameStringResource == index }
                if (preference != null) {
                    preferences = preference.nestedPreferenceGroups
                }
            }

            // Update all (visible) preferences with there current values
            preferences =
                preferences
                    .map { preferenceGroup ->
                        preferenceGroup.copy(
                            preferences =
                                preferenceGroup.preferences
                                    .filter { it.supportedDeviceTypes.contains(deviceType) }
                                    .filter { preference ->
                                        preference.minSdk?.let { sdk ->
                                            Build.VERSION.SDK_INT >= sdk
                                        } ?: true
                                    }
                                    .map { preference ->
                                        val enabled =
                                            preference.enabled &&
                                                preference.dependencies.all {
                                                    appPreferences.getValue(it)
                                                }
                                        when (preference) {
                                            is PreferenceSwitch ->
                                                preference.copy(
                                                    enabled = enabled,
                                                    value =
                                                        appPreferences.getValue(
                                                            preference.backendPreference,
                                                        ),
                                                )
                                            is PreferenceSelect ->
                                                preference.copy(
                                                    enabled = enabled,
                                                    value =
                                                        appPreferences.getValue(
                                                            preference.backendPreference,
                                                        ),
                                                )
                                            is PreferenceMultiSelect ->
                                                preference.copy(
                                                    enabled = enabled,
                                                    value =
                                                        appPreferences.getValue(
                                                            preference.backendPreference,
                                                        ),
                                                )
                                            is PreferenceIntInput ->
                                                preference.copy(
                                                    enabled = enabled,
                                                    value =
                                                        appPreferences.getValue(
                                                            preference.backendPreference,
                                                        ),
                                                )
                                            is PreferenceLongInput ->
                                                preference.copy(
                                                    enabled = enabled,
                                                    value =
                                                        appPreferences.getValue(
                                                            preference.backendPreference,
                                                        ),
                                                )
                                            else -> preference
                                        }
                                    },
                        )
                    }
                    .filter { it.preferences.isNotEmpty() }

            _state.emit(_state.value.copy(preferenceGroups = preferences))
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnUpdate -> {
                when (action.preference) {
                    is PreferenceSwitch ->
                        appPreferences.setValue(
                            action.preference.backendPreference,
                            action.preference.value,
                        )
                    is PreferenceSelect ->
                        appPreferences.setValue(
                            action.preference.backendPreference,
                            action.preference.value,
                        )
                    is PreferenceMultiSelect ->
                        appPreferences.setValue(
                            action.preference.backendPreference,
                            action.preference.value,
                        )
                    is PreferenceIntInput ->
                        appPreferences.setValue(
                            action.preference.backendPreference,
                            action.preference.value,
                        )
                    is PreferenceLongInput ->
                        appPreferences.setValue(
                            action.preference.backendPreference,
                            action.preference.value,
                        )
                }
            }
            else -> Unit
        }
    }
}
