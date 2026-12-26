package app.kanap.ui

import android.provider.Settings
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import app.kanap.KanapApp
import app.kanap.core.R as CoreR
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class NavigationTest {
    @get:Rule val rule = createComposeRule()

    private val app = ApplicationProvider.getApplicationContext<KanapApp>()

    @Before
    fun setDeviceId() {
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ANDROID_ID, "test")
    }

    private fun open(offline: Boolean) {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            CompositionLocalProvider(LocalOfflineMode provides offline) {
                KanapTheme(dynamicColor = false) {
                    KanapRoot(hasServers = true, hasCurrentServer = true, hasCurrentUser = true)
                }
            }
        }
        rule.mainClock.advanceTimeBy(1_000)
    }

    private fun tab(title: Int) =
        rule.onNode(hasContentDescription(app.getString(title)) and isSelectable())

    private fun tap(title: Int) {
        tab(title).performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
    }

    @Test
    fun tabOpensItsScreen() {
        open(offline = false)
        tab(CoreR.string.title_home).assertIsSelected()
        tap(CoreR.string.title_explore)
        tab(CoreR.string.title_explore).assertIsSelected()
        rule.onNodeWithText(app.getString(CoreR.string.seerr_connect_title)).assertExists()
    }

    @Test
    fun offlineShowsOnlyHomeAndDownloads() {
        open(offline = true)
        tab(CoreR.string.title_home).assertExists()
        tab(CoreR.string.title_download).assertExists()
        tab(CoreR.string.title_media).assertDoesNotExist()
        tab(CoreR.string.title_explore).assertDoesNotExist()
    }

    @Test
    fun searchHidesTheBar() {
        open(offline = false)
        tap(CoreR.string.title_media)
        tap(CoreR.string.title_media)
        tab(CoreR.string.title_home).assertDoesNotExist()
    }

    private fun openSettings() {
        rule.onNodeWithContentDescription(app.getString(CoreR.string.title_settings)).performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription(app.getString(CoreR.string.back)).assertExists()
    }

    @Test
    fun phoneHidesTheBarOnADetailPage() {
        open(offline = false)
        openSettings()
        tab(CoreR.string.title_home).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w900dp-h600dp-xhdpi")
    fun tabletKeepsTheRailAndItsTabReturnsToTheRoot() {
        open(offline = false)
        openSettings()
        val home = rule.onNode(hasText(app.getString(CoreR.string.title_home)) and isSelectable())
        home.assertIsSelected()
        home.performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithContentDescription(app.getString(CoreR.string.back)).assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w900dp-h600dp-xhdpi")
    fun homeSearchOpensOverAMediaDetailPage() {
        open(offline = false)
        val railTab = { title: Int ->
            rule.onNode(hasText(app.getString(title)) and isSelectable())
        }
        val settle = {
            rule.waitForIdle()
            rule.mainClock.advanceTimeBy(1_000)
        }
        railTab(CoreR.string.title_media).performClick()
        settle()
        rule.onNodeWithText(app.getString(CoreR.string.title_favorite)).performClick()
        settle()
        railTab(CoreR.string.title_home).performClick()
        settle()
        rule.onNodeWithContentDescription(app.getString(CoreR.string.search)).performClick()
        settle()
        rule.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).assertExists()
    }
}
