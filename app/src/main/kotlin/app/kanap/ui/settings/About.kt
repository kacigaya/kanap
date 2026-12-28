package app.kanap.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import app.kanap.BuildConfig
import app.kanap.R
import app.kanap.core.R as CoreR
import app.kanap.ui.theme.KanapTheme
import app.kit.ui.AboutDeveloperRow
import app.kit.ui.AboutLinkRow
import app.kit.ui.AboutScreen
import app.kit.ui.AboutWhatsNewButton
import app.kit.ui.ProjectLinks
import app.kit.ui.SettingsGroup
import app.kit.ui.openLink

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
    val credits =
        listOf(
            Credit(
                CoreR.string.about_source_code,
                CoreR.string.about_source_code_summary,
                CoreR.drawable.ic_github,
            ) {
                openLink(context, LINKS.source)
            },
            Credit(
                CoreR.string.about_issues,
                CoreR.string.about_issues_summary,
                CoreR.drawable.ic_alert_circle,
            ) {
                openLink(context, LINKS.issues)
            },
            Credit(
                CoreR.string.privacy_policy,
                CoreR.string.about_privacy_summary,
                CoreR.drawable.ic_shield_check,
            ) {
                openLink(context, LINKS.privacy)
            },
            Credit(
                CoreR.string.about_findroid,
                CoreR.string.about_findroid_summary,
                CoreR.drawable.ic_info,
            ) {
                openLink(context, FINDROID_URL)
            },
            Credit(
                CoreR.string.about_open_source,
                CoreR.string.about_open_source_summary,
                CoreR.drawable.ic_library,
                openLicenses,
            ),
        )

    AboutScreen(
        title = stringResource(CoreR.string.about),
        appName = stringResource(CoreR.string.app_name),
        version = stringResource(CoreR.string.about_version, versionName, versionCode),
        backIcon = painterResource(CoreR.drawable.ic_arrow_left),
        backLabel = stringResource(CoreR.string.back),
        onBack = onBack,
        action = {
            AboutWhatsNewButton(
                label = stringResource(CoreR.string.about_whats_new),
                openIcon = open,
                onClick = { openLink(context, LINKS.release) },
            )
        },
        appIcon = painterResource(CoreR.drawable.ic_logo_glyph),
    ) {
        item(key = "developer") {
            SettingsGroup(title = stringResource(CoreR.string.about_developer)) {
                AboutDeveloperRow(
                    name = stringResource(CoreR.string.developer_name),
                    summary = stringResource(CoreR.string.developer_profile),
                    avatar = painterResource(R.drawable.developer_avatar),
                    openIcon = open,
                    onClick = { openLink(context, DEVELOPER_URL) },
                )
            }
        }
        item(key = "credits") {
            SettingsGroup(title = stringResource(CoreR.string.about_credits)) {
                credits.forEachIndexed { index, credit ->
                    AboutLinkRow(
                        title = stringResource(credit.title),
                        summary = stringResource(credit.summary),
                        openIcon = open,
                        onClick = credit.onClick,
                        icon = painterResource(credit.icon),
                        index = index,
                        count = credits.size,
                    )
                }
            }
        }
    }
}

private class Credit(
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int,
    @param:DrawableRes val icon: Int,
    val onClick: () -> Unit,
)

@Composable
@PreviewScreenSizes
private fun AboutPagePreview() {
    KanapTheme { AboutPage(onBack = {}, openLicenses = {}) }
}
