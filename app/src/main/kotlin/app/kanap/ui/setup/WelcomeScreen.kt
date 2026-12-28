package app.kanap.ui.setup

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.ui.theme.KanapTheme

@Composable
fun WelcomeScreen(onContinueClick: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    SetupMessage(
        title = stringResource(CoreR.string.welcome),
        text = stringResource(CoreR.string.welcome_text),
        secondaryLabel = stringResource(CoreR.string.welcome_btn_learn_more),
        onSecondaryClick = { uriHandler.openUri("https://jellyfin.org/") },
        primaryLabel = stringResource(CoreR.string.welcome_btn_continue),
        onPrimaryClick = onContinueClick,
    ) {
        Image(
            painter = painterResource(id = CoreR.drawable.ic_banner),
            contentDescription = null,
            modifier = Modifier.width(250.dp),
        )
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@PreviewScreenSizes
@Composable
private fun WelcomeScreenPreview() {
    KanapTheme { WelcomeScreen(onContinueClick = {}) }
}
