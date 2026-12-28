package app.kanap.ui.detail

import android.text.format.Formatter
import androidx.annotation.DrawableRes
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kanap.data.model.AudioCodec
import app.kanap.data.model.DisplayProfile
import app.kanap.data.model.KanapItemPerson
import app.kanap.data.model.VideoMetadata
import app.kanap.preview.dummyMovie
import app.kanap.preview.dummyPerson
import app.kanap.preview.dummyVideoMetadata
import app.kanap.ui.components.SectionHeader
import app.kanap.ui.theme.KanapTheme
import app.kanap.ui.theme.rememberPressedCookieShape
import app.kit.theme.Space
import coil3.compose.AsyncImage
import java.util.UUID

@Composable
fun DetailsRow(details: List<String>, rating: Float?, modifier: Modifier = Modifier) {
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Space.S12),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        details.forEach { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
        rating?.let {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(CoreR.drawable.ic_star_filled),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint =
                        if (MaterialTheme.colorScheme.background.luminance() > 0.5f) RatingLight
                        else RatingDark,
                )
                Spacer(Modifier.width(Space.S4))
                Text(text = "%.1f".format(it), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

private val RatingLight = Color(0xFFB07A00)
private val RatingDark = Color(0xFFF2C94C)

@Composable
fun InfoText(
    genres: List<String>,
    director: KanapItemPerson?,
    writers: List<KanapItemPerson>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
        if (genres.isNotEmpty()) {
            Text(
                text = "${stringResource(CoreR.string.genres)}: ${genres.joinToString()}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (director != null) {
            Text(
                text = "${stringResource(CoreR.string.director)}: ${director.name}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (writers.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.writers)}: ${writers.joinToString { it.name }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun ExtraInfoText(videoMetadata: VideoMetadata) {
    val context = LocalContext.current

    Column(verticalArrangement = Arrangement.spacedBy(Space.S8)) {
        Text(
            text =
                "${stringResource(CoreR.string.size)}: ${Formatter.formatFileSize(context, videoMetadata.size)}",
            style = MaterialTheme.typography.bodyMedium,
        )
        if (videoMetadata.videoTracks.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.video)}: ${videoMetadata.videoTracks.joinToString { it }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (videoMetadata.audioTracks.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.audio)}: ${videoMetadata.audioTracks.joinToString { it }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (videoMetadata.subtitleTracks.isNotEmpty()) {
            Text(
                text =
                    "${stringResource(CoreR.string.subtitle)}: ${videoMetadata.subtitleTracks.joinToString { it }}",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun OverviewText(text: String, maxCollapsedLines: Int = Int.MAX_VALUE) {
    var showChevron by remember { mutableStateOf(false) }
    var isOverviewExpanded by remember { mutableStateOf(false) }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = text,
            modifier =
                Modifier.then(
                        if (showChevron)
                            Modifier.clickable { isOverviewExpanded = !isOverviewExpanded }
                        else Modifier,
                    )
                    .animateContentSize(),
            overflow = TextOverflow.Ellipsis,
            maxLines = if (isOverviewExpanded) Int.MAX_VALUE else maxCollapsedLines,
            onTextLayout = { textLayoutResult ->
                if (!isOverviewExpanded) {
                    showChevron = textLayoutResult.hasVisualOverflow
                }
            },
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
@Preview(showBackground = true)
private fun OverviewTextPreview() {
    KanapTheme { OverviewText(text = dummyMovie.overview, maxCollapsedLines = 3) }
}

@Composable
fun VideoMetadataBar(videoMetadata: VideoMetadata) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Space.S8),
        verticalArrangement = Arrangement.spacedBy(Space.S4),
    ) {
        videoMetadata.resolution.firstOrNull()?.apply { VideoMetadataBarItem(text = this.raw) }
        videoMetadata.videoCodecs.firstOrNull()?.apply { VideoMetadataBarItem(text = this.raw) }
        videoMetadata.displayProfiles.firstOrNull()?.apply {
            val icon =
                when (this) {
                    DisplayProfile.DOLBY_VISION -> CoreR.drawable.ic_dolby
                    else -> null
                }
            VideoMetadataBarItem(text = this.raw, icon = icon)
        }
        videoMetadata.audioCodecs.firstOrNull()?.apply {
            val icon =
                when (this) {
                    AudioCodec.AC3,
                    AudioCodec.EAC3,
                    AudioCodec.TRUEHD -> CoreR.drawable.ic_dolby
                    else -> null
                }
            VideoMetadataBarItem(text = this.raw, icon = icon)
        }
        videoMetadata.audioChannels.firstOrNull()?.apply { VideoMetadataBarItem(text = this.raw) }
    }
}

@Composable
fun VideoMetadataBarItem(text: String, @DrawableRes icon: Int? = null) {
    Row(
        modifier =
            Modifier.clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .padding(
                    horizontal = Space.S8,
                    vertical = Space.S4,
                ),
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(painter = painterResource(icon), contentDescription = null)
        }
        Text(text = text, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
@Preview(showBackground = true)
private fun VideoMetadataBarPreview() {
    KanapTheme { VideoMetadataBar(videoMetadata = dummyVideoMetadata) }
}

@Composable
fun ActorsRow(
    actors: List<KanapItemPerson>,
    onActorClick: (personId: UUID) -> Unit,
    contentPadding: PaddingValues,
) {
    SectionHeader(
        title = stringResource(CoreR.string.cast_amp_crew),
        modifier = Modifier.padding(contentPadding),
    )
    LazyRow(
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(Space.S16),
    ) {
        items(items = actors, key = { person -> "${person.id}:${person.role}" }) { person ->
            PersonItem(person = person, onClick = { onActorClick(person.id) })
        }
    }
}

@Composable
fun PersonItem(person: KanapItemPerson, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interactionSource = remember { MutableInteractionSource() }
    Column(
        modifier =
            modifier
                .width(110.dp)
                .clip(MaterialTheme.shapes.small)
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                ),
    ) {
        AsyncImage(
            model = person.image.uri,
            contentDescription = null,
            modifier =
                Modifier.size(110.dp)
                    .clip(rememberPressedCookieShape(interactionSource))
                    .background(MaterialTheme.colorScheme.surfaceContainer),
            alignment = Alignment.TopCenter,
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.height(Space.S4))
        Text(
            text = person.name,
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = person.role,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.8f),
            overflow = TextOverflow.Ellipsis,
            maxLines = 1,
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(2.dp))
    }
}

@Composable
@Preview(showBackground = true)
private fun PersonItemPreview() {
    KanapTheme { PersonItem(person = dummyPerson, onClick = {}) }
}
