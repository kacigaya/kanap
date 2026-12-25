package app.kanap.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}
