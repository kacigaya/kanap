package app.kanap

import android.content.Intent
import android.provider.Settings
import android.view.View
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.R as Media3R
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import app.kanap.ui.player.PlayerPanel
import java.util.UUID
import org.junit.Assert.assertEquals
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
    fun panelChangesTheSpeedBesideASmallerPicture() {
        launch().use { scenario ->
            scenario.onActivity { it.openPanel(PlayerPanel.SPEED) }
            rule.onNodeWithContentDescription("Faster").performClick()
            rule.onNodeWithText("1.25×").assertIsDisplayed()
            rule.onNodeWithContentDescription("Speed").performSemanticsAction(
                SemanticsActions.SetProgress,
            ) {
                it(1.5f)
            }
            rule.onNodeWithText("1.5×").assertIsDisplayed()
            scenario.onActivity {
                assertEquals(1.5f, it.viewModel.player.playbackParameters.speed)
                assertTrue(it.picture.scaleX < 0.7f)
                assertEquals(0, it.binding.playerView.controllerShowTimeoutMs)
            }

            rule.onNodeWithContentDescription("Close").performClick()
            rule.waitForIdle()
            scenario.onActivity {
                assertEquals(1f, it.picture.scaleX)
                assertTrue(it.binding.playerView.controllerShowTimeoutMs > 0)
            }
        }
    }

    @Test
    fun lockClosesThePanel() {
        launch().use { scenario ->
            scenario.onActivity { it.openPanel(PlayerPanel.SPEED) }
            rule.onNodeWithText("1×").assertExists()

            scenario.onActivity { it.setLocked(true) }
            rule.waitForIdle()

            rule.onNodeWithText("1×").assertDoesNotExist()
            scenario.onActivity {
                assertTrue(isControlsLocked)
                assertEquals(1f, it.picture.scaleX)
            }
        }
    }

    @Test
    fun panelKeepsSubtitlesInsideAWidePicture() {
        launch().use { scenario ->
            scenario.onActivity { (it.picture as AspectRatioFrameLayout).setAspectRatio(4f) }
            rule.waitForIdle()
            scenario.onActivity { it.openPanel(PlayerPanel.SUBTITLES) }
            rule.waitForIdle()
            scenario.onActivity { assertEquals(it.picture.top, it.subtitles.paddingTop) }
            scenario.onActivity { assertTrue(it.subtitles.paddingTop > 0) }

            scenario.onActivity { it.closePanel() }
            rule.waitForIdle()
            scenario.onActivity { assertEquals(0, it.subtitles.paddingTop) }
        }
    }

    private val PlayerActivity.subtitles: View
        get() = binding.playerView.subtitleView!!

    private val PlayerActivity.picture: View
        get() = binding.playerView.findViewById(Media3R.id.exo_content_frame)
}
