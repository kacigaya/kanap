package app.kanap.ui.settings

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import app.kanap.R
import app.kanap.core.R as CoreR
import app.kanap.ui.LicenseRoute
import app.kit.ui.LicenseDetails
import app.kit.ui.LicenseEntry
import app.kit.ui.LicenseGroup
import app.kit.ui.LicenseSearch
import app.kit.ui.LicenseTextScreen
import app.kit.ui.LicensesScreen
import app.kit.ui.openLink
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.entity.License
import com.mikepenz.aboutlibraries.util.withJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val PARAGRAPH_BREAK = Regex("\\n\\s*\\n")

private var cachedLibraries: Libs? = null

@Composable
internal fun LicensesPage(onBack: () -> Unit, openLicense: (LicenseRoute) -> Unit) {
    val libraries = loadLibraries() ?: return
    LicensesScreenLayout(libraries = libraries, onBack = onBack, openLicense = openLicense)
}

@Composable
internal fun LicensesScreenLayout(
    libraries: Libs,
    onBack: () -> Unit,
    openLicense: (LicenseRoute) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val components = remember(libraries) { libraries.byLicense() }
    val countLabel = { count: Int ->
        resources.getQuantityString(CoreR.plurals.licenses_components, count, count)
    }

    LicensesScreen(
        title = stringResource(CoreR.string.about_open_source),
        groups =
            components.map { (license, entries) ->
                LicenseGroup(
                    license = license,
                    entries = entries,
                    summary =
                        libraries
                            .license(license)
                            ?.let { summaryOf(it) }
                            ?.let { stringResource(it) },
                )
            },
        onOpen = { group, entry ->
            val license = libraries.license(group.license)
            if (license?.licenseContent.isNullOrBlank()) {
                license?.url?.let { openLink(context, it) }
            } else {
                openLicense(LicenseRoute(component = entry.name, license = group.license))
            }
        },
        openIcon = painterResource(CoreR.drawable.ic_arrow_right),
        backIcon = painterResource(CoreR.drawable.ic_arrow_left),
        backLabel = stringResource(CoreR.string.back),
        onBack = onBack,
        subtitle = countLabel(libraries.libraries.size),
        search =
            LicenseSearch(
                label = stringResource(CoreR.string.licenses_search),
                icon = painterResource(CoreR.drawable.ic_search),
                clearLabel = stringResource(CoreR.string.seerr_clear_search),
                clearIcon = painterResource(CoreR.drawable.ic_x),
                results = countLabel,
                emptyTitle = stringResource(CoreR.string.no_search_results),
            ),
        details =
            LicenseDetails(
                icon = painterResource(CoreR.drawable.ic_chevron_down),
                readLabel = stringResource(CoreR.string.licenses_read),
            ),
    )
}

@Composable
internal fun LicenseTextPage(route: LicenseRoute, onBack: () -> Unit) {
    val libraries = loadLibraries() ?: return
    LicenseTextScreen(
        title = route.component,
        paragraphs =
            remember(libraries, route) {
                libraries
                    .license(route.license)
                    ?.licenseContent
                    .orEmpty()
                    .trim()
                    .split(PARAGRAPH_BREAK)
            },
        backIcon = painterResource(CoreR.drawable.ic_arrow_left),
        backLabel = stringResource(CoreR.string.back),
        onBack = onBack,
        subtitle = route.license,
    )
}

@Composable
private fun loadLibraries(): Libs? {
    val context = LocalContext.current
    val libraries by
        produceState(cachedLibraries) {
            value =
                value
                    ?: withContext(Dispatchers.IO) {
                            Libs.Builder().withJson(context, R.raw.aboutlibraries).build()
                        }
                        .also { cachedLibraries = it }
        }
    return libraries
}

internal fun Libs.byLicense(): Map<String, List<LicenseEntry>> =
    libraries
        .flatMap { library ->
            library.licenses.map {
                it.name to LicenseEntry(library.name, library.artifactVersion.orEmpty())
            }
        }
        .groupBy({ it.first }, { it.second })
        .toSortedMap()

private fun Libs.license(name: String): License? = licenses.firstOrNull { it.name == name }

@StringRes
private fun summaryOf(license: License): Int? =
    when {
        license.spdxId == "Apache-2.0" || license.spdxId == "MIT" ->
            CoreR.string.license_summary_notice
        license.spdxId == "OFL-1.1" -> CoreR.string.license_summary_font
        license.name.startsWith("GNU ") -> CoreR.string.license_summary_share
        else -> null
    }
