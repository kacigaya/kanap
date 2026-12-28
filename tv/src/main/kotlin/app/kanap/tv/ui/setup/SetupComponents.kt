package app.kanap.tv.ui.setup

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.User
import app.kanap.preview.dummyDiscoveredServer
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyUser
import app.kanap.tv.ui.components.DecorativeIcon
import app.kanap.tv.ui.components.KanapTheme
import app.kanap.tv.ui.components.UserAvatar
import app.kanap.tv.ui.components.focusBorder
import app.kanap.tv.ui.components.surfaceColors
import app.kit.theme.Space

@Composable
fun SetupScreen(@StringRes title: Int, content: @Composable ColumnScope.() -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth().align(Alignment.Center),
        ) {
            Text(text = stringResource(title), style = MaterialTheme.typography.displayMedium)
            content()
        }
    }
}

@Composable
fun LoadingButtonContent(text: String, isLoading: Boolean) {
    Box(modifier = Modifier.fillMaxWidth()) {
        if (isLoading) {
            CircularProgressIndicator(
                color = LocalContentColor.current,
                modifier = Modifier.size(24.dp).align(Alignment.CenterStart),
            )
        }
        Text(text = text, modifier = Modifier.align(Alignment.Center))
    }
}

@Composable
fun DiscoveredServerItem(name: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(modifier = modifier.width(80.dp)) {
        Surface(
            onClick = onClick,
            colors = surfaceColors(Color(0xFF132026)),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
            border = focusBorder(RoundedCornerShape(16.dp)),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        ) {
            DecorativeIcon(
                icon = CoreR.drawable.ic_server,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center),
            )
        }
        Spacer(modifier = Modifier.height(Space.S8))
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            maxLines = 1,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
@Preview
private fun DiscoveredServerItemPreview() {
    KanapTheme { DiscoveredServerItem(dummyServer.name) }
}

@Composable
fun ServerItem(
    name: String,
    address: String,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    Surface(
        onClick = onClick,
        onLongClick = onLongClick,
        colors = surfaceColors(Color(0xFF132026)),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        border = focusBorder(RoundedCornerShape(16.dp)),
        modifier = Modifier.width(270.dp).height(115.dp),
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                modifier =
                    Modifier.fillMaxHeight()
                        .align(Alignment.Center)
                        .padding(
                            vertical = Space.S24,
                            horizontal = Space.S16,
                        ),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFFBDBDBD),
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Preview
@Composable
private fun ServerItemPreview() {
    KanapTheme {
        ServerItem(name = dummyDiscoveredServer.name, address = dummyDiscoveredServer.address)
    }
}

@Composable
fun UserItem(
    user: User,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    baseUrl: String = "",
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.width(120.dp)) {
        UserAvatar(
            user = user,
            baseUrl = baseUrl,
            iconSize = 48.dp,
            onClick = onClick,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(Space.S16))
        Text(text = user.name, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview
@Composable
private fun UserComponentPreview() {
    KanapTheme { UserItem(user = dummyUser) }
}
