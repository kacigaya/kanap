package app.kanap.ui

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import app.kanap.KanapBrand
import app.kit.theme.KitTheme

@Composable
fun KanapTheme(dynamicColor: Boolean = true, content: @Composable () -> Unit) {
    KitTheme(KanapBrand, dynamicColor = dynamicColor) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onBackground,
            content = content,
        )
    }
}
