package app.kanap.tv.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.Icon
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.User
import app.kanap.preview.dummyDiscoveredServer
import app.kanap.preview.dummyServer
import app.kanap.preview.dummyUser
import app.kanap.tv.ui.components.KanapTheme
import app.kit.theme.Space
import coil3.compose.AsyncImage
import org.jellyfin.sdk.model.api.ImageType

@Composable
fun DiscoveredServerItem(name: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(modifier = modifier.width(80.dp)) {
        Surface(
            onClick = onClick,
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = Color(0xFF132026),
                    focusedContainerColor = Color(0xFF132026),
                ),
            shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
            border =
                ClickableSurfaceDefaults.border(
                    focusedBorder =
                        Border(BorderStroke(4.dp, Color.White), shape = RoundedCornerShape(16.dp)),
                ),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_server),
                contentDescription = null,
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
        colors =
            ClickableSurfaceDefaults.colors(
                containerColor = Color(0xFF132026),
                focusedContainerColor = Color(0xFF132026),
            ),
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(16.dp)),
        border =
            ClickableSurfaceDefaults.border(
                focusedBorder =
                    Border(
                        BorderStroke(4.dp, Color.White),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                    ),
            ),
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
    onClick: (User) -> Unit = {},
    baseUrl: String = "",
) {
    val context = LocalContext.current

    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = modifier.width(120.dp)) {
        Surface(
            onClick = { onClick(user) },
            colors =
                ClickableSurfaceDefaults.colors(
                    containerColor = Color.Transparent,
                    focusedContainerColor = Color.Transparent,
                ),
            border =
                ClickableSurfaceDefaults.border(
                    border = Border(BorderStroke(1.dp, Color.White), shape = CircleShape),
                    focusedBorder = Border(BorderStroke(4.dp, Color.White), shape = CircleShape),
                ),
            shape = ClickableSurfaceDefaults.shape(shape = CircleShape, focusedShape = CircleShape),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
        ) {
            Icon(
                painter = painterResource(id = CoreR.drawable.ic_user),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.width(48.dp).height(48.dp).align(Alignment.Center),
            )
            AsyncImage(
                model = "$baseUrl/users/${user.id}/Images/${ImageType.PRIMARY}",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
        Spacer(modifier = Modifier.height(Space.S16))
        Text(text = user.name, style = MaterialTheme.typography.titleMedium)
    }
}

@Preview
@Composable
private fun UserComponentPreview() {
    KanapTheme { UserItem(user = dummyUser) }
}
