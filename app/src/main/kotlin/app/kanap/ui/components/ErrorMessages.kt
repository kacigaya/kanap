package app.kanap.ui.components

import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import app.kanap.core.R as CoreR
import app.kanap.ui.theme.KanapTheme
import app.kit.ui.Banner
import app.kit.ui.StatusMessage

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ErrorMessage(
    onRetryClick: () -> Unit,
    onDetailsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    StatusMessage(
        title = stringResource(CoreR.string.load_error_title),
        modifier = modifier,
        icon = painterResource(CoreR.drawable.ic_server_off),
        body = stringResource(CoreR.string.load_error_text),
        actionLabel = stringResource(CoreR.string.retry),
        onAction = onRetryClick,
        iconShape = MaterialShapes.Cookie9Sided.toShape(),
        secondaryLabel = stringResource(CoreR.string.load_error_details),
        onSecondary = onDetailsClick,
    )
}

@Composable
@Preview(showBackground = true)
private fun ErrorMessagePreview() {
    KanapTheme { ErrorMessage(onRetryClick = {}, onDetailsClick = {}) }
}

@Composable
fun ErrorBanner(text: String?, onRetryClick: () -> Unit, modifier: Modifier = Modifier) {
    Banner(
        text = text ?: stringResource(CoreR.string.load_error_text),
        icon = painterResource(CoreR.drawable.ic_alert_circle),
        modifier = modifier,
        title = stringResource(CoreR.string.error_loading_data),
        error = true,
        actionLabel = stringResource(CoreR.string.retry),
        onAction = onRetryClick,
    )
}

@Composable
fun RevealErrorBanner(hasError: Boolean, firstVisibleItem: () -> Int, scrollToTop: () -> Unit) {
    LaunchedEffect(hasError) { if (hasError && firstVisibleItem() <= 1) scrollToTop() }
}

@Preview
@Composable
private fun ErrorBannerPreview() {
    KanapTheme { ErrorBanner(text = null, onRetryClick = {}) }
}
