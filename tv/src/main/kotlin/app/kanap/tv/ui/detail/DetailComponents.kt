package app.kanap.tv.ui.detail

import android.net.Uri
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import androidx.tv.material3.Button
import androidx.tv.material3.Icon
import androidx.tv.material3.LocalContentColor
import androidx.tv.material3.MaterialTheme
import androidx.tv.material3.Text
import app.kanap.core.R as CoreR
import app.kanap.data.model.KanapItemPerson
import app.kanap.tv.ui.components.Yellow
import app.kit.theme.Space
import coil3.compose.AsyncImage
import java.util.Locale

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
fun DetailTitle(name: String, originalTitle: String?) {
    Text(text = name, style = MaterialTheme.typography.displayMedium)
    if (originalTitle != name) {
        originalTitle?.let { Text(text = it, style = MaterialTheme.typography.bodyMedium) }
    }
}

@Composable
fun DetailMetadata(
    runtimeTicks: Long,
    officialRating: String?,
    communityRating: Float?,
    locale: Locale,
) {
    Text(
        text =
            stringResource(
                CoreR.string.runtime_minutes,
                runtimeTicks.div(600000000),
            ),
        style = MaterialTheme.typography.labelMedium,
    )
    officialRating?.let { Text(text = it, style = MaterialTheme.typography.labelMedium) }
    communityRating?.let {
        Row {
            Icon(
                painter = painterResource(id = CoreR.drawable.ic_star),
                contentDescription = null,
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

@Composable
fun DetailOverview(overview: String) {
    Text(
        text = overview,
        style = MaterialTheme.typography.bodyMedium,
        maxLines = 4,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.width(640.dp),
    )
}

@Composable
fun DetailButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    @StringRes text: Int,
    modifier: Modifier = Modifier,
) {
    Button(onClick = onClick, modifier = modifier) {
        Icon(painter = painterResource(id = icon), contentDescription = null)
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(id = text))
    }
}

@Composable
fun DetailToggleButton(
    onClick: () -> Unit,
    @DrawableRes icon: Int,
    @StringRes text: Int,
    active: Boolean,
) {
    Button(onClick = onClick) {
        Icon(
            painter = painterResource(id = icon),
            contentDescription = null,
            tint = if (active) Color.Red else LocalContentColor.current,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = stringResource(id = text))
    }
}

@Composable
fun DetailCredits(
    genres: List<String>,
    director: KanapItemPerson?,
    writers: List<KanapItemPerson>,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(Space.S32),
    ) {
        Column {
            Text(
                text = stringResource(id = CoreR.string.genres),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = .5f),
            )
            Text(
                text = genres.joinToString(),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        director?.let { person ->
            Column {
                Text(
                    text = stringResource(id = CoreR.string.director),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = .5f),
                )
                Text(
                    text = person.name,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        Column {
            Text(
                text = stringResource(id = CoreR.string.writers),
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = .5f),
            )
            Text(
                text = writers.joinToString { it.name },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
