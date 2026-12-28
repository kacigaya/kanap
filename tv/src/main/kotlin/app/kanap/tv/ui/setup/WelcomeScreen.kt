package app.kanap.tv.ui.setup

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Button
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.OutlinedButton
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.tv.ui.components.DecorativeIcon
import app.kanap.tv.ui.components.KanapTheme
import app.kit.theme.Space

@Composable
fun WelcomeScreen(onContinueClick: () -> Unit) {
    val uriHandler = LocalUriHandler.current

    WelcomeScreenLayout(
        onContinueClick = onContinueClick,
        onLearnMoreClick = { uriHandler.openUri("https://jellyfin.org/") },
    )
}

@Composable
private fun WelcomeScreenLayout(onContinueClick: () -> Unit, onLearnMoreClick: () -> Unit) {
    val focusRequester = remember { FocusRequester() }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.Center),
        ) {
            DecorativeIcon(
                icon = CoreR.drawable.ic_banner,
                tint = Color.Unspecified,
                modifier = Modifier.width(250.dp),
            )
            Spacer(modifier = Modifier.height(Space.S16))
            Text(
                text = stringResource(CoreR.string.welcome),
                style = MaterialTheme.typography.displayMedium,
            )
            Spacer(modifier = Modifier.height(Space.S24))
            Text(
                text = stringResource(CoreR.string.welcome_text),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(Space.S32))
            OutlinedButton(onClick = onLearnMoreClick) {
                Text(text = stringResource(CoreR.string.welcome_btn_learn_more))
            }
            Spacer(modifier = Modifier.height(Space.S16))
            Button(
                onClick = onContinueClick,
                modifier = Modifier.focusRequester(focusRequester),
            ) {
                Text(text = stringResource(CoreR.string.welcome_btn_continue))
            }
        }
    }

    LaunchedEffect(true) { focusRequester.requestFocus() }
}

@Preview(device = "id:tv_1080p")
@Composable
private fun WelcomeScreenLayoutPreview() {
    KanapTheme { WelcomeScreenLayout(onContinueClick = {}, onLearnMoreClick = {}) }
}
