package app.kanap.ui.setup

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.ui.components.IconAction
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.theme.KanapTheme
import app.kit.theme.Space
import coil3.compose.AsyncImage

@Composable
fun RootLayout(content: @Composable BoxScope.() -> Unit) {
    val safePadding = rememberSafePadding()

    Box(
        modifier =
            Modifier.fillMaxSize()
                .padding(
                    start = safePadding.start,
                    top = safePadding.top,
                    end = safePadding.end,
                    bottom = safePadding.bottom,
                ),
        content = content,
    )
}

@Composable
internal fun BackButton(onClick: () -> Unit, contentDescription: String? = null) {
    IconButton(
        shapes = IconButtonDefaults.shapes(),
        onClick = onClick,
        modifier = Modifier.padding(start = 8.dp),
    ) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_arrow_left),
            contentDescription = contentDescription,
        )
    }
}

@Composable
internal fun BoxScope.ChangeServerButton(onClick: () -> Unit) {
    IconAction(
        icon = CoreR.drawable.ic_server,
        label = stringResource(CoreR.string.home_choose_server),
        onClick = onClick,
        modifier = Modifier.align(Alignment.TopEnd).padding(end = 8.dp),
    )
}

@Composable
internal fun ColumnScope.SetupHeader(title: String) {
    Image(
        painter = painterResource(id = CoreR.drawable.ic_banner),
        contentDescription = null,
        modifier = Modifier.width(250.dp).align(Alignment.CenterHorizontally),
    )
    Spacer(modifier = Modifier.height(32.dp))
    Text(
        text = title,
        modifier = Modifier.semantics { heading() },
        style = MaterialTheme.typography.headlineMediumEmphasized,
    )
}

@Composable
internal fun SetupMessage(
    title: String,
    text: String,
    secondaryLabel: String,
    onSecondaryClick: () -> Unit,
    primaryLabel: String,
    onPrimaryClick: () -> Unit,
    notice: String? = null,
    picture: @Composable () -> Unit,
) {
    RootLayout {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier =
                Modifier.align(Alignment.Center)
                    .padding(horizontal = 24.dp)
                    .verticalScroll(rememberScrollState()),
        ) {
            picture()
            Text(text = title, style = MaterialTheme.typography.headlineSmall)
            listOfNotNull(text, notice).forEach {
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
            Column(modifier = Modifier.widthIn(max = 480.dp)) {
                OutlinedButton(
                    shapes = ButtonDefaults.shapes(),
                    onClick = onSecondaryClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = secondaryLabel)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    shapes = ButtonDefaults.shapes(),
                    onClick = onPrimaryClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(text = primaryLabel)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LoadingButton(
    text: String,
    onClick: () -> Unit,
    isLoading: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box {
        if (isLoading) {
            LoadingIndicator(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f),
                modifier = Modifier.size(24.dp).align(Alignment.CenterStart).offset(x = 8.dp),
            )
        }
        Button(
            onClick = onClick,
            shapes = ButtonDefaults.shapes(),
            enabled = !isLoading,
            modifier = modifier,
        ) {
            Text(text = text)
        }
    }
}

@Composable
@Preview
private fun LoadingButtonPreview() {
    KanapTheme { LoadingButton(text = "Connect", onClick = {}, isLoading = true) }
}

@Composable
fun DiscoveredServerItem(name: String, modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Column(modifier = modifier.width(64.dp)) {
        Card(onClick = onClick, modifier = Modifier.size(64.dp)) {
            Box(modifier = Modifier.fillMaxSize()) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_server),
                    contentDescription = null,
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
@Preview
private fun DiscoveredServerItemPreview() {
    KanapTheme { DiscoveredServerItem(name = "Jellyfin Server") }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ServerItem(
    name: String,
    address: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val haptics = LocalHapticFeedback.current

    OutlinedCard(
        modifier =
            modifier
                .clip(CardDefaults.outlinedShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLongClick()
                    },
                ),
    ) {
        Row(modifier = Modifier.padding(start = 24.dp, top = 16.dp, end = 16.dp, bottom = 16.dp)) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_server),
                contentDescription = null,
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            Spacer(modifier = Modifier.width(24.dp))
            Column {
                Text(text = name, style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodyMedium,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
@Preview
private fun ServerItemPreview() {
    KanapTheme { ServerItem(name = "Jellyfin Server", address = "http://192.168.0.10:8096") }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun UserItem(
    name: String,
    modifier: Modifier = Modifier,
    image: String? = null,
    index: Int = 0,
    onClick: () -> Unit = {},
    onLongClick: (() -> Unit)? = null,
) {
    val haptics = LocalHapticFeedback.current
    val shape =
        when (index % 3) {
            0 -> MaterialShapes.Cookie9Sided
            1 -> MaterialShapes.Cookie6Sided
            else -> MaterialShapes.Cookie4Sided
        }.toShape()
    var hasImage by remember(image) { mutableStateOf(image != null) }

    UserTile(
        name = name,
        shape = shape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier =
            modifier
                .clip(MaterialTheme.shapes.large)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick =
                        onLongClick?.let {
                            {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                it()
                            }
                        },
                ),
    ) {
        Text(
            text = name.take(1).uppercase(),
            modifier = Modifier.clearAndSetSemantics {},
            color = MaterialTheme.colorScheme.onSecondaryContainer,
            style = MaterialTheme.typography.displayMediumEmphasized,
        )
        if (hasImage) {
            AsyncImage(
                model = image,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                onError = { hasImage = false },
                contentScale = ContentScale.Crop,
            )
        }
    }
}

@Composable
fun AddUserItem(onClick: () -> Unit) {
    UserTile(
        name = stringResource(CoreR.string.users_add),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.clip(MaterialTheme.shapes.large).clickable(onClick = onClick),
    ) {
        Icon(painter = painterResource(CoreR.drawable.ic_plus), contentDescription = null)
    }
}

@Composable
private fun UserTile(
    name: String,
    shape: Shape,
    color: Color,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(
        modifier = modifier.padding(Space.S8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        Box(
            modifier = Modifier.size(112.dp).clip(shape).background(color),
            contentAlignment = Alignment.Center,
            content = content,
        )
        Text(
            text = name,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.titleMediumEmphasized,
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun UserItemPreview() {
    KanapTheme { UserItem(name = "Bob") }
}
