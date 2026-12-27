package app.kanap.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import app.kanap.core.R as CoreR
import app.kanap.data.CollectionSection
import app.kanap.data.KanapBoxSet
import app.kanap.data.KanapEpisode
import app.kanap.data.KanapItem
import app.kanap.data.KanapMovie
import app.kanap.data.KanapSeason
import app.kanap.data.KanapShow
import app.kanap.data.isDownloaded
import app.kanap.preview.dummyEpisode
import app.kanap.preview.dummyMovie
import app.kanap.viewmodel.CollectionAction
import app.kit.theme.Space
import app.kit.ui.Banner
import app.kit.ui.StatusMessage
import coil3.compose.AsyncImage

@Composable
fun BaseDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.(contentPadding: PaddingValues) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().heightIn(max = 540.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column(modifier = Modifier.padding(top = Space.S24)) {
                Text(
                    text = title,
                    modifier = Modifier.padding(horizontal = Space.S24).fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(Space.S16))
                content(PaddingValues(horizontal = Space.S24))
            }
        }
    }
}

@Composable
fun BaseDialog(
    title: String,
    onDismiss: () -> Unit,
    negativeButton: @Composable () -> Unit,
    positiveButton: @Composable () -> Unit,
    content: @Composable ColumnScope.(contentPadding: PaddingValues) -> Unit,
) {
    BaseDialog(title = title, onDismiss = onDismiss) { contentPadding ->
        content(contentPadding)
        Spacer(modifier = Modifier.height(Space.S24))
        Row(
            modifier = Modifier.padding(horizontal = Space.S24).fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            negativeButton()
            positiveButton()
        }
        Spacer(modifier = Modifier.height(Space.S24))
    }
}

@Preview
@Composable
private fun BaseDialogPreview() {
    KanapTheme {
        BaseDialog(title = "Dialog Title", onDismiss = {}) {
            Box(modifier = Modifier.fillMaxSize().background(Color.Red))
        }
    }
}

@Preview
@Composable
private fun BaseDialogButtonsPreview() {
    KanapTheme {
        BaseDialog(
            title = "Dialog Title",
            negativeButton = { TextButton(onClick = {}) { Text(text = "Negative") } },
            positiveButton = { TextButton(onClick = {}) { Text(text = "Positive") } },
            onDismiss = {},
        ) {
            Box(modifier = Modifier.fillMaxSize().weight(1f, fill = false).background(Color.Red))
        }
    }
}

