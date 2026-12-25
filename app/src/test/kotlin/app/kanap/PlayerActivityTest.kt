package app.kanap

import android.content.Intent
import android.provider.Settings
import android.view.View
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.core.view.isVisible
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w848dp-h392dp-land-xxhdpi")
class PlayerActivityTest {
    @get:Rule val rule = createEmptyComposeRule()

    private val app = ApplicationProvider.getApplicationContext<KanapApp>()

    @Before
    fun setDeviceId() {
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ANDROID_ID, "test")
    }

    private fun launch(): ActivityScenario<PlayerActivity> =
        ActivityScenario.launch(
            Intent(app, PlayerActivity::class.java)
                .putExtra("itemId", UUID(0, 1).toString())
                .putExtra("itemKind", "Movie"),
        )

    @Test
    fun controlsWorkInsideThePlayerView() {
        launch().use { scenario ->
            scenario.onActivity { it.binding.playerView.showController() }
            rule.onNodeWithContentDescription("Play").performClick()
            scenario.onActivity {
                assertTrue(it.viewModel.player.playWhenReady)
                assertTrue(it.binding.playerView.isControllerFullyVisible)
            }
        }
    }

    @Test
    fun lockHidesTheControls() {
        launch().use { scenario ->
            scenario.onActivity { activity ->
                val controls = activity.findViewById<View>(R.id.player_controls)
                val unlock = activity.findViewById<View>(R.id.btn_unlock)
                assertTrue(controls.isVisible)
                assertFalse(activity.findViewById<View>(R.id.locked_player_view).isVisible)
                unlock.performClick()
                assertTrue(controls.isVisible)
                assertFalse(isControlsLocked)
            }
        }
    }

    @Test
    fun optionsSheetChangesTheSpeed() {
        launch().use { scenario ->
            scenario.onActivity { it.openOptions() }
            rule.onNodeWithText("1×").assertIsSelected()
            rule.onNodeWithText("1.5×").performClick()
            rule.onNodeWithText("1.5×").assertIsSelected()
            scenario.onActivity {
                assertEquals(1.5f, it.viewModel.player.playbackParameters.speed)
            }
        }
    }
}
