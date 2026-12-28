package app.kanap.tv.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.tv.material3.Border
import androidx.tv.material3.ClickableSurfaceDefaults
import androidx.tv.material3.ClickableSurfaceScale
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Surface
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.User
import app.kit.theme.Space
import coil3.compose.AsyncImage
import org.jellyfin.sdk.model.api.ImageType

@Composable
fun focusBorder(shape: Shape, border: Border = Border.None) =
    ClickableSurfaceDefaults.border(
        border = border,
        focusedBorder = Border(BorderStroke(4.dp, Color.White), shape = shape),
    )

@Composable
fun surfaceColors(color: Color) =
    ClickableSurfaceDefaults.colors(
        containerColor = color,
        focusedContainerColor = color,
        disabledContainerColor = color,
    )

@Composable
fun DecorativeIcon(
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
) {
    Icon(
        painter = painterResource(id = icon),
        contentDescription = null,
        modifier = modifier,
        tint = tint,
    )
}

@Composable
fun OptionItem(
    text: String,
    onClick: () -> Unit,
    enabled: Boolean = true,
    control: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = ClickableSurfaceDefaults.shape(shape = RoundedCornerShape(4.dp)),
        colors = surfaceColors(Color.Transparent),
        border = focusBorder(RoundedCornerShape(10.dp)),
        scale = ClickableSurfaceScale.None,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(Space.S4),
        ) {
            control()
            Spacer(modifier = Modifier.width(Space.S16))
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun UserAvatar(
    user: User?,
    baseUrl: String?,
    iconSize: Dp,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Surface(
        onClick = onClick,
        colors = surfaceColors(Color.Transparent),
        border =
            focusBorder(
                shape = CircleShape,
                border = Border(BorderStroke(1.dp, Color.White), shape = CircleShape),
            ),
        shape = ClickableSurfaceDefaults.shape(shape = CircleShape),
        modifier = modifier.aspectRatio(1f),
    ) {
        DecorativeIcon(
            icon = CoreR.drawable.ic_user,
            tint = Color.White,
            modifier = Modifier.size(iconSize).align(Alignment.Center),
        )
        user?.let {
            AsyncImage(
                model = "$baseUrl/users/${user.id}/Images/${ImageType.PRIMARY}",
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
