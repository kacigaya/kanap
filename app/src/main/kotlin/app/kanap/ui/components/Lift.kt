package app.kanap.ui.components

import android.content.Context
import android.os.Environment
import android.os.StatFs
import android.text.format.Formatter
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapBoxSet
import app.kanap.data.model.KanapEpisode
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapMovie
import app.kanap.data.model.KanapSeason
import app.kanap.data.model.KanapShow
import app.kanap.data.model.isDownloaded
import app.kanap.data.model.isDownloading
import app.kanap.viewmodel.detail.ItemChange
import app.kit.theme.Space
import app.kit.ui.ActionSheet
import app.kit.ui.SheetAction
import java.io.File
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Stable
internal class Recede {
    var modals by mutableIntStateOf(0)
}

internal val LocalRecede = staticCompositionLocalOf { Recede() }

@Composable
internal fun RecedePage() {
    val recede = LocalRecede.current
    DisposableEffect(recede) {
        recede.modals++
        onDispose { recede.modals-- }
    }
}

internal class Lifted(
    val item: KanapItem,
    val direction: Direction,
    val token: String,
    val bounds: Rect,
)

@Stable
internal class LiftState {
    var lifted by mutableStateOf<Lifted?>(null)
}

internal val LocalLift = staticCompositionLocalOf<LiftState?> { null }

internal val LocalItemChanges = staticCompositionLocalOf<Map<UUID, ItemChange>> { emptyMap() }

internal val KanapItem.canLift: Boolean
    get() =
        this is KanapMovie ||
            this is KanapShow ||
            this is KanapSeason ||
            this is KanapEpisode ||
            this is KanapBoxSet

private class LiftAction(val label: Int, val icon: Int, val onClick: () -> Unit)

private const val LIFT_SCALE = 1.06f
private val MenuWidth = 240.dp

