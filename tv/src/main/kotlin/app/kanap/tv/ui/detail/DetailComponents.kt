package app.kanap.tv.ui.detail

import android.net.Uri
import android.widget.Toast
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.tv.material3.Button
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItem
import app.kanap.data.model.KanapItemPerson
import app.kanap.tv.ui.components.DecorativeIcon
import app.kanap.tv.ui.components.Yellow
import app.kanap.viewmodel.detail.ItemChange
import app.kit.theme.Space
import coil3.compose.AsyncImage

@Composable
fun DetailBackdrop(backdrop: Uri?, content: @Composable BoxScope.() -> Unit) {
    var size by remember { mutableStateOf(Size.Zero) }
    Box(
        modifier =
            Modifier.fillMaxSize().onGloballyPositioned { coordinates ->
                size = coordinates.size.toSize()
            },
    ) {
        AsyncImage(
            model = backdrop,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        if (size != Size.Zero) {
            Box(
                modifier =
                    Modifier.fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                listOf(Color.Black.copy(alpha = .2f), Color.Black),
                                center = Offset(size.width, 0f),
                                radius = size.width * .8f,
                            ),
                        ),
            )
        }
        content()
    }
}

@Composable
fun DetailHeader(
    item: KanapItem,
    date: String?,
    officialRating: String?,
    communityRating: Float?,
    trailer: String?,
    genres: List<String>,
    director: KanapItemPerson?,
    writers: List<KanapItemPerson>,
    focusRequester: FocusRequester,
    onPlayClick: () -> Unit,
    onChange: (ItemChange) -> Unit,
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val locale = LocalConfiguration.current.locales.get(0)

    Text(text = item.name, style = MaterialTheme.typography.displayMedium)
    if (item.originalTitle != item.name) {
        item.originalTitle?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
    }
    Spacer(modifier = Modifier.height(Space.S8))
    Row(horizontalArrangement = Arrangement.spacedBy(Space.S8)) {
        date?.let { Text(text = it, style = MaterialTheme.typography.labelMedium) }
        Text(
            text = stringResource(CoreR.string.runtime_minutes, item.runtimeTicks.div(600000000)),
            style = MaterialTheme.typography.labelMedium,
        )
        officialRating?.let { Text(text = it, style = MaterialTheme.typography.labelMedium) }
        communityRating?.let {
            Row {
                DecorativeIcon(
                    icon = CoreR.drawable.ic_star,
                    tint = Yellow,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(Space.S4))
                Text(
                    text = String.format(locale, "%.1f", it),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }
    Spacer(modifier = Modifier.height(Space.S16))
    Text(
        text = item.overview,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(640.dp),
    )
    Spacer(modifier = Modifier.height(Space.S24))
    Row(horizontalArrangement = Arrangement.spacedBy(Space.S16)) {
        DetailButton(
            onClick = onPlayClick,
            icon = CoreR.drawable.ic_play,
            text = CoreR.string.play,
            modifier = Modifier.focusRequester(focusRequester),
        )
        trailer?.let {
            DetailButton(
                onClick = {
                    try {
                        uriHandler.openUri(it)
                    } catch (e: IllegalArgumentException) {
                        Toast.makeText(context, e.localizedMessage, Toast.LENGTH_SHORT).show()
                    }
                },
                icon = CoreR.drawable.ic_film,
                text = CoreR.string.watch_trailer,
            )
        }
        DetailButton(
            onClick = { onChange(ItemChange(played = !item.played)) },
            icon = CoreR.drawable.ic_check,
            text = if (item.played) CoreR.string.unmark_as_played else CoreR.string.mark_as_played,
            active = item.played,
        )
        DetailButton(
            onClick = { onChange(ItemChange(favorite = !item.favorite)) },
            icon = if (item.favorite) CoreR.drawable.ic_heart_filled else CoreR.drawable.ic_heart,
            text =
                if (item.favorite) CoreR.string.remove_from_favorites
                else CoreR.string.add_to_favorites,
            active = item.favorite,
        )
    }
    Spacer(modifier = Modifier.height(Space.S24))
    Row(horizontalArrangement = Arrangement.spacedBy(Space.S32)) {
        DetailCredit(label = CoreR.string.genres, value = genres.joinToString())
        director?.let { DetailCredit(label = CoreR.string.director, value = it.name) }
        DetailCredit(label = CoreR.string.writers, value = writers.joinToString { it.name })
    }
}

@Composable
private fun DetailButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    @StringRes text: Int,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    Button(onClick = onClick, modifier = modifier) {
        DecorativeIcon(
            icon = icon,
            tint = if (active) Color.Red else LocalContentColor.current,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(id = text))
    }
}

@Composable
private fun DetailCredit(@StringRes label: Int, value: String) {
    Column {
        Text(
            text = stringResource(id = label),
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = .5f),
        )
        Text(text = value, style = MaterialTheme.typography.bodyMedium)
    }
}
