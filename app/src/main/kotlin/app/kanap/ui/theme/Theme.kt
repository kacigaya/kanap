package app.kanap.ui.theme

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontWeight
import app.kanap.KanapBrand
import app.kit.theme.KitTheme
import app.kit.theme.ThemeMode

@Composable
fun KanapTheme(
    dynamicColor: Boolean = true,
    themeMode: ThemeMode = ThemeMode.System,
    content: @Composable () -> Unit,
) {
    KitTheme(KanapBrand, themeMode = themeMode, dynamicColor = dynamicColor) {
        val typography = MaterialTheme.typography
        val boldLabels =
            remember(typography) {
                typography.copy(
                    labelLarge = typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    labelLargeEmphasized =
                        typography.labelLargeEmphasized.copy(fontWeight = FontWeight.Bold),
                )
            }
        MaterialTheme(typography = boldLabels) {
            CompositionLocalProvider(
                LocalContentColor provides MaterialTheme.colorScheme.onBackground,
                content = content,
            )
        }
    }
}
