package app.kanap.preview

import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.kanap.core.R
import app.kanap.data.Preference
import app.kanap.data.model.ServerWithAddresses
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kanap.viewmodel.settings.PreferenceSwitch
import app.kanap.viewmodel.settings.SettingsState
import app.kanap.viewmodel.setup.ServersState

private fun mpvSelect(@StringRes name: Int, @ArrayRes options: Int) =
    PreferenceSelect(
        nameStringResource = name,
        backendPreference = Preference("", ""),
        options = options,
        optionValues = options,
    )

val dummyHwdecPreference = mpvSelect(R.string.pref_player_mpv_hwdec, R.array.mpv_hwdec)

val dummyMpvGroup =
    PreferenceGroup(
        nameStringResource = R.string.mpv_player,
        preferences =
            listOf(
                PreferenceSwitch(
                    nameStringResource = R.string.mpv_player,
                    descriptionStringRes = R.string.mpv_player_summary,
                    backendPreference = Preference("", false),
                ),
                dummyHwdecPreference,
                mpvSelect(R.string.pref_player_mpv_vo, R.array.mpv_vos),
                mpvSelect(R.string.pref_player_mpv_ao, R.array.mpv_aos),
            ),
    )

val dummyAudioPreference =
    PreferenceSelect(
        nameStringResource = R.string.settings_preferred_audio_language,
        iconDrawableId = R.drawable.ic_speaker,
        backendPreference = Preference("", ""),
        options = R.array.languages,
        optionValues = R.array.languages_values,
    )

private fun category(@StringRes name: Int, @DrawableRes icon: Int) =
    PreferenceGroup(preferences = listOf(PreferenceCategory(name, iconDrawableId = icon)))

fun dummySettings(@StringRes secondCategory: Int) =
    SettingsState(
        listOf(
            category(R.string.settings_category_language, R.drawable.ic_languages),
            category(secondCategory, R.drawable.ic_palette),
        ),
    )

val dummyServers =
    ServersState(
        listOf(ServerWithAddresses(dummyServer, listOf(dummyServerAddress), user = null)),
    )
