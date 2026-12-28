package app.kanap.fixtures

import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import app.kanap.ui.components.LocalOfflineMode
import app.kanap.ui.theme.KanapTheme
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "en-rUS-w411dp-h891dp-xxhdpi")
abstract class ScreenshotTestBase(private val folder: String) {
    @get:Rule val rule = createComposeRule()

    protected fun capture(
        name: String,
        prepare: () -> Unit = {},
        content: @Composable () -> Unit,
    ) {
        rule.setContent {
            CompositionLocalProvider(LocalOfflineMode provides false) {
                KanapTheme(dynamicColor = false) { Surface { content() } }
            }
        }
        prepare()
        rule
            .onRoot()
            .captureRoboImage(
                "src/test/screenshots/$folder/$name.png",
                RoborazziOptions(
                    compareOptions =
                        RoborazziOptions.CompareOptions(
                            outputDirectoryPath = "build/outputs/roborazzi",
                            changeThreshold = 0.0001f,
                        ),
                ),
            )
    }
}
