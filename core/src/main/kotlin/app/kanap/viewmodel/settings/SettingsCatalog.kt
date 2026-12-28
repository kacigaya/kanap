package app.kanap.viewmodel.settings

import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import app.kanap.core.R
import app.kanap.data.AppPreferences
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
        PreferenceGroup(
            preferences =
                listOf(
                    PreferenceSwitch(
                        nameStringResource = R.string.offline_mode,
                        descriptionStringRes = R.string.offline_mode_summary,
                        iconDrawableId = R.drawable.ic_server_off,
                        supportedDeviceTypes = phoneOnly,
                        onClick = { send(SettingsEvent.RestartActivity) },
                        backendPreference = appPreferences.offlineMode,
                    ),
                ),
        )

    private fun language() =
        category(
            R.string.settings_category_language,
            R.drawable.ic_languages,
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceAppLanguage(
                            nameStringResource = R.string.app_language,
                            iconDrawableId = R.drawable.ic_languages,
                            enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                        ),
                    ),
            ),
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceSelect(
                            nameStringResource = R.string.settings_preferred_audio_language,
                            iconDrawableId = R.drawable.ic_speaker,
                            backendPreference = appPreferences.preferredAudioLanguage,
                            options = R.array.languages,
                            optionValues = R.array.languages_values,
                            optionsIncludeNull = true,
                        ),
                        PreferenceSelect(
                            nameStringResource = R.string.settings_preferred_subtitle_language,
                            iconDrawableId = R.drawable.ic_closed_caption,
                            backendPreference = appPreferences.preferredSubtitleLanguage,
                            options = R.array.languages,
                            optionValues = R.array.languages_values,
                            optionsIncludeNull = true,
                        ),
                    ),
            ),
        )

    private fun userInterface() =
        category(
            R.string.settings_category_interface,
            R.drawable.ic_layout_dashboard,
            PreferenceGroup(
                nameStringResource = R.string.settings_category_appearance,
                preferences =
                    listOf(
                        PreferenceSelect(
                            nameStringResource = R.string.theme,
                            supportedDeviceTypes = phoneOnly,
                            backendPreference = appPreferences.theme,
                            onUpdate = { value ->
                                send(SettingsEvent.UpdateTheme(value ?: "system"))
                            },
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
                    ),
            ),
            PreferenceGroup(
                nameStringResource = R.string.home,
                preferences =
                    listOf(
                        PreferenceSwitch(
                            nameStringResource = R.string.home_suggestions,
                            backendPreference = appPreferences.homeSuggestions,
                        ),
                        PreferenceSwitch(
                            nameStringResource = R.string.home_continue_watching,
                            backendPreference = appPreferences.homeContinueWatching,
                        ),
                        PreferenceSwitch(
                            nameStringResource = R.string.home_next_up,
                            backendPreference = appPreferences.homeNextUp,
                        ),
                        PreferenceSwitch(
                            nameStringResource = R.string.home_latest,
                            backendPreference = appPreferences.homeLatest,
                        ),
                    ),
            ),
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceSwitch(
                            nameStringResource = R.string.extra_info,
                            descriptionStringRes = R.string.extra_info_summary,
                            backendPreference = appPreferences.displayExtraInfo,
                        ),
                    ),
            ),
        )

    private fun player() =
        category(
            R.string.settings_category_player,
            R.drawable.ic_play,
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceCategory(
                            nameStringResource = R.string.subtitles,
                            descriptionStringRes = R.string.subtitles_summary,
                            iconDrawableId = R.drawable.ic_closed_caption,
                            onClick = {
                                send(
                                    SettingsEvent.LaunchIntent(
                                        Intent(Settings.ACTION_CAPTIONING_SETTINGS),
                                    ),
                                )
                            },
                        ),
                    ),
            ),
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceSelect(
                            nameStringResource = R.string.pref_player_backend,
                            backendPreference = appPreferences.playerBackend,
                            options = R.array.player_backends,
                            optionValues = R.array.player_backends,
                        ),
                        mpvOptions(),
                    ),
            ),
            gestures(),
            PreferenceGroup(
                nameStringResource = R.string.seeking,
                preferences =
                    listOf(
                        PreferenceLongInput(
                            nameStringResource = R.string.seek_back_increment,
                            backendPreference = appPreferences.playerSeekBackInc,
                            suffixRes = R.string.ms,
                        ),
                        PreferenceLongInput(
                            nameStringResource = R.string.seek_forward_increment,
                            backendPreference = appPreferences.playerSeekForwardInc,
                            suffixRes = R.string.ms,
                        ),
                        PreferenceSwitch(
                            nameStringResource = R.string.pref_player_chapter_markers,
                            descriptionStringRes = R.string.pref_player_chapter_markers_summary,
                            backendPreference = appPreferences.playerChapterMarkers,
                        ),
                    ),
            ),
            mediaSegments(),
            PreferenceGroup(
                nameStringResource = R.string.trickplay,
                preferences =
                    listOf(
                        PreferenceSwitch(
                            nameStringResource = R.string.pref_player_trickplay,
                            descriptionStringRes = R.string.pref_player_trickplay_summary,
                            backendPreference = appPreferences.playerTrickplay,
                        ),
                        PreferenceSwitch(
                            nameStringResource = R.string.pref_player_gestures_seek_trickplay,
                            descriptionStringRes =
                                R.string.pref_player_gestures_seek_trickplay_summary,
                            dependencies = listOf(appPreferences.playerTrickplay),
                            supportedDeviceTypes = phoneOnly,
                            backendPreference = appPreferences.playerGesturesSeekTrickplay,
                        ),
                    ),
            ),
            PreferenceGroup(
                nameStringResource = R.string.picture_in_picture,
                preferences =
                    listOf(
                        PreferenceSwitch(
                            nameStringResource = R.string.picture_in_picture_gesture,
                            descriptionStringRes = R.string.picture_in_picture_gesture_summary,
                            supportedDeviceTypes = phoneOnly,
                            backendPreference = appPreferences.playerPipGesture,
                        ),
                    ),
            ),
        )

    private fun mpvOptions() =
        PreferenceCategory(
            nameStringResource = R.string.mpv_options,
            onClick = { open(R.string.settings_category_player, it.nameStringResource) },
            nestedPreferenceGroups =
                listOf(
                    PreferenceGroup(
                        preferences =
                            listOf(
                                PreferenceSelect(
                                    nameStringResource = R.string.pref_player_mpv_hwdec,
                                    backendPreference = appPreferences.playerMpvHwdec,
                                    options = R.array.mpv_hwdec,
                                    optionValues = R.array.mpv_hwdec,
                                ),
                                PreferenceSelect(
                                    nameStringResource = R.string.pref_player_mpv_vo,
                                    backendPreference = appPreferences.playerMpvVo,
                                    options = R.array.mpv_vos,
                                    optionValues = R.array.mpv_vos,
                                ),
                                PreferenceSelect(
                                    nameStringResource = R.string.pref_player_mpv_ao,
                                    backendPreference = appPreferences.playerMpvAo,
                                    options = R.array.mpv_aos,
                                    optionValues = R.array.mpv_aos,
                                ),
                            ),
                    ),
                    PreferenceGroup(
                        nameStringResource = R.string.advanced,
                        preferences = listOf(fileEdit("mpv/mpv.conf"), fileEdit("mpv/input.conf")),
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
        PreferenceGroup(
            nameStringResource = R.string.gestures,
            preferences =
                listOf(
                    PreferenceSwitch(
                        nameStringResource = R.string.player_gestures,
                        backendPreference = appPreferences.playerGestures,
                        supportedDeviceTypes = phoneOnly,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.player_gestures_vb,
                        descriptionStringRes = R.string.player_gestures_vb_summary,
                        dependencies = listOf(appPreferences.playerGestures),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerGesturesVB,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.player_gestures_seek,
                        descriptionStringRes = R.string.player_gestures_seek_summary,
                        dependencies = listOf(appPreferences.playerGestures),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerGesturesSeek,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.player_gestures_zoom,
                        descriptionStringRes = R.string.player_gestures_zoom_summary,
                        dependencies = listOf(appPreferences.playerGestures),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerGesturesZoom,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.player_gestures_chapter_skip,
                        descriptionStringRes = R.string.player_gestures_chapter_skip_summary,
                        dependencies = listOf(appPreferences.playerGestures),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerGesturesChapterSkip,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.player_brightness_remember,
                        dependencies =
                            listOf(appPreferences.playerGestures, appPreferences.playerGesturesVB),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerGesturesBrightnessRemember,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.player_start_maximized,
                        descriptionStringRes = R.string.player_start_maximized_summary,
                        dependencies = listOf(appPreferences.playerGestures),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerGesturesStartMaximized,
                    ),
                ),
        )

    private fun mediaSegments() =
        PreferenceGroup(
            nameStringResource = R.string.media_segments,
            preferences =
                listOf(
                    PreferenceSwitch(
                        nameStringResource = R.string.pref_player_media_segments_skip_button,
                        descriptionStringRes =
                            R.string.pref_player_media_segments_skip_button_summary,
                        backendPreference = appPreferences.playerMediaSegmentsSkipButton,
                    ),
                    PreferenceMultiSelect(
                        nameStringResource = R.string.pref_player_media_segments_skip_button_type,
                        dependencies = listOf(appPreferences.playerMediaSegmentsSkipButton),
                        backendPreference = appPreferences.playerMediaSegmentsSkipButtonType,
                        options = R.array.media_segments_type,
                        optionValues = R.array.media_segments_type_values,
                    ),
                    PreferenceLongInput(
                        nameStringResource =
                            R.string.pref_player_media_segments_skip_button_duration,
                        dependencies = listOf(appPreferences.playerMediaSegmentsSkipButton),
                        backendPreference = appPreferences.playerMediaSegmentsSkipButtonDuration,
                        suffixRes = R.string.seconds,
                    ),
                    PreferenceSwitch(
                        nameStringResource = R.string.pref_player_media_segments_auto_skip,
                        descriptionStringRes =
                            R.string.pref_player_media_segments_auto_skip_summary,
                        backendPreference = appPreferences.playerMediaSegmentsAutoSkip,
                    ),
                    PreferenceSelect(
                        nameStringResource = R.string.pref_player_media_segments_auto_skip_mode,
                        dependencies = listOf(appPreferences.playerMediaSegmentsAutoSkip),
                        supportedDeviceTypes = phoneOnly,
                        backendPreference = appPreferences.playerMediaSegmentsAutoSkipMode,
                        options = R.array.media_segments_auto_skip,
                        optionValues = R.array.media_segments_auto_skip_values,
                    ),
                    PreferenceMultiSelect(
                        nameStringResource = R.string.pref_player_media_segments_auto_skip_type,
                        dependencies = listOf(appPreferences.playerMediaSegmentsAutoSkip),
                        backendPreference = appPreferences.playerMediaSegmentsAutoSkipType,
                        options = R.array.media_segments_type,
                        optionValues = R.array.media_segments_type_values,
                    ),
                    PreferenceLongInput(
                        nameStringResource =
                            R.string.pref_player_media_segments_next_episode_threshold,
                        backendPreference = appPreferences.playerMediaSegmentsNextEpisodeThreshold,
                        suffixRes = R.string.ms,
                    ),
                ),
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
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceSwitch(
                            nameStringResource = R.string.download_mobile_data,
                            supportedDeviceTypes = phoneOnly,
                            backendPreference = appPreferences.downloadOverMobileData,
                        ),
                        PreferenceSwitch(
                            nameStringResource = R.string.download_roaming,
                            dependencies = listOf(appPreferences.downloadOverMobileData),
                            supportedDeviceTypes = phoneOnly,
                            backendPreference = appPreferences.downloadWhenRoaming,
                        ),
                    ),
            ),
            supportedDeviceTypes = phoneOnly,
        )

    private fun network() =
        category(
            R.string.settings_category_network,
            R.drawable.ic_network,
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceLongInput(
                            nameStringResource = R.string.settings_request_timeout,
                            backendPreference = appPreferences.requestTimeout,
                            suffixRes = R.string.ms,
                        ),
                        PreferenceLongInput(
                            nameStringResource = R.string.settings_connect_timeout,
                            backendPreference = appPreferences.connectTimeout,
                            suffixRes = R.string.ms,
                        ),
                        PreferenceLongInput(
                            nameStringResource = R.string.settings_socket_timeout,
                            backendPreference = appPreferences.socketTimeout,
                            suffixRes = R.string.ms,
                        ),
                    ),
            ),
        )

    private fun cache() =
        category(
            R.string.settings_category_cache,
            R.drawable.ic_hard_drive,
            PreferenceGroup(
                preferences =
                    listOf(
                        PreferenceSwitch(
                            nameStringResource = R.string.settings_use_cache_title,
                            descriptionStringRes = R.string.settings_use_cache_summary,
                            backendPreference = appPreferences.imageCache,
                        ),
                        PreferenceIntInput(
                            nameStringResource = R.string.settings_cache_size,
                            descriptionStringRes = R.string.settings_cache_size_message,
                            dependencies = listOf(appPreferences.imageCache),
                            backendPreference = appPreferences.imageCacheSize,
                            suffixRes = R.string.mb,
                        ),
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

    private fun category(
        @StringRes name: Int,
        @DrawableRes icon: Int,
        vararg groups: PreferenceGroup,
        supportedDeviceTypes: List<DeviceType> = DeviceType.entries,
    ) =
        PreferenceGroup(
            preferences =
                listOf(
                    PreferenceCategory(
                        nameStringResource = name,
                        iconDrawableId = icon,
                        supportedDeviceTypes = supportedDeviceTypes,
                        onClick = { open(name) },
                        nestedPreferenceGroups = groups.toList(),
                    ),
                ),
        )

    private fun link(@StringRes name: Int, @DrawableRes icon: Int, event: SettingsEvent) =
        PreferenceGroup(
            preferences =
                listOf(
                    PreferenceCategory(
                        nameStringResource = name,
                        iconDrawableId = icon,
                        onClick = { send(event) },
                    ),
                ),
        )

    private fun open(vararg indexes: Int) = send(SettingsEvent.NavigateToSettings(indexes.toList()))
}
