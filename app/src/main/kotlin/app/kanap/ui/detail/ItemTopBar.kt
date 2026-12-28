package app.kanap.ui.detail

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import app.kanap.core.R as CoreR
import app.kanap.ui.components.rememberSafePadding
import app.kanap.ui.theme.KanapTheme
import app.kit.theme.Space

private val HeaderPosterRise = 96.dp

@Composable
fun ItemTopBar(
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    title: String? = null,
    scroll: (() -> Int)? = null,
    content: @Composable RowScope.(colors: ButtonColors) -> Unit = {},
) {
    val safePadding = rememberSafePadding()
    val density = LocalDensity.current
    val barHeight = safePadding.top + 64.dp
    val collapseStart =
        with(density) {
                (HeaderHeight - HeaderSheetCorner - HeaderPosterRise - barHeight).toPx()
            }
            .coerceAtLeast(0f)
    val collapseRange = with(density) { 40.dp.toPx() }
    val titleStart =
        with(density) { (HeaderHeight - HeaderSheetCorner - Space.S16 - barHeight).toPx() }
    val progress = {
        scroll?.let { ((it() - collapseStart) / collapseRange).coerceIn(0f, 1f) } ?: 0f
    }
    val currentScroll by rememberUpdatedState(scroll)
    val covered by
        remember(collapseStart, collapseRange) {
            derivedStateOf {
                (currentScroll?.invoke() ?: 0) > collapseStart + collapseRange / 2
            }
        }
    val titled by
        remember(titleStart) {
            derivedStateOf { (currentScroll?.invoke() ?: 0) > titleStart }
        }
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Color>()
    val container by
        animateColorAsState(
            if (covered) Color.Black.copy(alpha = 0f) else Color.Black.copy(alpha = 0.6f),
            effects,
            label = "button container",
        )
    val contentColor by
        animateColorAsState(
            if (covered) MaterialTheme.colorScheme.onSurface else Color.White,
            effects,
            label = "button content",
        )
    val bar = MaterialTheme.colorScheme.surfaceContainer
    if (scroll != null) HeaderStatusBarIcons(light = !covered)

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .graphicsLayer { shadowElevation = 3.dp.toPx() * progress() }
                .drawBehind { drawRect(bar, alpha = progress()) }
                .padding(
                    start = safePadding.start + Space.S8,
                    top = safePadding.top + Space.S8,
                    end = safePadding.end + Space.S8,
                    bottom = Space.S8,
                ),
        horizontalArrangement = Arrangement.spacedBy(Space.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val colors =
            IconButtonDefaults.iconButtonColors(
                containerColor = container,
                contentColor = contentColor,
            )
        IconButton(
            shapes = IconButtonDefaults.shapes(),
            onClick = onBackClick,
            colors = colors,
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_arrow_left),
                contentDescription = stringResource(CoreR.string.back),
            )
        }
        IconButton(
            shapes = IconButtonDefaults.shapes(),
            onClick = onHomeClick,
            colors = colors,
        ) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_home),
                contentDescription = stringResource(CoreR.string.title_home),
            )
        }
        content(
            ButtonDefaults.buttonColors(containerColor = container, contentColor = contentColor),
        )
        title?.let {
            AnimatedVisibility(
                visible = titled,
                modifier = Modifier.weight(1f),
                enter = fadeIn() + slideInVertically { height -> height / 2 },
                exit = fadeOut() + slideOutVertically { height -> height / 2 },
            ) {
                Text(
                    text = it,
                    modifier = Modifier.padding(start = Space.S8).clearAndSetSemantics {},
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.titleLargeEmphasized,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun HeaderStatusBarIcons(light: Boolean) {
    val view = LocalView.current
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    LifecycleResumeEffect(light, dark) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = !light && !dark
        onPauseOrDispose { controller?.isAppearanceLightStatusBars = !dark }
    }
}

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Composable
@Preview(showBackground = true)
private fun ItemTopBarPreview() {
    KanapTheme { ItemTopBar(onBackClick = {}, onHomeClick = {}) }
}
