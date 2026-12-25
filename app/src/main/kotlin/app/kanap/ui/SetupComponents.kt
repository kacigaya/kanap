package app.kanap.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kit.theme.Space
import coil3.compose.AsyncImage

fun Modifier.backgroundGradient(colors: List<Color>) = drawBehind {
    drawRect(
        brush =
            Brush.radialGradient(
                colors = colors,
                center = Offset(size.width / 2, size.width / -1.2f),
                radius = size.width,
            ),
    )
}

@Composable
fun RootLayout(padding: PaddingValues = PaddingValues(), content: @Composable BoxScope.() -> Unit) {
    val safePadding = rememberSafePadding()

    val safePaddingValues =
        PaddingValues(
            start = safePadding.start,
            top = safePadding.top,
            end = safePadding.end,
            bottom = safePadding.bottom,
        )

    Box(modifier = Modifier.fillMaxSize().padding(safePaddingValues + padding), content = content)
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

    Column(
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
                )
                .padding(Space.S8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        Box(
            modifier =
                Modifier.size(UserImageSize)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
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
        UserName(name)
    }
}

@Composable
fun AddUserItem(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier =
            modifier
                .clip(MaterialTheme.shapes.large)
                .clickable(onClick = onClick)
                .padding(Space.S8),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        Box(
            modifier =
                Modifier.size(UserImageSize)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(painter = painterResource(CoreR.drawable.ic_plus), contentDescription = null)
        }
        UserName(stringResource(CoreR.string.users_add))
    }
}

@Composable
private fun UserName(name: String) {
    Text(
        text = name,
        textAlign = TextAlign.Center,
        overflow = TextOverflow.Ellipsis,
        maxLines = 1,
        style = MaterialTheme.typography.titleMediumEmphasized,
    )
}

private val UserImageSize = 112.dp

@Composable
@Preview(showBackground = true)
private fun UserItemPreview() {
    KanapTheme { UserItem(name = "Bob") }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerBottomSheet(
    name: String,
    address: String,
    onAddresses: () -> Unit,
    onRemoveServer: () -> Unit,
    onDismissRequest: () -> Unit,
    sheetState: SheetState,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest, sheetState = sheetState) {
        Column(verticalArrangement = Arrangement.spacedBy(Space.S16)) {
            ServerItem(
                name = name,
                address = address,
                modifier = Modifier.padding(horizontal = Space.S16).fillMaxWidth(),
            )
            Column {
                ServerBottomSheetItem(
                    icon = painterResource(CoreR.drawable.ic_globe),
                    text = stringResource(CoreR.string.addresses),
                    onClick = onAddresses,
                )
                ServerBottomSheetItem(
                    icon = painterResource(CoreR.drawable.ic_trash),
                    text = stringResource(CoreR.string.remove_server_dialog),
                    onClick = onRemoveServer,
                )
            }
        }
    }
}

@Composable
private fun ServerBottomSheetItem(
    icon: Painter,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().clickable(onClick = onClick).padding(Space.S16),
    ) {
        Icon(painter = icon, contentDescription = null)
        Spacer(Modifier.width(Space.S16))
        Text(text = text)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview
@Composable
private fun ServerBottomSheetPreview() {
    KanapTheme {
        ServerBottomSheet(
            name = "Jellyfin Server",
            address = "http://192.168.0.10:8096",
            onAddresses = {},
            onRemoveServer = {},
            onDismissRequest = {},
            sheetState = rememberBottomSheetState(initialValue = SheetValue.Expanded),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ServerBottomSheetItemPreview() {
    KanapTheme {
        ServerBottomSheetItem(
            icon = painterResource(CoreR.drawable.ic_globe),
            text = stringResource(CoreR.string.addresses),
            onClick = {},
        )
    }
}
