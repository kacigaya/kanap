package app.kanap.ui.downloads

import android.text.format.Formatter
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxState
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapShow
import app.kanap.ui.components.Direction
import app.kanap.ui.components.ItemPoster
import app.kanap.ui.components.LocalArtworkTransitions
import app.kanap.ui.components.artworkSource
import app.kanap.ui.components.number
import app.kanap.ui.components.rememberArtworkToken
import app.kanap.ui.components.runtimeText
import app.kanap.ui.components.scaledPosterStack
import app.kanap.ui.theme.rememberArtworkColor
import app.kanap.viewmodel.downloads.ReadyDownload
import app.kanap.viewmodel.downloads.StorageSpace
import app.kit.theme.Space

@Composable
internal fun itemTitle(item: KanapItem): String =
    if (item is KanapEpisode) "${item.seriesName} · ${item.number}" else item.name

@Composable
internal fun DownloadRow(
    item: KanapItem,
    onClick: () -> Unit,
    action: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    selected: Boolean? = null,
    onLongClick: (() -> Unit)? = null,
    details: @Composable ColumnScope.() -> Unit,
) {
    val containerColor by
        animateColorAsState(
            if (selected == true) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.surface,
            label = "selected",
        )
    val grouped = item is KanapShow
    val artwork = rememberArtworkColor(item.id)
    val surface = MaterialTheme.colorScheme.surface
    val token = rememberArtworkToken()
    val transitions = LocalArtworkTransitions.current
    val posterShape = MaterialTheme.shapes.small
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.large)
                .background(containerColor)
                .padding(end = Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            modifier =
                Modifier.weight(1f)
                    .combinedClickable(
                        onClick = {
                            if (selected == null) {
                                transitions?.open(item, token, Direction.VERTICAL)
                            }
                            onClick()
                        },
                        onLongClickLabel = stringResource(CoreR.string.select),
                        onLongClick = onLongClick,
                    )
                    .semantics { selected?.let { this.selected = it } }
                    .padding(start = Space.S16, top = Space.S8, bottom = Space.S8),
            horizontalArrangement = Arrangement.spacedBy(Space.S12),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box {
                ItemPoster(
                    item = item,
                    direction = Direction.VERTICAL,
                    modifier =
                        Modifier.width(56.dp)
                            .then(
                                if (grouped) {
                                    Modifier.scaledPosterStack(artwork.value, surface)
                                } else {
                                    Modifier
                                },
                            )
                            .artworkSource(token, Direction.VERTICAL, posterShape)
                            .clip(posterShape),
                    onColor = if (grouped) ({ artwork.value = it }) else null,
                )
                if (selected == true) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_check),
                        contentDescription = null,
                        modifier =
                            Modifier.align(Alignment.BottomEnd)
                                .padding(Space.S4)
                                .background(MaterialTheme.colorScheme.primary, CircleShape)
                                .padding(Space.S4)
                                .size(16.dp),
                        tint = MaterialTheme.colorScheme.onPrimary,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = itemTitle(item),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                details()
            }
        }
        if (selected == null) action()
    }
}

