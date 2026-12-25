package dev.jdtech.jellyfin.presentation.film.components

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import coil3.compose.AsyncImage
import dev.jdtech.jellyfin.core.R as CoreR
import dev.jdtech.jellyfin.presentation.theme.FindroidTheme
import dev.jdtech.jellyfin.presentation.theme.spacings
import dev.jdtech.jellyfin.seerr.SeerrMedia
import dev.jdtech.jellyfin.seerr.SeerrMediaType
import dev.jdtech.jellyfin.seerr.SeerrRequest
import dev.jdtech.jellyfin.seerr.SeerrStatus

@Composable
fun RequestCard(media: SeerrMedia, onClick: () -> Unit, modifier: Modifier = Modifier) {
    RequestCard(
        title = media.title,
        details =
            stringResource(
                if (media.type == SeerrMediaType.TV) CoreR.string.shows_label
                else CoreR.string.movies_label,
            ) + media.year?.let { " · $it" }.orEmpty(),
        posterUrl = media.posterUrl,
        status = media.status,
        modifier = modifier.clip(MaterialTheme.shapes.small).clickable(onClick = onClick),
    )
}

@Composable
fun RequestCard(request: SeerrRequest, modifier: Modifier = Modifier) {
    val details =
        listOfNotNull(
            request.seasons
                .takeIf { it.isNotEmpty() }
                ?.let { "${stringResource(CoreR.string.seasons)}: ${it.joinToString()}" },
            if (request.is4k) stringResource(CoreR.string.seerr_4k) else null,
        )
    RequestCard(
        title = request.title ?: stringResource(CoreR.string.seerr_no_title),
        details = details.joinToString(" · ").ifEmpty { null },
        posterUrl = request.posterUrl,
        status = request.status,
        modifier = modifier,
    )
}

@Composable
private fun RequestCard(
    title: String,
    details: String?,
    posterUrl: String?,
    status: SeerrStatus,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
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
        Spacer(modifier = Modifier.height(MaterialTheme.spacings.extraSmall))
        Text(
            text = title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMediumEmphasized,
        )
        if (details != null) {
            Text(
                text = details,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        status.labelRes?.let { labelRes ->
            Text(
                text = stringResource(labelRes),
                color =
                    if (status == SeerrStatus.DECLINED || status == SeerrStatus.FAILED) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                style = MaterialTheme.typography.labelMediumEmphasized,
            )
        }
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
    FindroidTheme {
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
