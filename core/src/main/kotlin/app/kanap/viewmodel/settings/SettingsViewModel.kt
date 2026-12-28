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

data class SettingsState(val preferenceGroups: List<PreferenceGroup> = emptyList())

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
                preferences
                    .flatMap { it.preferences }
                    .filterIsInstance<PreferenceCategory>()
                    .find { it.nameStringResource == index }
                    ?.let { preferences = it.nestedPreferenceGroups }
            }

            // Update all (visible) preferences with there current values
            preferences =
                preferences
                    .map { group ->
                        group.copy(
                            preferences =
                                group.preferences
                                    .filter { deviceType in it.supportedDeviceTypes }
                                    .filter { Build.VERSION.SDK_INT >= (it.minSdk ?: 0) }
                                    .map { it.withCurrentValue() },
                        )
                    }
                    .filter { it.preferences.isNotEmpty() }

            _state.emit(_state.value.copy(preferenceGroups = preferences))
        }
    }

    private fun PreferenceItem.withCurrentValue(): PreferenceItem {
        val isEnabled = enabled && dependencies.all { appPreferences.getValue(it) }
        return when (this) {
            is PreferenceSwitch ->
                copy(enabled = isEnabled, value = appPreferences.getValue(backendPreference))
            is PreferenceSelect ->
                copy(enabled = isEnabled, value = appPreferences.getValue(backendPreference))
            is PreferenceMultiSelect ->
                copy(enabled = isEnabled, value = appPreferences.getValue(backendPreference))
            is PreferenceIntInput ->
                copy(enabled = isEnabled, value = appPreferences.getValue(backendPreference))
            is PreferenceLongInput ->
                copy(enabled = isEnabled, value = appPreferences.getValue(backendPreference))
            else -> this
        }
    }

    private fun PreferenceItem.save() {
        when (this) {
            is PreferenceSwitch -> appPreferences.setValue(backendPreference, value)
            is PreferenceSelect -> appPreferences.setValue(backendPreference, value)
            is PreferenceMultiSelect -> appPreferences.setValue(backendPreference, value)
            is PreferenceIntInput -> appPreferences.setValue(backendPreference, value)
            is PreferenceLongInput -> appPreferences.setValue(backendPreference, value)
        }
    }

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.OnUpdate -> action.preference.save()
            else -> Unit
        }
    }
}
