package app.kanap.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import app.kanap.BuildConfig
import app.kanap.R
import app.kanap.core.R as CoreR
import app.kit.ui.AboutDeveloperRow
import app.kit.ui.AboutLinkRow
import app.kit.ui.AboutScreen
import app.kit.ui.AboutWhatsNewButton
import app.kit.ui.ProjectLinks
import app.kit.ui.SettingsGroup
import app.kit.ui.openLink
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

private val LINKS = ProjectLinks("https://github.com/kacigaya/kanap", BuildConfig.VERSION_NAME)
private const val DEVELOPER_URL = "https://github.com/kacigaya"
private const val FINDROID_URL = "https://github.com/jarnedemeulemeester/findroid"

@Composable
internal fun AboutPage(
    onBack: () -> Unit,
    openLicenses: () -> Unit,
    versionName: String = BuildConfig.VERSION_NAME,
    versionCode: Int = BuildConfig.VERSION_CODE,
) {
    val context = LocalContext.current
    val open = painterResource(CoreR.drawable.ic_arrow_right)
    AboutScreen(
        title = stringResource(CoreR.string.about),
        appName = stringResource(CoreR.string.app_name),
        version =
            stringResource(
                CoreR.string.about_version,
                versionName,
                versionCode,
            ),
        backIcon = painterResource(CoreR.drawable.ic_arrow_left),
        backLabel = stringResource(CoreR.string.back),
        onBack = onBack,
        action = {
            AboutWhatsNewButton(
                stringResource(CoreR.string.about_whats_new),
                open,
                { openLink(context, LINKS.release) },
            )
        },
    ) {
        item(key = "developer") {
            SettingsGroup(title = stringResource(CoreR.string.about_developer)) {
                AboutDeveloperRow(
                    stringResource(CoreR.string.developer_name),
                    stringResource(CoreR.string.developer_profile),
                    painterResource(R.drawable.developer_avatar),
                    open,
                    { openLink(context, DEVELOPER_URL) },
                )
            }
        }
        item(key = "credits") {
            SettingsGroup(title = stringResource(CoreR.string.about_credits)) {
                AboutLinkRow(
                    stringResource(CoreR.string.about_source_code),
                    stringResource(CoreR.string.about_source_code_summary),
                    open,
                    { openLink(context, LINKS.source) },
                    icon = painterResource(CoreR.drawable.ic_github),
                    index = 0,
                    count = 5,
                )
                AboutLinkRow(
                    stringResource(CoreR.string.about_issues),
                    stringResource(CoreR.string.about_issues_summary),
                    open,
                    { openLink(context, LINKS.issues) },
                    icon = painterResource(CoreR.drawable.ic_alert_circle),
                    index = 1,
                    count = 5,
                )
                AboutLinkRow(
                    stringResource(CoreR.string.privacy_policy),
                    stringResource(CoreR.string.about_privacy_summary),
                    open,
                    { openLink(context, LINKS.privacy) },
                    icon = painterResource(CoreR.drawable.ic_shield_check),
                    index = 2,
                    count = 5,
                )
                AboutLinkRow(
                    stringResource(CoreR.string.about_findroid),
                    stringResource(CoreR.string.about_findroid_summary),
                    open,
                    { openLink(context, FINDROID_URL) },
                    icon = painterResource(CoreR.drawable.ic_info),
                    index = 3,
                    count = 5,
                )
                AboutLinkRow(
                    stringResource(CoreR.string.about_open_source),
                    stringResource(CoreR.string.about_open_source_summary),
                    open,
                    openLicenses,
                    icon = painterResource(CoreR.drawable.ic_library),
                    index = 4,
                    count = 5,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LicensesPage(onBack: () -> Unit) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val libraries by produceLibraries(R.raw.aboutlibraries)
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(CoreR.string.about_open_source)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            painterResource(CoreR.drawable.ic_arrow_left),
                            contentDescription = stringResource(CoreR.string.back),
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LibrariesContainer(libraries, Modifier.fillMaxSize(), contentPadding = padding)
    }
}

@Composable
@PreviewScreenSizes
private fun AboutPagePreview() {
    KanapTheme { AboutPage(onBack = {}, openLicenses = {}) }
}
