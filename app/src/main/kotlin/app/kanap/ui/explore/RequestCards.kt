package app.kanap.ui.explore

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.seerr.SeerrMedia
import app.kanap.data.seerr.SeerrMediaType
import app.kanap.data.seerr.SeerrRequest
import app.kanap.data.seerr.SeerrStatus
import app.kanap.ui.theme.KanapTheme
import app.kit.theme.Space
import coil3.compose.AsyncImage

@Composable
internal fun StatusPill(status: SeerrStatus, requestable: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val largeText = LocalDensity.current.fontScale >= 1.5f
    Surface(
        shape = CircleShape,
        color = if (requestable) scheme.primary else scheme.secondaryContainer,
        contentColor = if (requestable) scheme.onPrimary else scheme.onSecondaryContainer,
    ) {
        Row(
            modifier =
                Modifier.heightIn(min = 40.dp)
                    .widthIn(max = if (largeText) 200.dp else 160.dp)
                    .padding(horizontal = Space.S16),
            horizontalArrangement = Arrangement.spacedBy(Space.S8),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (!largeText) {
                Icon(
                    painter =
                        painterResource(
                            if (requestable) CoreR.drawable.ic_plus else status.iconRes,
                        ),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
            Text(
                text =
                    stringResource(
                        if (requestable) CoreR.string.seerr_request
                        else status.labelRes ?: CoreR.string.seerr_request,
                    ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge,
            )
        }
    }
}

private const val REQUEST_STEPS = 4

internal val SeerrStatus.step: Int
    get() =
        when (this) {
            SeerrStatus.PENDING -> 1
            SeerrStatus.APPROVED -> 2
            SeerrStatus.PROCESSING -> 3
            SeerrStatus.PARTIALLY_AVAILABLE,
            SeerrStatus.AVAILABLE -> REQUEST_STEPS
            else -> 0
        }

@Composable
internal fun RequestRow(
    request: SeerrRequest,
    onClick: (SeerrMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    PosterRow(
        title = AnnotatedString(request.title ?: stringResource(CoreR.string.seerr_no_title)),
        details = requestDetails(request) ?: request.media?.let { mediaDetails(it) },
        onClick = request.media?.let { { onClick(it) } },
        modifier = modifier.widthIn(max = 640.dp),
        poster = {
            AsyncImage(
                model = request.posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        },
    ) {
        val step = request.status.step
        if (step > 0) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = Space.S8),
                horizontalArrangement = Arrangement.spacedBy(Space.S4),
            ) {
                repeat(REQUEST_STEPS) { index ->
                    Box(
                        modifier =
                            Modifier.weight(1f)
                                .height(Space.S4)
                                .background(
                                    if (index < step) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.secondaryContainer,
                                    CircleShape,
                                ),
                    )
                }
            }
        }
        StatusLabel(request.status, maxLines = 1)
    }
}

@Composable
internal fun mediaDetails(media: SeerrMedia): String {
    val type =
        if (media.type == SeerrMediaType.TV) CoreR.string.seerr_type_show
        else CoreR.string.seerr_type_movie
    return listOfNotNull(media.year, stringResource(type)).joinToString(" · ")
}

@Composable
fun RequestCard(media: SeerrMedia, onClick: () -> Unit, modifier: Modifier = Modifier) {
    RequestCard(
        title = media.title,
        details = mediaDetails(media),
        posterUrl = media.posterUrl,
        status = media.status,
        modifier = modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
    )
}

@Composable
fun RequestCard(
    request: SeerrRequest,
    onClick: (SeerrMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    RequestCard(
        title = request.title ?: stringResource(CoreR.string.seerr_no_title),
        details = requestDetails(request),
        posterUrl = request.posterUrl,
        status = request.status,
        modifier =
            request.media?.let {
                modifier.clip(MaterialTheme.shapes.small).clickable { onClick(it) }
            } ?: modifier,
    )
}

@Composable
private fun requestDetails(request: SeerrRequest): String? =
    listOfNotNull(
            if (request.is4k) stringResource(CoreR.string.seerr_4k) else null,
            request.seasons
                .takeIf { it.isNotEmpty() }
                ?.let { "${stringResource(CoreR.string.seasons)}: ${it.joinToString()}" },
        )
        .joinToString(" · ")
        .ifEmpty { null }

@Composable
internal fun RequestCard(
    title: String,
    details: String?,
    posterUrl: String?,
    status: SeerrStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.semantics(mergeDescendants = true) {}) {
        Box {
            AsyncImage(
                model = posterUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier.fillMaxWidth()
                        .aspectRatio(0.66f)
                        .clip(MaterialTheme.shapes.small)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
            )
            StatusBadge(status, Modifier.align(Alignment.TopEnd).padding(Space.S8))
        }
        Spacer(modifier = Modifier.height(Space.S4))
        Text(
            text = title,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMediumEmphasized,
        )
        Text(
            text = details.orEmpty(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun StatusBadge(status: SeerrStatus, modifier: Modifier = Modifier) {
    val label = status.labelRes ?: return
    val scheme = MaterialTheme.colorScheme
    val (container, content) =
        when {
            status.isAvailable -> scheme.primary to scheme.onPrimary
            status.isRefused -> scheme.errorContainer to scheme.onErrorContainer
            else -> scheme.secondaryContainer to scheme.onSecondaryContainer
        }
    Surface(
        modifier = modifier.size(32.dp),
        shape = CircleShape,
        color = container,
        contentColor = content,
        shadowElevation = 3.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(status.iconRes),
                contentDescription = stringResource(label),
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

private val SeerrStatus.isAvailable
    get() = this == SeerrStatus.AVAILABLE || this == SeerrStatus.PARTIALLY_AVAILABLE

private val SeerrStatus.isRefused
    get() =
        this == SeerrStatus.DECLINED ||
            this == SeerrStatus.FAILED ||
            this == SeerrStatus.BLOCKLISTED

private val SeerrStatus.iconRes: Int
    get() =
        when {
            isAvailable -> CoreR.drawable.ic_check
            isRefused -> CoreR.drawable.ic_x
            this == SeerrStatus.DELETED -> CoreR.drawable.ic_trash
            else -> CoreR.drawable.ic_clock
        }

@Composable
internal fun StatusLabel(
    status: SeerrStatus,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE,
) {
    val label = status.labelRes ?: return
    val color =
        when {
            status.isAvailable -> MaterialTheme.colorScheme.primary
            status.isRefused -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = painterResource(status.iconRes),
            contentDescription = null,
            modifier = Modifier.size(16.dp),
            tint = color,
        )
        Text(
            text = stringResource(label),
            color = color,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

@get:StringRes
val SeerrStatus.labelRes: Int?
    get() =
        when (this) {
            SeerrStatus.NONE -> null
            SeerrStatus.PENDING -> CoreR.string.seerr_status_pending
            SeerrStatus.APPROVED -> CoreR.string.seerr_status_approved
            SeerrStatus.PROCESSING -> CoreR.string.seerr_status_processing
            SeerrStatus.PARTIALLY_AVAILABLE -> CoreR.string.seerr_status_partially_available
            SeerrStatus.AVAILABLE -> CoreR.string.seerr_status_available
            SeerrStatus.BLOCKLISTED -> CoreR.string.seerr_status_blocklisted
            SeerrStatus.DELETED -> CoreR.string.seerr_status_deleted
            SeerrStatus.DECLINED -> CoreR.string.seerr_status_declined
            SeerrStatus.FAILED -> CoreR.string.seerr_status_failed
        }

@Preview(showBackground = true)
@Composable
private fun RequestCardPreview() {
    KanapTheme {
        RequestCard(
            media =
                SeerrMedia(
                    id = 1,
                    type = SeerrMediaType.MOVIE,
                    title = "Dune",
                    year = "2021",
                    overview = null,
                    posterUrl = null,
                    status = SeerrStatus.AVAILABLE,
                ),
            onClick = {},
        )
    }
}
