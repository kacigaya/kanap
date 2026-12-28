package app.kanap.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.add
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonColors
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kanap.core.R as CoreR
import app.kit.theme.Space

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun PageTopBar(
    title: String,
    details: String? = null,
    onBack: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(
        modifier =
            Modifier.background(MaterialTheme.colorScheme.surface)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)),
    ) {
        if (onBack != null) {
            IconAction(
                icon = CoreR.drawable.ic_arrow_left,
                label = stringResource(CoreR.string.back),
                onClick = onBack,
                modifier = Modifier.padding(start = Space.S4, top = Space.S8),
            )
        }
        Row(
            modifier =
                Modifier.fillMaxWidth()
                    .padding(
                        start = if (onClose == null) Space.S24 else Space.S12,
                        top = if (onBack == null) 20.dp else Space.S8,
                        end = Space.S12,
                        bottom = Space.S16,
                    ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onClose != null) {
                IconAction(
                    icon = CoreR.drawable.ic_x,
                    label = stringResource(CoreR.string.end_selection),
                    onClick = onClose,
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.displaySmallEmphasized,
                )
                details?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            actions()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun CollapsingTopBar(
    title: String,
    onBack: () -> Unit,
    scrollBehavior: TopAppBarScrollBehavior,
    actions: @Composable RowScope.() -> Unit = {},
) {
    LargeFlexibleTopAppBar(
        title = {
            Text(
                text = title,
                modifier = Modifier.semantics { heading() },
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        navigationIcon = {
            IconAction(
                icon = CoreR.drawable.ic_arrow_left,
                label = stringResource(CoreR.string.back),
                onClick = onBack,
            )
        },
        actions = actions,
        windowInsets =
            WindowInsets.statusBars
                .union(WindowInsets.displayCutout)
                .add(WindowInsets(left = Space.S8, right = Space.S8)),
        scrollBehavior = scrollBehavior,
    )
}

@Composable
internal fun TopFade(scrolled: () -> Boolean) {
    val visible by remember { derivedStateOf(scrolled) }
    val amount by
        animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
            label = "top fade",
        )
    val surface = MaterialTheme.colorScheme.surface
    Box(
        modifier =
            Modifier.fillMaxWidth()
                .height(rememberSafePadding().top + Space.S16)
                .graphicsLayer { alpha = amount }
                .background(
                    Brush.verticalGradient(0.55f to surface, 1f to surface.copy(alpha = 0f)),
                ),
    )
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: @Composable () -> Unit = {},
) {
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            style = MaterialTheme.typography.headlineSmallEmphasized,
        )
        trailing()
    }
}

@Composable
fun ShowAllButton(title: String, onClick: () -> Unit) {
    IconAction(
        icon = CoreR.drawable.ic_arrow_right,
        label = stringResource(CoreR.string.show_all, title),
        onClick = onClick,
        modifier = Modifier.offset(x = Space.S12),
    )
}

@Composable
internal fun IconAction(
    @DrawableRes icon: Int,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: IconButtonColors = IconButtonDefaults.iconButtonColors(),
) {
    IconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        modifier = modifier,
        colors = colors,
    ) {
        Icon(painter = painterResource(icon), contentDescription = label)
    }
}
