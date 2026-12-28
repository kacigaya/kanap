package app.kanap.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import app.kanap.KanapApp
import app.kanap.R
import app.kanap.ui.settings.LicenseTextPage
import app.kanap.ui.settings.LicensesPage
import app.kanap.ui.settings.byLicense
import app.kanap.ui.theme.KanapTheme
import com.mikepenz.aboutlibraries.Libs
import com.mikepenz.aboutlibraries.util.withJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
class LicensesTest {
    @get:Rule val rule = createComposeRule()

    @Test
    fun everyLibraryIsListedWithALicenseThatOpens() {
        val context = ApplicationProvider.getApplicationContext<KanapApp>()
        val libraries = Libs.Builder().withJson(context, R.raw.aboutlibraries).build()
        val listed = libraries.byLicense().values.flatten().map { it.name }.toSet()

        assertTrue("kit-ui" in listed)
        assertEquals(libraries.libraries.map { it.name }.toSet(), listed)
        assertEquals(
            emptyList<String>(),
            libraries.licenses
                .filter { it.licenseContent.isNullOrBlank() && it.url.isNullOrBlank() }
                .map { it.name },
        )
    }

    @Test
    fun searchFindsALibraryAndOpensItsLicense() {
        val opened = mutableListOf<LicenseRoute>()
        rule.setContent {
            KanapTheme(dynamicColor = false) {
                LicensesPage(onBack = {}, openLicense = opened::add)
            }
        }

        rule.waitUntilAtLeastOneExists(hasSetTextAction(), TIMEOUT)
        rule.onNode(hasSetTextAction()).performTextInput("kit-ui")
        rule.onNodeWithText("1 open-source component").assertExists()
        rule.onNode(hasText("kit-ui") and !hasSetTextAction()).performClick()
        rule.onNodeWithText("Read license").performClick()

        rule.runOnIdle { assertEquals(listOf(LicenseRoute("kit-ui", GPL)), opened) }
    }

    @Test
    fun licensePageShowsTheWholeText() {
        rule.setContent {
            KanapTheme(dynamicColor = false) {
                LicenseTextPage(route = LicenseRoute("kit-ui", GPL), onBack = {})
            }
        }

        rule.waitUntilAtLeastOneExists(hasText("GNU GENERAL PUBLIC LICENSE", true), TIMEOUT)
        rule.onNodeWithText("END OF TERMS AND CONDITIONS", substring = true).assertExists()
    }
}

private const val GPL = "GNU General Public License v3.0 or later"
private const val TIMEOUT = 10_000L
