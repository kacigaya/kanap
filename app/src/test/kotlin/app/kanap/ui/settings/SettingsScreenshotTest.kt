package app.kanap.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.kanap.core.R as CoreR
import app.kanap.data.Preference
import app.kanap.fixtures.ScreenshotTestBase
import app.kanap.viewmodel.settings.PreferenceCategory
import app.kanap.viewmodel.settings.PreferenceGroup
import app.kanap.viewmodel.settings.PreferenceSelect
import app.kanap.viewmodel.settings.PreferenceSwitch
import app.kanap.viewmodel.settings.SettingsState
import app.kit.theme.Space
import app.kit.update.AppUpdate
import app.kit.update.LastCheck
import app.kit.update.UpdateState
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.Library
import com.mikepenz.aboutlibraries.entity.License
import java.io.File
import org.junit.Test
import org.robolectric.annotation.Config

class SettingsScreenshotTest : ScreenshotTestBase("settings") {
    @Test fun settingsLight() = capture("settings-light") { Settings() }

    @Test
    @Config(qualifiers = "+night")
    fun settingsDark() = capture("settings-dark") { Settings() }

    @Test fun aboutLight() = capture("about-light") { About() }

    @Test @Config(qualifiers = "+night") fun aboutDark() = capture("about-dark") { About() }

    @Test @Config(fontScale = 2f) fun aboutFont200() = capture("about-font200") { About() }

    @Test fun licensesLight() = captureLicenses("licenses-light")

    @Test @Config(qualifiers = "+night") fun licensesDark() = captureLicenses("licenses-dark")

    @Test @Config(fontScale = 2f) fun licensesFont200() = captureLicenses("licenses-font200")

    private fun captureLicenses(name: String) =
        capture(name, prepare = { rule.onNodeWithText("libmpv-android").performClick() }) {
            LicensesScreenLayout(libraries = libraries, onBack = {}, openLicense = {})
        }

    @Test fun themeLight() = capture("theme-light") { Theme("light") }

    @Test @Config(qualifiers = "+night") fun themeDark() = capture("theme-dark") { Theme("dark") }

    @Test @Config(fontScale = 2f) fun themeFont200() = capture("theme-font200") { Theme("light") }

    @Test fun updatesLight() = capture("updates-light") { Updates() }

    @Test @Config(qualifiers = "+night") fun updatesDark() = capture("updates-dark") { Updates() }

    @Test @Config(fontScale = 2f) fun updatesFont200() = capture("updates-font200") { Updates() }

    @Test @Config(fontScale = 2f) fun settingsFont200() = capture("settings-font200") { Settings() }

    @Composable
    private fun About() =
        AboutPage(onBack = {}, openLicenses = {}, versionName = "0.1.0", versionCode = 1)

    @Composable
    private fun Updates() {
        val update = AppUpdate("0.5.0", "", "", "")
        Column(
            modifier = Modifier.padding(Space.S16),
            verticalArrangement = Arrangement.spacedBy(Space.S16),
        ) {
            listOf(
                    UpdateState.None to LastCheck.Never,
                    UpdateState.None to LastCheck.Failed,
                    UpdateState.Available(update) to LastCheck.Never,
                    UpdateState.Downloading(update, 0.4f) to LastCheck.Never,
                    UpdateState.Ready(update, File("")) to LastCheck.Never,
                )
                .forEach { (state, lastCheck) ->
                    UpdateSettingsLayout(
                        state = state,
                        lastCheck = lastCheck,
                        onCheck = {},
                        onShow = {},
                        versionName = "0.4.0",
                    )
                }
        }
    }

    @Composable
    private fun Theme(value: String) =
        SettingsScreenLayout(
            title = CoreR.string.settings_category_interface,
            state =
                SettingsState(
                    preferenceGroups =
                        listOf(
                            PreferenceGroup(
                                preferences =
                                    listOf(
                                        PreferenceSelect(
                                            nameStringResource = CoreR.string.theme,
                                            backendPreference = Preference("", "system"),
                                            options = CoreR.array.theme,
                                            optionValues = CoreR.array.theme_values,
                                            value = value,
                                        ),
                                        PreferenceSwitch(
                                            CoreR.string.dynamic_colors,
                                            CoreR.string.dynamic_colors_summary,
                                            backendPreference = Preference("", false),
                                            value = false,
                                        ),
                                    ),
                            ),
                        ),
                ),
            onBack = {},
            onUpdate = {},
        )

    @Composable
    private fun Settings() =
        SettingsScreenLayout(
            title = CoreR.string.title_settings,
            state =
                SettingsState(
                    preferenceGroups =
                        listOf(
                            PreferenceGroup(
                                preferences =
                                    listOf(
                                        PreferenceCategory(
                                            CoreR.string.settings_category_language,
                                            iconDrawableId = CoreR.drawable.ic_languages,
                                        ),
                                        PreferenceCategory(
                                            CoreR.string.settings_category_interface,
                                            iconDrawableId = CoreR.drawable.ic_palette,
                                        ),
                                    ),
                            ),
                            PreferenceGroup(
                                CoreR.string.mpv_player,
                                listOf(
                                    PreferenceSwitch(
                                        CoreR.string.mpv_player,
                                        CoreR.string.mpv_player_summary,
                                        backendPreference = Preference("", false),
                                        value = true,
                                    ),
                                ),
                            ),
                        ),
                ),
            onBack = {},
            onUpdate = {},
        )
}

private val apache =
    License(
        name = "Apache License 2.0",
        url = null,
        spdxId = "Apache-2.0",
        hash = "Apache-2.0",
    )

private val gpl =
    License(
        name = "GNU General Public License v3.0 or later",
        url = null,
        spdxId = "GPL-3.0-or-later",
        hash = "GPL-3.0-or-later",
    )

private val font =
    License(
        name = "SIL Open Font License 1.1",
        url = null,
        spdxId = "OFL-1.1",
        hash = "OFL-1.1",
    )

private val libraries =
    Libs(
        libraries =
            listOf(
                library("Activity", "1.13.1", apache),
                library("Media3 ExoPlayer module", "1.11.2", apache),
                library("kit-theme", "0.4.0", gpl, font),
                library("libmpv-android", "1.1.0", gpl),
            ),
        licenses = setOf(apache, gpl, font),
    )

private fun library(name: String, version: String, vararg licenses: License) =
    Library(
        uniqueId = name,
        artifactVersion = version,
        name = name,
        description = null,
        website = null,
        developers = emptyList(),
        organization = null,
        scm = null,
        licenses = licenses.toSet(),
    )
