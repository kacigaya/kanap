package app.kanap.ui.explore

import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrSeason
import app.kanap.data.seerr.SeerrStatus
import app.kanap.ui.components.ItemTitle
import app.kanap.ui.components.RecedePage
import app.kanap.ui.components.number
import app.kanap.ui.theme.KanapTheme
import app.kanap.viewmodel.ExploreAction
import app.kanap.viewmodel.ExploreState
import app.kanap.viewmodel.RequestSheetState
import app.kit.theme.Space
import coil3.compose.AsyncImage

@Composable
internal fun ExploreSheet(state: ExploreState, onAction: (ExploreAction) -> Unit) {
    state.sheet?.let { sheet ->
        RecedePage()
        RequestSheet(
            state = sheet,
            onRequest = { seasons ->
                onAction(ExploreAction.OnRequestClick(sheet.media, seasons))
            },
            onDismiss = { onAction(ExploreAction.OnSheetDismiss) },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RequestSheet(
    state: RequestSheetState,
    onRequest: (seasons: List<Int>) -> Unit,
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        dragHandle = null,
    ) {
        RequestSheetContent(state = state, onRequest = onRequest)
    }
}

private val SheetBackdropHeight = 192.dp
private val SheetCorner = 28.dp
private val SheetPosterWidth = 104.dp
private val SheetPosterRise = 84.dp
private val SheetPosterSink = 73.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RequestSheetHeader(media: SeerrMedia, logo: Uri?) {
    val textStart = Space.S24 + SheetPosterWidth + Space.S16
    Box(modifier = Modifier.fillMaxWidth().height(SheetBackdropHeight)) {
        AsyncImage(
            model = media.backdropUrl ?: media.posterUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier =
                Modifier.fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = 0.45f),
                    0.4f to Color.Transparent,
                ),
            )
            drawRect(
                Brush.verticalGradient(
                    0.25f to Color.Transparent,
                    0.56f to Color.Black.copy(alpha = 0.62f),
                    1f to Color.Black.copy(alpha = 0.7f),
                ),
            )
        }
        Box(
            modifier =
                Modifier.align(Alignment.TopCenter)
                    .padding(top = 22.dp)
                    .size(width = 32.dp, height = Space.S4)
                    .background(Color.White, CircleShape),
        )
        CompositionLocalProvider(LocalContentColor provides Color.White) {
            ItemTitle(
                title = media.title,
                logo = logo,
                modifier =
                    Modifier.align(Alignment.BottomStart)
                        .padding(
                            start = textStart,
                            end = Space.S24,
                            bottom = SheetCorner + Space.S12,
                        ),
                maxWidth = 200.dp,
                maxHeight = 64.dp,
                style = MaterialTheme.typography.headlineSmallEmphasized,
                maxLines = 2,
            )
        }
    }
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .layout { measurable, constraints ->
                    val overlap = SheetCorner.roundToPx()
                    val placeable = measurable.measure(constraints)
                    layout(placeable.width, placeable.height - overlap) {
                        placeable.place(0, -overlap)
                    }
                }
                .background(
                    BottomSheetDefaults.ContainerColor,
                    RoundedCornerShape(topStart = SheetCorner, topEnd = SheetCorner),
                )
                .padding(start = Space.S24, top = Space.S12, end = Space.S24, bottom = Space.S16),
    ) {
        Box(
            modifier =
                Modifier.width(SheetPosterWidth)
                    .height(SheetPosterSink - Space.S12)
                    .wrapContentHeight(Alignment.Bottom, unbounded = true),
        ) {
            AsyncImage(
                model = media.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.fillMaxWidth()
                        .height(SheetPosterRise + SheetPosterSink)
                        .shadow(6.dp, MaterialTheme.shapes.small)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        }
        Column(
            modifier =
                Modifier.padding(start = SheetPosterWidth + Space.S16)
                    .heightIn(min = SheetPosterSink - Space.S12),
            verticalArrangement = Arrangement.spacedBy(Space.S4),
        ) {
            Text(
                text = mediaDetails(media),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodyMedium,
            )
            StatusLabel(media.status)
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun RequestSheetContent(
    state: RequestSheetState,
    onRequest: (seasons: List<Int>) -> Unit,
) {
    val media = state.media
    val isShow = media.type == SeerrMediaType.TV
    var selectedSeasons by rememberSaveable(media.id) { mutableStateOf(emptyList<Int>()) }
    val requestable =
        if (media.status == SeerrStatus.BLOCKLISTED) emptyList()
        else state.seasons.orEmpty().filter { it.status.canRequest }.map { it.number }
    val canRequest = if (isShow) requestable.isNotEmpty() else media.status.canRequest

    Column(modifier = Modifier.fillMaxWidth().padding(bottom = Space.S24)) {
        Column(
            modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
        ) {
            RequestSheetHeader(media = media, logo = state.logo)
            media.overview?.let { overview ->
                Text(
                    text = overview,
                    modifier =
                        Modifier.padding(start = Space.S24, end = Space.S24, bottom = Space.S16),
                    maxLines = 6,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            if (isShow && state.seasons != null) {
                Row(
                    modifier =
                        Modifier.heightIn(min = 48.dp).padding(start = Space.S24, end = Space.S12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(CoreR.string.seasons),
                        modifier = Modifier.weight(1f).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (requestable.isNotEmpty()) {
                        val allSelected = selectedSeasons.size == requestable.size
                        TextButton(
                            onClick = {
                                selectedSeasons = if (allSelected) emptyList() else requestable
                            },
                            shapes = ButtonDefaults.shapes(),
                            enabled = !state.isLoading,
                        ) {
                            Text(
                                stringResource(
                                    if (allSelected) CoreR.string.seerr_clear_all
                                    else CoreR.string.seerr_select_all,
                                ),
                            )
                        }
                    }
                }
                state.seasons!!.forEach { season ->
                    SeasonRow(
                        season = season,
                        checked = season.number in selectedSeasons,
                        enabled = season.number in requestable && !state.isLoading,
                        onCheckedChange = { checked ->
                            selectedSeasons =
                                if (checked) selectedSeasons + season.number
                                else selectedSeasons - season.number
                        },
                    )
                }
            }
            if (state.isLoading) {
                LoadingIndicator(
                    modifier = Modifier.size(48.dp).align(Alignment.CenterHorizontally),
                )
            }
            state.error?.let { ErrorText(it, Modifier.padding(horizontal = Space.S24)) }
        }
        if (canRequest) {
            val height = ButtonDefaults.MediumContainerHeight
            Button(
                onClick = { onRequest(selectedSeasons.sorted()) },
                shapes = ButtonDefaults.shapesFor(height),
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = Space.S24, top = Space.S16, end = Space.S24)
                        .heightIn(min = height),
                enabled = !state.isLoading && (!isShow || selectedSeasons.isNotEmpty()),
                contentPadding = ButtonDefaults.contentPaddingFor(height),
            ) {
                Text(
                    text =
                        when {
                            !isShow -> stringResource(CoreR.string.seerr_request)
                            selectedSeasons.isEmpty() ->
                                stringResource(CoreR.string.seerr_choose_seasons)
                            else ->
                                pluralStringResource(
                                    CoreR.plurals.seerr_request_seasons,
                                    selectedSeasons.size,
                                    selectedSeasons.size,
                                )
                        },
                    fontWeight = FontWeight.Bold,
                    style = ButtonDefaults.textStyleFor(height),
                )
            }
        }
    }
}

@Composable
private fun SeasonRow(
    season: SeerrSeason,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = 56.dp)
                .toggleable(
                    value = checked,
                    enabled = enabled,
                    role = Role.Checkbox,
                    onValueChange = onCheckedChange,
                )
                .padding(horizontal = Space.S24),
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (season.status.canRequest) {
            Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
        }
        Text(
            text = season.name ?: stringResource(CoreR.string.season_number, season.number),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        StatusLabel(season.status)
    }
}

@Preview(showBackground = true)
@Composable
private fun RequestSheetPreview() {
    KanapTheme {
        RequestSheetContent(
            state =
                RequestSheetState(
                    media =
                        SeerrMedia(
                            id = 1,
                            type = SeerrMediaType.TV,
                            title = "Severance",
                            year = "2022",
                            overview = "Mark leads a team of office workers.",
                            posterUrl = null,
                            status = SeerrStatus.PARTIALLY_AVAILABLE,
                        ),
                    seasons =
                        listOf(
                            SeerrSeason(1, "Season 1", SeerrStatus.AVAILABLE),
                            SeerrSeason(2, "Season 2", SeerrStatus.NONE),
                        ),
                ),
            onRequest = {},
        )
    }
}
