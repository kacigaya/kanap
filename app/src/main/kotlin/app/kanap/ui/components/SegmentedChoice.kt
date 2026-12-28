package app.kanap.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.kit.theme.Space

internal class Segment(val label: String, @param:DrawableRes val icon: Int)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SegmentedChoice(
    options: List<Segment>,
    selected: Int,
    onSelect: (Int) -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    iconsOnly: Boolean = false,
) {
    val scheme = MaterialTheme.colorScheme
    val largeText = LocalDensity.current.fontScale >= 1.5f && !iconsOnly
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .then(
                    if (largeText) Modifier.horizontalScroll(rememberScrollState()) else Modifier,
                )
                .selectableGroup()
                .semantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        options.forEachIndexed { index, option ->
            ToggleButton(
                checked = index == selected,
                onCheckedChange = { onSelect(index) },
                modifier =
                    (if (largeText) Modifier else Modifier.weight(1f)).semantics {
                        role = Role.RadioButton
                        this.selected = index == selected
                    },
                shapes =
                    when (index) {
                        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                        options.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                    },
                colors =
                    ToggleButtonDefaults.colors(
                        containerColor = scheme.surfaceContainerHigh,
                        contentColor = scheme.onSurfaceVariant,
                        checkedContainerColor = scheme.primaryContainer,
                        checkedContentColor = scheme.onPrimaryContainer,
                    ),
                contentPadding = PaddingValues(horizontal = if (largeText) Space.S16 else Space.S4),
            ) {
                Icon(
                    painter = painterResource(option.icon),
                    contentDescription = option.label.takeIf { iconsOnly },
                    modifier = Modifier.size(if (iconsOnly) 20.dp else 18.dp),
                )
                if (!iconsOnly) {
                    Spacer(Modifier.width(6.dp))
                    Text(text = option.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