@Composable
internal fun LiftMenu(
    lifted: Lifted,
    onPlay: () -> Unit,
    onFavorite: (Boolean) -> Unit,
    onPlayed: (Boolean) -> Unit,
    onDownload: () -> Unit,
    onDismiss: () -> Unit,
) {
    val item = lifted.item
    val change = LocalItemChanges.current[item.id]
    val favorite = change?.favorite ?: item.favorite
    val played = change?.played ?: item.played
    val offline = LocalOfflineMode.current
    val actions = buildList {
        if (item !is KanapBoxSet) {
            add(
                LiftAction(
                    if (item.playbackPositionTicks > 0) CoreR.string.resume else CoreR.string.play,
                    CoreR.drawable.ic_play,
                    onPlay,
                ),
            )
        }
        add(
            LiftAction(
                if (favorite) CoreR.string.remove_from_favorites else CoreR.string.add_to_favorites,
                if (favorite) CoreR.drawable.ic_heart_filled else CoreR.drawable.ic_heart,
            ) {
                onFavorite(!favorite)
            },
        )
        add(
            LiftAction(
                if (played) CoreR.string.mark_as_not_watched else CoreR.string.mark_as_watched,
                if (played) CoreR.drawable.ic_x else CoreR.drawable.ic_check,
            ) {
                onPlayed(!played)
            },
        )
        if (
            !offline &&
                (item is KanapMovie || item is KanapEpisode) &&
                !item.isDownloaded() &&
                !item.isDownloading()
        ) {
            add(LiftAction(CoreR.string.action_download, CoreR.drawable.ic_download, onDownload))
        }
    }

    RecedePage()
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }
    val spatial = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    LaunchedEffect(Unit) { progress.animateTo(1f, spatial) }
    val close: () -> Unit = {
        scope.launch {
            progress.animateTo(0f, spatial)
            onDismiss()
        }
    }

    Dialog(
        onDismissRequest = close,
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0f) }
        val scrim = MaterialTheme.colorScheme.scrim
        val safePadding = rememberSafePadding()
        Box(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .graphicsLayer { alpha = progress.value.coerceIn(0f, 1f) }
                        .background(scrim.copy(alpha = 0.5f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = close,
                        )
                        .clearAndSetSemantics {},
            )
            Layout(
                content = {
                    ItemPoster(
                        item = item,
                        direction = lifted.direction,
                        modifier =
                            Modifier.shadow(8.dp, MaterialTheme.shapes.small)
                                .clip(MaterialTheme.shapes.small),
                    )
                    Surface(
                        modifier = Modifier.width(MenuWidth),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shadowElevation = 3.dp,
                    ) {
                        Column(
                            modifier =
                                Modifier.verticalScroll(rememberScrollState())
                                    .padding(vertical = Space.S4),
                        ) {
                            actions.forEach { action ->
                                DropdownMenuItem(
                                    text = { Text(stringResource(action.label)) },
                                    onClick = {
                                        action.onClick()
                                        close()
                                    },
                                    leadingIcon = {
                                        Icon(
                                            painterResource(action.icon),
                                            contentDescription = null,
                                        )
                                    },
                                )
                            }
                        }
                    }
                },
            ) { (posterMeasurable, menuMeasurable), constraints ->
                val width = constraints.maxWidth
                val height = constraints.maxHeight
                val margin = Space.S16.roundToPx()
                val gap = Space.S12.roundToPx()
                val top = safePadding.top.roundToPx() + gap
                val bottom = height - safePadding.bottom.roundToPx() - margin
                val bounds = lifted.bounds
                val posterWidth = (bounds.width * LIFT_SCALE).roundToInt().coerceAtLeast(1)
                val posterHeight = (bounds.height * LIFT_SCALE).roundToInt().coerceAtLeast(1)
                val poster = posterMeasurable.measure(Constraints.fixed(posterWidth, posterHeight))
                val menu =
                    menuMeasurable.measure(
                        Constraints(
                            maxWidth = width - 2 * margin,
                            maxHeight = (bottom - top).coerceAtLeast(0),
                        ),
                    )
                val posterX =
                    (bounds.center.x - posterWidth / 2f)
                        .roundToInt()
                        .coerceIn(margin, maxOf(margin, width - margin - posterWidth))
                val posterY =
                    (bounds.center.y - posterHeight / 2f)
                        .roundToInt()
                        .coerceAtMost(bottom - menu.height - gap - posterHeight)
                        .coerceAtLeast(top)
                val menuX = posterX.coerceIn(margin, maxOf(margin, width - margin - menu.width))
                val menuY = (posterY + posterHeight + gap).coerceAtMost(bottom - menu.height)
                layout(width, height) {
                    val amount = progress.value
                    poster.placeWithLayer(
                        lerp(bounds.left, posterX.toFloat(), amount).roundToInt(),
                        lerp(bounds.top, posterY.toFloat(), amount).roundToInt(),
                    ) {
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = lerp(1f / LIFT_SCALE, 1f, amount)
                        scaleY = scaleX
                    }
                    menu.placeWithLayer(menuX, menuY, zIndex = 1f) {
                        alpha = amount.coerceIn(0f, 1f)
                        transformOrigin = TransformOrigin(0f, 0f)
                        scaleX = lerp(0.8f, 1f, amount)
                        scaleY = scaleX
                    }
                }
            }
        }
    }
}

internal fun Context.storageLocations(): List<File> = getExternalFilesDirs(null).filterNotNull()

@Composable
internal fun StorageSheet(onPick: (storageIndex: Int) -> Unit, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val locations = remember(context) { context.storageLocations() }
    ActionSheet(
        title = stringResource(CoreR.string.select_storage_location),
        actions =
            locations.mapIndexed { index, dir ->
                val removable = remember(dir) { Environment.isExternalStorageRemovable(dir) }
                val free =
                    remember(dir) {
                        Formatter.formatShortFileSize(context, StatFs(dir.path).availableBytes)
                    }
                SheetAction(
                    label =
                        stringResource(
                            if (removable) CoreR.string.external else CoreR.string.internal,
                        ),
                    icon =
                        painterResource(
                            if (removable) CoreR.drawable.ic_hard_drive
                            else CoreR.drawable.ic_smartphone,
                        ),
                    summary = stringResource(CoreR.string.storage_free, free),
                    onClick = { onPick(index) },
                )
            },
        onDismiss = onDismiss,
    )
}