@Composable
fun ErrorDialog(exception: Throwable, onDismissRequest: () -> Unit) {
    val context = LocalContext.current

    Dialog(onDismissRequest = { onDismissRequest() }) {
        Card(
            modifier = Modifier.fillMaxWidth().heightIn(200.dp, max = 540.dp),
            shape = RoundedCornerShape(28.dp),
        ) {
            Column {
                Spacer(modifier = Modifier.height(Space.S24))
                Text(
                    text = exception.message ?: stringResource(CoreR.string.unknown_error),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = Space.S24),
                    style = MaterialTheme.typography.headlineSmall,
                )
                Spacer(modifier = Modifier.height(Space.S16))
                HorizontalDivider()
                Column(
                    modifier =
                        Modifier.weight(1f)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .verticalScroll(rememberScrollState()),
                ) {
                    Spacer(modifier = Modifier.height(Space.S8))
                    Text(
                        text = exception.stackTraceToString(),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                HorizontalDivider()
                Spacer(modifier = Modifier.height(Space.S8))
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .padding(
                                start = Space.S16,
                                top = Space.S4,
                                end = Space.S16,
                                bottom = Space.S8,
                            ),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            val sendIntent =
                                Intent().apply {
                                    action = Intent.ACTION_SEND
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "${exception.message}\n ${exception.stackTraceToString()}",
                                    )
                                    type = "text/plain"
                                }
                            val shareIntent = Intent.createChooser(sendIntent, null)
                            context.startActivity(shareIntent)
                        },
                    ) {
                        Text(stringResource(CoreR.string.share))
                    }
                    TextButton(onClick = { onDismissRequest() }) {
                        Text(stringResource(CoreR.string.close))
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun ErrorDialogPreview() {
    KanapTheme {
        ErrorDialog(exception = Exception("Error loading data"), onDismissRequest = {})
    }
}

@Composable
fun ItemCard(
    item: KanapItem,
    direction: Direction,
    onClick: (KanapItem) -> Unit,
    modifier: Modifier = Modifier,
    showSeriesName: Boolean = false,
    details: String? = null,
    width: Dp = if (direction == Direction.HORIZONTAL) 260.dp else 150.dp,
) {
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    val lift = LocalLift.current?.takeIf { item.canLift }
    val change = LocalItemChanges.current[item.id]
    val shape = MaterialTheme.shapes.small
    val poster = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val grouped = direction == Direction.VERTICAL && (item is KanapShow || item is KanapBoxSet)
    val artwork = rememberArtworkColor(item.id)
    val surface = MaterialTheme.colorScheme.surface
    val onLift: () -> Unit = {
        val coordinates = poster[0]
        if (coordinates != null && coordinates.isAttached) {
            lift?.lifted = Lifted(item, direction, token, coordinates.boundsInWindow())
        }
    }
    Column(
        modifier =
            modifier
                .width(width)
                .then(
                    if (grouped) Modifier.posterStack(artwork.value, surface) else Modifier,
                )
                .clip(shape)
                .combinedClickable(
                    onLongClickLabel = stringResource(CoreR.string.item_actions),
                    onLongClick = if (lift == null) null else onLift,
                    onClick = {
                        transitions?.open(item, token, direction)
                        onClick(item)
                    },
                ),
    ) {
        Box(
            modifier =
                Modifier.onGloballyPositioned { poster[0] = it }
                    .graphicsLayer { alpha = if (lift?.lifted?.token == token) 0f else 1f },
        ) {
            Box {
                ItemPoster(
                    item = item,
                    direction = direction,
                    modifier = Modifier.artworkSource(token, direction, shape).clip(shape),
                    onColor = if (grouped) ({ artwork.value = it }) else null,
                )
                Row(
                    modifier = Modifier.align(Alignment.TopEnd).padding(Space.S8),
                    horizontalArrangement = Arrangement.spacedBy(Space.S8),
                ) {
                    if (item.isDownloaded()) DownloadedBadge()
                    if (change?.played ?: item.played) PlayedBadge()
                    item.unplayedItemCount
                        ?.takeIf { it > 0 && change?.played == null }
                        ?.let { ItemCountBadge(it) }
                }
                if (direction == Direction.HORIZONTAL) {
                    ProgressBar(
                        item = item,
                        modifier = Modifier.align(Alignment.BottomStart).padding(Space.S8),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(Space.S4))
        val title =
            when (item) {
                is KanapEpisode -> item.seriesName
                is KanapSeason -> if (showSeriesName) item.seriesName else item.name
                else -> item.name
            }
        val subtitle =
            details
                ?: when (item) {
                    is KanapEpisode ->
                        stringResource(
                            id = CoreR.string.episode_name_extended,
                            item.parentIndexNumber,
                            item.indexNumber,
                            item.name,
                        )
                    is KanapSeason -> if (showSeriesName) item.name else null
                    else -> null
                }
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (subtitle == null) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.height(2.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewMovie() {
    KanapTheme { ItemCard(item = dummyMovie, direction = Direction.HORIZONTAL, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewMovieVertical() {
    KanapTheme { ItemCard(item = dummyMovie, direction = Direction.VERTICAL, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewEpisode() {
    KanapTheme { ItemCard(item = dummyEpisode, direction = Direction.HORIZONTAL, onClick = {}) }
}

@Preview(showBackground = true)
@Composable
private fun ItemCardPreviewEpisodeVertical() {
    KanapTheme { ItemCard(item = dummyEpisode, direction = Direction.VERTICAL, onClick = {}) }
}

enum class Direction {
    HORIZONTAL,
    VERTICAL,
}

@Composable
fun ItemPoster(
    item: KanapItem,
    direction: Direction,
    modifier: Modifier = Modifier,
    onColor: ((Color) -> Unit)? = null,
) {
    val readColor = onColor?.let { rememberArtworkColorReader(it) }
    val context = LocalContext.current
    var imageUri = item.images.primary

    when (direction) {
        Direction.HORIZONTAL -> {
            if (item is KanapMovie) imageUri = item.images.backdrop
        }
        Direction.VERTICAL -> {
            when (item) {
                is KanapEpisode -> imageUri = item.images.showPrimary
            }
        }
    }

    // Ugly workaround to append the files directory when loading local images
    if (imageUri?.scheme == null) {
        imageUri =
            Uri.Builder()
                .appendEncodedPath("${context.filesDir}")
                .appendEncodedPath(imageUri?.path)
                .build()
    }

    AsyncImage(
        model = imageUri,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        onSuccess = readColor,
        modifier =
            modifier
                .aspectRatio(if (direction == Direction.HORIZONTAL) 1.77f else 0.66f)
                .background(MaterialTheme.colorScheme.surfaceContainer),
    )
}

@Composable
fun BaseBadge(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier =
            modifier
                .defaultMinSize(minWidth = 24.dp, minHeight = 24.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.primary),
    ) {
        content()
    }
}

@Composable
fun DownloadedBadge(modifier: Modifier = Modifier) {
    BaseBadge(modifier = modifier) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_download),
            contentDescription = "",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp).align(Alignment.Center),
        )
    }
}

@Composable
@Preview
private fun DownloadedBadgePreview() {
    KanapTheme { DownloadedBadge() }
}

@Composable
fun PlayedBadge(modifier: Modifier = Modifier) {
    BaseBadge(modifier = modifier) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_check),
            contentDescription = "",
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(16.dp).align(Alignment.Center),
        )
    }
}

@Composable
@Preview
private fun PlayedBadgePreview() {
    KanapTheme { PlayedBadge() }
}

@Composable
fun ItemCountBadge(unplayedItemCount: Int, modifier: Modifier = Modifier) {
    BaseBadge(modifier = modifier) {
        Text(
            text = unplayedItemCount.toString(),
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.align(Alignment.Center).padding(horizontal = Space.S4),
        )
    }
}

@Composable
@Preview
private fun ItemCountBadgePreview() {
    KanapTheme { ItemCountBadge(110) }
}

@Composable
fun ProgressBar(item: KanapItem, modifier: Modifier = Modifier) {
    if (item.playbackPositionTicks <= 0) return
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.35f)),
    ) {
        Box(
            modifier =
                Modifier.fillMaxWidth(item.playedFraction.coerceIn(0f, 1f))
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProgressBarPreview() {
    KanapTheme { ProgressBar(item = dummyMovie) }
}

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

@Composable
fun CollectionGrid(
    sections: List<CollectionSection>,
    innerPadding: PaddingValues,
    onAction: (CollectionAction) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCellsAdaptiveWithMinColumns(minSize = 160.dp, minColumns = 2),
        modifier = Modifier.padding(innerPadding).fillMaxSize(),
        contentPadding = PaddingValues(all = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S24),
        verticalArrangement = Arrangement.spacedBy(Space.S24),
    ) {
        sections.forEach { section ->
            item(key = "header-${section.id}", span = { GridItemSpan(maxLineSpan) }) {
                SectionHeader(title = section.name.asString())
            }
            items(items = section.items, key = { it.id }) { item ->
                ItemCard(
                    item = item,
                    direction =
                        if (item is KanapEpisode) Direction.HORIZONTAL else Direction.VERTICAL,
                    onClick = { onAction(CollectionAction.OnItemClick(item)) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }
}
