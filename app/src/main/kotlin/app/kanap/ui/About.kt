package app.kanap.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import app.kanap.BuildConfig
import app.kanap.R
import app.kanap.core.R as CoreR
import app.kit.theme.Space
import app.kit.ui.AboutDeveloperRow
import app.kit.ui.ProjectLinks
import app.kit.ui.SettingsGroup
import app.kit.ui.openLink
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer

private val LINKS = ProjectLinks("https://github.com/kacigaya/kanap", BuildConfig.VERSION_NAME)
private const val DEVELOPER_URL = "https://github.com/kacigaya"
private const val FINDROID_URL = "https://github.com/jarnedemeulemeester/findroid"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AboutPage(
    onBack: () -> Unit,
    openLicenses: () -> Unit,
    versionName: String = BuildConfig.VERSION_NAME,
    versionCode: Int = BuildConfig.VERSION_CODE,
) {
    val context = LocalContext.current
    val open = painterResource(CoreR.drawable.ic_arrow_right)
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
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

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            CollapsingTopBar(
                title = stringResource(CoreR.string.about),
                onBack = onBack,
                scrollBehavior = scrollBehavior,
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = Space.S24) + padding,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item(key = "app") {
                Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                    Text(
                        text = stringResource(CoreR.string.app_name),
                        style = MaterialTheme.typography.headlineSmallEmphasized,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(Space.S12),
                        itemVerticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text =
                                stringResource(
                                    CoreR.string.about_version,
                                    versionName,
                                    versionCode,
                                ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        FilledTonalButton(
                            onClick = { openLink(context, LINKS.release) },
                            shapes = ButtonDefaults.shapes(),
                            contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        ) {
                            Icon(
                                painter = open,
                                contentDescription = null,
                                modifier = Modifier.size(ButtonDefaults.IconSize),
                            )
                            Spacer(modifier = Modifier.width(ButtonDefaults.IconSpacing))
                            Text(text = stringResource(CoreR.string.about_whats_new))
                        }
                    }
                }
            }
            item(key = "developer") {
                AboutGroup(title = stringResource(CoreR.string.about_developer)) {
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
                AboutGroup(
                    title = stringResource(CoreR.string.about_credits),
                    modifier = Modifier.padding(bottom = Space.S24),
                ) {
                    credits.forEachIndexed { index, credit ->
                        CreditRow(credit = credit, index = index, count = credits.size)
                    }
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
private fun AboutGroup(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier.widthIn(max = 640.dp)) {
        Text(
            text = title,
            modifier = Modifier.padding(top = Space.S24, bottom = Space.S8).semantics { heading() },
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.titleSmallEmphasized,
        )
        SettingsGroup(content = content)
    }
}

@Composable
private fun CreditRow(credit: Credit, index: Int, count: Int) {
    SegmentedListItem(
        onClick = credit.onClick,
        shapes = ListItemDefaults.segmentedShapes(index = index, count = count),
        verticalAlignment = Alignment.CenterVertically,
        leadingContent = {
            Icon(
                painter = painterResource(credit.icon),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        supportingContent = { Text(text = stringResource(credit.summary)) },
        trailingContent = {
            Icon(
                painter = painterResource(CoreR.drawable.ic_arrow_right),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        },
        colors =
            ListItemDefaults.segmentedColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
            ),
    ) {
        Text(text = stringResource(credit.title), style = MaterialTheme.typography.titleMedium)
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
                    IconButton(shapes = IconButtonDefaults.shapes(), onClick = onBack) {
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
