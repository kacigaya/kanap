package app.kanap.viewmodel.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.kanap.core.R
import app.kanap.data.AppPreferences
import app.kanap.data.Preference
import app.kanap.data.model.PermissionDefinitions

private val phoneOnly = listOf(DeviceType.PHONE)

internal class SettingsCatalog(
    private val appPreferences: AppPreferences,
    private val send: (SettingsEvent) -> Unit,
) {
    val groups =
        listOf(
            offlineMode(),
            language(),
            userInterface(),
            player(),
            users(),
            servers(),
            downloads(),
            network(),
            cache(),
        ) + permissions() + about()

    private fun offlineMode() =
        group(
            PreferenceSwitch(
                nameStringResource = R.string.offline_mode,
                descriptionStringRes = R.string.offline_mode_summary,
                iconDrawableId = R.drawable.ic_server_off,
                supportedDeviceTypes = phoneOnly,
                onClick = { send(SettingsEvent.RestartActivity) },
                backendPreference = appPreferences.offlineMode,
            ),
        )

    private fun language() =
        category(
            R.string.settings_category_language,
            R.drawable.ic_languages,
            group(
                PreferenceAppLanguage(
                    nameStringResource = R.string.app_language,
                    iconDrawableId = R.drawable.ic_languages,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                ),
            ),
            group(
                languageSelect(
                    R.string.settings_preferred_audio_language,
                    R.drawable.ic_speaker,
                    appPreferences.preferredAudioLanguage,
                ),
                languageSelect(
                    R.string.settings_preferred_subtitle_language,
                    R.drawable.ic_closed_caption,
                    appPreferences.preferredSubtitleLanguage,
                ),
            ),
        )

    private fun userInterface() =
        category(
            R.string.settings_category_interface,
            R.drawable.ic_layout_dashboard,
            group(
                PreferenceSelect(
                    nameStringResource = R.string.theme,
                    supportedDeviceTypes = phoneOnly,
                    backendPreference = appPreferences.theme,
                    onUpdate = { value -> send(SettingsEvent.UpdateTheme(value ?: "system")) },
                    options = R.array.theme,
                    optionValues = R.array.theme_values,
                ),
                PreferenceSwitch(
                    nameStringResource = R.string.dynamic_colors,
                    descriptionStringRes = R.string.dynamic_colors_summary,
                    enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
                    supportedDeviceTypes = phoneOnly,
                    backendPreference = appPreferences.dynamicColors,
                ),
                name = R.string.settings_category_appearance,
            ),
            group(
                switch(R.string.home_suggestions, appPreferences.homeSuggestions),
                switch(R.string.home_continue_watching, appPreferences.homeContinueWatching),
                switch(R.string.home_next_up, appPreferences.homeNextUp),
                switch(R.string.home_latest, appPreferences.homeLatest),
                name = R.string.home,
            ),
            group(
                switch(
                    R.string.extra_info,
                    appPreferences.displayExtraInfo,
                    R.string.extra_info_summary,
                ),
            ),
        )

    private fun player() =
        category(
            R.string.settings_category_player,
            R.drawable.ic_play,
            group(
                PreferenceCategory(
                    nameStringResource = R.string.subtitles,
                    descriptionStringRes = R.string.subtitles_summary,
                    iconDrawableId = R.drawable.ic_closed_caption,
                    onClick = {
                        send(
                            SettingsEvent.LaunchIntent(Intent(Settings.ACTION_CAPTIONING_SETTINGS)),
                        )
                    },
                ),
            ),
            group(
                playerSelect(
                    R.string.pref_player_backend,
                    appPreferences.playerBackend,
                    R.array.player_backends,
                ),
                mpvOptions(),
            ),
            gestures(),
            group(
                milliseconds(R.string.seek_back_increment, appPreferences.playerSeekBackInc),
                milliseconds(R.string.seek_forward_increment, appPreferences.playerSeekForwardInc),
                switch(
                    R.string.pref_player_chapter_markers,
                    appPreferences.playerChapterMarkers,
                    R.string.pref_player_chapter_markers_summary,
                ),
                name = R.string.seeking,
            ),
            mediaSegments(),
            group(
                switch(
                    R.string.pref_player_trickplay,
                    appPreferences.playerTrickplay,
                    R.string.pref_player_trickplay_summary,
                ),
                phoneSwitch(
                    R.string.pref_player_gestures_seek_trickplay,
                    appPreferences.playerGesturesSeekTrickplay,
                    R.string.pref_player_gestures_seek_trickplay_summary,
                    appPreferences.playerTrickplay,
                ),
                name = R.string.trickplay,
            ),
            group(
                phoneSwitch(
                    R.string.picture_in_picture_gesture,
                    appPreferences.playerPipGesture,
                    R.string.picture_in_picture_gesture_summary,
                ),
                name = R.string.picture_in_picture,
            ),
        )

    private fun mpvOptions() =
        PreferenceCategory(
            nameStringResource = R.string.mpv_options,
            onClick = { open(R.string.settings_category_player, it.nameStringResource) },
            nestedPreferenceGroups =
                listOf(
                    group(
                        playerSelect(
                            R.string.pref_player_mpv_hwdec,
                            appPreferences.playerMpvHwdec,
                            R.array.mpv_hwdec,
                        ),
                        playerSelect(
                            R.string.pref_player_mpv_vo,
                            appPreferences.playerMpvVo,
                            R.array.mpv_vos,
                        ),
                        playerSelect(
                            R.string.pref_player_mpv_ao,
                            appPreferences.playerMpvAo,
                            R.array.mpv_aos,
                        ),
                    ),
                    group(
                        fileEdit("mpv/mpv.conf"),
                        fileEdit("mpv/input.conf"),
                        name = R.string.advanced,
                    ),
                ),
        )

    private fun fileEdit(filePath: String) =
        PreferenceFileEdit(
            nameStringResource = R.string.edit_file_title,
            filePath = filePath,
            onClick = { send(SettingsEvent.NavigateToSettingsFileEdit(it.filePath)) },
        )

    private fun gestures() =
        group(
            phoneSwitch(R.string.player_gestures, appPreferences.playerGestures),
            phoneSwitch(
                R.string.player_gestures_vb,
                appPreferences.playerGesturesVB,
                R.string.player_gestures_vb_summary,
                appPreferences.playerGestures,
            ),
            phoneSwitch(
                R.string.player_gestures_seek,
                appPreferences.playerGesturesSeek,
                R.string.player_gestures_seek_summary,
                appPreferences.playerGestures,
            ),
            phoneSwitch(
                R.string.player_gestures_zoom,
                appPreferences.playerGesturesZoom,
                R.string.player_gestures_zoom_summary,
                appPreferences.playerGestures,
            ),
            phoneSwitch(
                R.string.player_gestures_chapter_skip,
                appPreferences.playerGesturesChapterSkip,
                R.string.player_gestures_chapter_skip_summary,
                appPreferences.playerGestures,
            ),
            phoneSwitch(
                R.string.player_brightness_remember,
                appPreferences.playerGesturesBrightnessRemember,
                null,
                appPreferences.playerGestures,
                appPreferences.playerGesturesVB,
            ),
            phoneSwitch(
                R.string.player_start_maximized,
                appPreferences.playerGesturesStartMaximized,
                R.string.player_start_maximized_summary,
                appPreferences.playerGestures,
            ),
            name = R.string.gestures,
        )

    private fun mediaSegments() =
        group(
            switch(
                R.string.pref_player_media_segments_skip_button,
                appPreferences.playerMediaSegmentsSkipButton,
                R.string.pref_player_media_segments_skip_button_summary,
            ),
            segmentTypes(
                R.string.pref_player_media_segments_skip_button_type,
                appPreferences.playerMediaSegmentsSkipButtonType,
                appPreferences.playerMediaSegmentsSkipButton,
            ),
            PreferenceLongInput(
                nameStringResource = R.string.pref_player_media_segments_skip_button_duration,
                dependencies = listOf(appPreferences.playerMediaSegmentsSkipButton),
                backendPreference = appPreferences.playerMediaSegmentsSkipButtonDuration,
                suffixRes = R.string.seconds,
            ),
            switch(
                R.string.pref_player_media_segments_auto_skip,
                appPreferences.playerMediaSegmentsAutoSkip,
                R.string.pref_player_media_segments_auto_skip_summary,
            ),
            PreferenceSelect(
                nameStringResource = R.string.pref_player_media_segments_auto_skip_mode,
                dependencies = listOf(appPreferences.playerMediaSegmentsAutoSkip),
                supportedDeviceTypes = phoneOnly,
                backendPreference = appPreferences.playerMediaSegmentsAutoSkipMode,
                options = R.array.media_segments_auto_skip,
                optionValues = R.array.media_segments_auto_skip_values,
            ),
            segmentTypes(
                R.string.pref_player_media_segments_auto_skip_type,
                appPreferences.playerMediaSegmentsAutoSkipType,
                appPreferences.playerMediaSegmentsAutoSkip,
            ),
            milliseconds(
                R.string.pref_player_media_segments_next_episode_threshold,
                appPreferences.playerMediaSegmentsNextEpisodeThreshold,
            ),
            name = R.string.media_segments,
        )

    private fun users() = link(R.string.users, R.drawable.ic_user, SettingsEvent.NavigateToUsers)

    private fun servers() =
        link(
            R.string.settings_category_servers,
            R.drawable.ic_server,
            SettingsEvent.NavigateToServers,
        )

    private fun downloads() =
        category(
            R.string.title_download,
            R.drawable.ic_download,
            group(
                phoneSwitch(R.string.download_mobile_data, appPreferences.downloadOverMobileData),
                phoneSwitch(
                    R.string.download_roaming,
                    appPreferences.downloadWhenRoaming,
                    null,
                    appPreferences.downloadOverMobileData,
                ),
            ),
            supportedDeviceTypes = phoneOnly,
        )

    private fun network() =
        category(
            R.string.settings_category_network,
            R.drawable.ic_network,
            group(
                milliseconds(R.string.settings_request_timeout, appPreferences.requestTimeout),
                milliseconds(R.string.settings_connect_timeout, appPreferences.connectTimeout),
                milliseconds(R.string.settings_socket_timeout, appPreferences.socketTimeout),
            ),
        )

    private fun cache() =
        category(
            R.string.settings_category_cache,
            R.drawable.ic_hard_drive,
            group(
                switch(
                    R.string.settings_use_cache_title,
                    appPreferences.imageCache,
                    R.string.settings_use_cache_summary,
                ),
                PreferenceIntInput(
                    nameStringResource = R.string.settings_cache_size,
                    descriptionStringRes = R.string.settings_cache_size_message,
                    dependencies = listOf(appPreferences.imageCache),
                    backendPreference = appPreferences.imageCacheSize,
                    suffixRes = R.string.mb,
                ),
            ),
        )

    // Show the Permissions category only if at least one permission applies on this Android
    // version.
    private fun permissions(): List<PreferenceGroup> {
        val permissions = PermissionDefinitions.all.map { PreferencePermission(permission = it) }
        if (permissions.none { Build.VERSION.SDK_INT >= it.minSdk }) return emptyList()
        return listOf(
            category(
                R.string.settings_category_permissions,
                R.drawable.ic_shield_check,
                PreferenceGroup(preferences = permissions),
            ),
        )
    }

    private fun about() = link(R.string.about, R.drawable.ic_info, SettingsEvent.NavigateToAbout)

    private fun group(vararg preferences: PreferenceItem, @StringRes name: Int? = null) =
        PreferenceGroup(name, preferences.toList())

    private fun category(
        @StringRes name: Int,
        @DrawableRes icon: Int,
        vararg groups: PreferenceGroup,
        supportedDeviceTypes: List<DeviceType> = DeviceType.entries,
    ) =
        group(
            PreferenceCategory(
                nameStringResource = name,
                iconDrawableId = icon,
                supportedDeviceTypes = supportedDeviceTypes,
                onClick = { open(name) },
                nestedPreferenceGroups = groups.toList(),
            ),
        )

    private fun link(@StringRes name: Int, @DrawableRes icon: Int, event: SettingsEvent) =
        group(
            PreferenceCategory(
                nameStringResource = name,
                iconDrawableId = icon,
                onClick = { send(event) },
            ),
        )

    private fun switch(
        @StringRes name: Int,
        preference: Preference<Boolean>,
        @StringRes summary: Int? = null,
    ) = PreferenceSwitch(name, summary, backendPreference = preference)

    private fun phoneSwitch(
        @StringRes name: Int,
        preference: Preference<Boolean>,
        @StringRes summary: Int? = null,
        vararg dependencies: Preference<Boolean>,
    ) =
        switch(name, preference, summary)
            .copy(dependencies = dependencies.toList(), supportedDeviceTypes = phoneOnly)

    private fun milliseconds(@StringRes name: Int, preference: Preference<Long>) =
        PreferenceLongInput(name, backendPreference = preference, suffixRes = R.string.ms)

    private fun languageSelect(
        @StringRes name: Int,
        @DrawableRes icon: Int,
        preference: Preference<String?>,
    ) =
        PreferenceSelect(
            nameStringResource = name,
            iconDrawableId = icon,
            backendPreference = preference,
            options = R.array.languages,
            optionValues = R.array.languages_values,
            optionsIncludeNull = true,
        )

    private fun playerSelect(
        @StringRes name: Int,
        preference: Preference<String?>,
        @ArrayRes options: Int,
    ) =
        PreferenceSelect(
            nameStringResource = name,
            backendPreference = preference,
            options = options,
            optionValues = options,
        )

    private fun segmentTypes(
        @StringRes name: Int,
        preference: Preference<Set<String>>,
        dependency: Preference<Boolean>,
    ) =
        PreferenceMultiSelect(
            nameStringResource = name,
            dependencies = listOf(dependency),
            backendPreference = preference,
            options = R.array.media_segments_type,
            optionValues = R.array.media_segments_type_values,
        )

    private fun open(vararg indexes: Int) = send(SettingsEvent.NavigateToSettings(indexes.toList()))
}