@Composable
internal fun StorageBar(storage: StorageSpace, kanapBytes: Long) {
    val context = LocalContext.current
    val other = (storage.total - storage.free - kanapBytes).coerceAtLeast(0)
    val scheme = MaterialTheme.colorScheme
    val parts =
        listOf(
            Triple(CoreR.string.storage_kanap, kanapBytes, scheme.primary),
            Triple(CoreR.string.storage_other, other, scheme.outline),
            Triple(CoreR.string.storage_free, storage.free, scheme.surfaceContainerHighest),
        )
    Column(
        modifier =
            Modifier.fillMaxWidth()
                .padding(start = Space.S24, end = Space.S24, bottom = Space.S16)
                .semantics(mergeDescendants = true) {},
        verticalArrangement = Arrangement.spacedBy(Space.S8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(Space.S12),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            parts.forEach { (_, bytes, color) ->
                val share = bytes.toFloat() / storage.total.coerceAtLeast(1)
                Box(
                    modifier =
                        Modifier.weight(share.coerceAtLeast(MIN_STORAGE_SHARE))
                            .fillMaxHeight()
                            .background(color, CircleShape),
                )
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.S16)) {
            parts.forEach { (label, bytes, color) ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier =
                            Modifier.size(Space.S8)
                                .background(color, CircleShape)
                                .border(1.dp, scheme.outline, CircleShape),
                    )
                    Text(
                        text = stringResource(label, Formatter.formatShortFileSize(context, bytes)),
                        color = scheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

private const val MIN_STORAGE_SHARE = 0.02f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDelete(
    title: String,
    enabled: Boolean,
    onSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val state = remember {
        SwipeToDismissBoxState(SwipeToDismissBoxValue.Settled) { distance -> distance * 0.35f }
    }
    val label = stringResource(CoreR.string.download_delete_item, title)
    SwipeToDismissBox(
        state = state,
        backgroundContent = {
            if (state.dismissDirection == SwipeToDismissBoxValue.EndToStart) {
                Box(
                    modifier =
                        Modifier.fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme.errorContainer,
                                MaterialTheme.shapes.large,
                            )
                            .padding(end = Space.S24),
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    Icon(
                        painter = painterResource(CoreR.drawable.ic_trash),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
        },
        modifier =
            modifier.padding(horizontal = Space.S8).semantics {
                if (enabled) {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(label) {
                                onSwipe()
                                true
                            },
                        )
                }
            },
        enableDismissFromStartToEnd = false,
        gesturesEnabled = enabled,
        onDismiss = { onSwipe() },
    ) {
        content()
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun PlayIconButton(title: String, onClick: () -> Unit) {
    FilledTonalIconButton(onClick = onClick, shapes = IconButtonDefaults.shapes()) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_play),
            contentDescription = stringResource(CoreR.string.play_item, title),
        )
    }
}

@Composable
private fun downloadDetails(length: String?, bytes: Long): String =
    listOfNotNull(length, Formatter.formatShortFileSize(LocalContext.current, bytes))
        .joinToString(" · ")

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ReadyDownloadRow(
    download: ReadyDownload,
    selected: Boolean?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onPlayClick: () -> Unit,
    onSwipe: () -> Unit,
    modifier: Modifier = Modifier,
    expanded: Boolean? = null,
    onExpandClick: () -> Unit = {},
) {
    val item = download.item
    val title = itemTitle(item)
    val length =
        if (item is KanapShow) {
            pluralStringResource(
                CoreR.plurals.episode_count,
                download.files.size,
                download.files.size,
            )
        } else {
            runtimeText(item.runtimeTicks)
        }
    SwipeToDelete(
        title = title,
        enabled = selected == null,
        onSwipe = onSwipe,
        modifier = modifier,
    ) {
        DownloadRow(
            item = item,
            onClick = onClick,
            action = {
                if (expanded == null) {
                    PlayIconButton(title, onPlayClick)
                } else {
                    ExpandButton(title, expanded, onExpandClick)
                }
            },
            selected = selected,
            onLongClick = onLongClick,
        ) {
            Text(
                text = downloadDetails(length, download.bytes),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpandButton(title: String, expanded: Boolean, onClick: () -> Unit) {
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "expand")
    val stateText =
        stringResource(if (expanded) CoreR.string.menu_expanded else CoreR.string.menu_collapsed)
    IconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = Modifier.semantics { stateDescription = stateText },
    ) {
        Icon(
            painter = painterResource(CoreR.drawable.ic_chevron_down),
            contentDescription = stringResource(CoreR.string.download_episodes, title),
            modifier = Modifier.graphicsLayer { rotationZ = rotation },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun EpisodeDownloadRow(
    download: ReadyDownload,
    onClick: () -> Unit,
    onPlayClick: () -> Unit,
    onSwipe: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val item = download.item
    val title = itemTitle(item)
    SwipeToDelete(title = title, enabled = true, onSwipe = onSwipe, modifier = modifier) {
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .clip(MaterialTheme.shapes.large)
                    .background(MaterialTheme.colorScheme.surface)
                    .clickable(onClick = onClick)
                    .heightIn(min = 60.dp)
                    .padding(start = 84.dp, end = Space.S4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (item is KanapEpisode) "${item.number} · ${item.name}" else item.name,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyLarge,
                )
                Text(
                    text = downloadDetails(runtimeText(item.runtimeTicks), download.bytes),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            PlayIconButton(title, onPlayClick)
        }
    }
}
