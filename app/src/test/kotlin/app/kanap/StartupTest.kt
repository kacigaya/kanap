package app.kanap

import android.provider.Settings
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import app.kanap.core.R as CoreR
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class StartupTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    @Before
    fun setDeviceId() {
        Settings.Secure.putString(rule.activity.contentResolver, Settings.Secure.ANDROID_ID, "test")
    }

    @Test
    fun setupOpensAScreenWithItsOwnViewModel() {
        val welcome = rule.activity.getString(CoreR.string.welcome)
        rule.waitUntil(10_000) {
            rule.onAllNodesWithText(welcome).fetchSemanticsNodes().isNotEmpty()
        }
        rule.mainClock.autoAdvance = false
        rule
            .onNodeWithText(rule.activity.getString(CoreR.string.welcome_btn_continue))
            .performClick()
        rule.mainClock.advanceTimeBy(1_000)
        rule.onNodeWithText(rule.activity.getString(CoreR.string.servers_no_servers)).assertExists()
    }
}
