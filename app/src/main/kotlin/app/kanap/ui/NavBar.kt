package app.kanap.ui

import android.view.accessibility.AccessibilityManager
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.compose.ui.util.lerp
import androidx.navigation3.runtime.NavKey
import app.kanap.core.R as CoreR
import app.kit.theme.Space

data class TabBarItem(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
    val route: NavKey,
    val enabled: Boolean = true,
)

private const val COMPACT_SLOP_PX = 6f
private val FadeReach = 40.dp

internal fun compactAfterScroll(compact: Boolean, consumed: Float, available: Float): Boolean =
    when {
        consumed < -COMPACT_SLOP_PX -> true
        consumed > COMPACT_SLOP_PX || available > COMPACT_SLOP_PX -> false
        else -> compact
    }

@Composable
internal fun rememberTouchExploration(): Boolean {
    val context = LocalContext.current
    val manager = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    var enabled by remember(manager) { mutableStateOf(manager.isTouchExplorationEnabled) }
    DisposableEffect(manager) {
        val listener = AccessibilityManager.TouchExplorationStateChangeListener { enabled = it }
        manager.addTouchExplorationStateChangeListener(listener)
        onDispose { manager.removeTouchExplorationStateChangeListener(listener) }
    }
    return enabled
}

@Composable
internal fun floatingNavBarSpace(): Dp =
    FloatingToolbarDefaults.ContainerSize +
        FloatingToolbarDefaults.ScreenOffset +
        WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

@Composable
internal fun KanapNavBar(
    items: List<TabBarItem>,
    selectedRoute: NavKey,
    visible: Boolean,
    onSelect: (TabBarItem) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onSearch: (() -> Unit)? = null,
) {
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effects = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = slideInVertically(spatial) { it } + fadeIn(effects),
        exit = slideOutVertically(spatial) { it } + fadeOut(effects),
    ) {
        val dock by
            animateFloatAsState(
                targetValue = if (compact) 1f else 0f,
                animationSpec = MaterialTheme.motionScheme.defaultSpatialSpec(),
                label = "dock",
            )
        val surface = MaterialTheme.colorScheme.surface
        Box(
            modifier =
                Modifier.fillMaxWidth().height(floatingNavBarSpace()).drawBehind {
                    drawFade(surface, dock.coerceIn(0f, 1f))
                },
            contentAlignment = Alignment.TopCenter,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = Space.S8),
                horizontalArrangement = Arrangement.spacedBy(Space.S8),
            ) {
                NavTabs(
                    items = items,
                    selectedRoute = selectedRoute,
                    compact = compact,
                    elevation = lerp(6.dp, 3.dp, dock.coerceIn(0f, 1f)),
                    onSelect = onSelect,
                    modifier = Modifier.weight(1f, fill = false),
                )
                onSearch?.let {
                    SearchButton(
                        onClick = it,
                        elevation = lerp(6.dp, 3.dp, dock.coerceIn(0f, 1f)),
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawFade(surface: Color, dock: Float) {
    val reach = FadeReach.toPx()
    drawRect(
        brush =
            Brush.verticalGradient(
                0f to surface.copy(alpha = 0f),
                lerp(0.6f, 0.45f, dock) to surface.copy(alpha = lerp(0.45f, 0.8f, dock)),
                lerp(1f, 0.8f, dock) to surface.copy(alpha = lerp(0.75f, 1f, dock)),
                startY = -reach,
                endY = size.height,
            ),
        topLeft = Offset(0f, -reach),
        size = Size(size.width, size.height + reach),
    )
}

@Composable
private fun isDarkScheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
internal fun barColor(): Color =
    if (isDarkScheme()) MaterialTheme.colorScheme.surfaceContainerHighest
    else MaterialTheme.colorScheme.surfaceContainerLowest

@Composable
internal fun Modifier.barEdge(): Modifier =
    if (isDarkScheme()) border(1.dp, Color.White.copy(alpha = 0.08f), CircleShape) else this

@Composable
private fun SearchButton(onClick: () -> Unit, elevation: Dp) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(FloatingToolbarDefaults.ContainerSize).barEdge(),
        shape = CircleShape,
        color = barColor(),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = elevation,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(CoreR.drawable.ic_search),
                contentDescription = stringResource(CoreR.string.search),
            )
        }
    }
}

@Composable
private fun NavTabs(
    items: List<TabBarItem>,
    selectedRoute: NavKey,
    compact: Boolean,
    elevation: Dp,
    onSelect: (TabBarItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    HorizontalFloatingToolbar(
        expanded = true,
        modifier =
            modifier
                .graphicsLayer {
                    shape = CircleShape
                    shadowElevation = elevation.toPx()
                }
                .barEdge()
                .selectableGroup(),
        colors =
            FloatingToolbarDefaults.standardFloatingToolbarColors(
                toolbarContainerColor = barColor(),
            ),
        expandedShadowElevation = 0.dp,
        collapsedShadowElevation = 0.dp,
    ) {
        val motion = MaterialTheme.motionScheme
        val scheme = MaterialTheme.colorScheme
        items.forEach { item ->
            val selected = item.route == selectedRoute
            val title = stringResource(item.title)
            val description =
                if (compact) stringResource(CoreR.string.nav_show_tabs, title) else title
            AnimatedVisibility(
                visible = selected || !compact,
                enter =
                    fadeIn(motion.fastEffectsSpec()) + expandHorizontally(motion.fastSpatialSpec()),
                exit =
                    fadeOut(motion.fastEffectsSpec()) +
                        shrinkHorizontally(motion.fastSpatialSpec()),
            ) {
                val padding by
                    animateDpAsState(
                        targetValue = if (selected && !compact) 20.dp else Space.S12,
                        animationSpec = motion.fastSpatialSpec(),
                        label = "tab padding",
                    )
                val container by
                    animateColorAsState(
                        targetValue = if (selected) scheme.primaryContainer else Color.Transparent,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "tab container",
                    )
                val content by
                    animateColorAsState(
                        targetValue =
                            if (selected) scheme.onPrimaryContainer else scheme.onSurfaceVariant,
                        animationSpec = motion.fastEffectsSpec(),
                        label = "tab content",
                    )
                Row(
                    modifier =
                        Modifier.height(48.dp)
                            .clip(CircleShape)
                            .background(container)
                            .selectable(
                                selected = selected,
                                enabled = item.enabled,
                                role = Role.Tab,
                                onClick = { onSelect(item) },
                            )
                            .semantics { contentDescription = description }
                            .padding(horizontal = padding.coerceAtLeast(0.dp))
                            .animateContentSize(motion.fastSpatialSpec()),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(item.icon),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = content,
                    )
                    AnimatedVisibility(
                        visible = selected && !compact,
                        enter =
                            fadeIn(motion.fastEffectsSpec()) +
                                expandHorizontally(motion.fastSpatialSpec()),
                        exit =
                            fadeOut(motion.fastEffectsSpec()) +
                                shrinkHorizontally(motion.fastSpatialSpec()),
                    ) {
                        Text(
                            text = title,
                            modifier = Modifier.padding(start = Space.S8).clearAndSetSemantics {},
                            color = content,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLargeEmphasized,
                        )
                    }
                }
            }
        }
    }
}
