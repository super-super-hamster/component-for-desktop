package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.interaction.*
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun ClickItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null,
    iconFilter: ColorFilter? = null,
    animatePress: Boolean = true
) {
    ArrowItemRow(title, icon, description, modifier.clip(squircleShapeSmall), onClick, animatePress, iconFilter = iconFilter)
}

/** [expanded] 由调用方控制。只有标题行触发展开和折叠，[content] 在分隔线下方独立交互。 */
@Composable
fun FoldItem(
    title: String,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null,
    iconFilter: ColorFilter? = null,
    animatePress: Boolean = true,
    content: @Composable () -> Unit
) {
    val progress = rememberFoldProgress(expanded, ComponentMotion.fold)
    val expansion = stringResource(if (expanded) Res.string.expanded else Res.string.collapsed)
    Column(modifier.fillMaxWidth().clip(squircleShapeSmall)) {
        ArrowItemRow(
            title, icon, description,
            modifier = Modifier.semantics {
                stateDescription = expansion
                if (expanded) collapse { onExpandedChange(false); true }
                else expand { onExpandedChange(true); true }
            },
            onClick = { onExpandedChange(!expanded) },
            animatePress = animatePress,
            progress = progress,
            iconFilter = iconFilter
        )
        FoldContent(expanded, progress) {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = componentStyle.divider
                )
                content()
            }
        }
    }
}

@Composable
private fun ArrowItemRow(
    title: String,
    icon: Painter?,
    description: String?,
    modifier: Modifier,
    onClick: () -> Unit,
    animatePress: Boolean,
    progress: State<Float>? = null,
    iconFilter: ColorFilter? = null
) {
    val source = remember { MutableInteractionSource() }
    ItemRow(
        title, icon, description,
        modifier.actionFeedback(row = true, source = source, animatePress = animatePress, onClick = onClick), iconFilter
    ) {
        if (progress == null) {
            Image(painterResource(Res.drawable.right_line), null, Modifier.size(20.dp).forwardArrow(source, animatePress = animatePress), colorFilter = componentStyle.iconFilter)
        } else {
            FoldArrow(progress, modifier = Modifier.size(20.dp).mirrorForRtl(), tint = componentStyle.text)
        }
    }
}

@Composable
fun SwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null,
    readOnly: Boolean = false,
    animatePress: Boolean = true
) {
    ItemRow(
        title, icon, description,
        modifier.clip(squircleShapeSmall).controlOpacity(readOnly = readOnly)
            .controlToggle(checked, readOnly, Role.Switch, onCheckedChange, row = true, animatePress = animatePress)
    ) {
        Switch(checked = checked, onCheckedChange = null, size = 44.dp)
    }
}

@Composable
fun RadioItem(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null,
    readOnly: Boolean = false,
    animatePress: Boolean = true
) {
    ItemRow(
        title, icon, description,
        modifier.clip(squircleShapeSmall).radioSelection(selected, readOnly, onClick, row = true, animatePress = animatePress)
    ) {
        Radio(selected = selected, onClick = null)
    }
}

@Composable
fun CheckItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null,
    readOnly: Boolean = false,
    animatePress: Boolean = true
) = CheckItem(title, ToggleableState(checked), onCheckedChange, modifier, icon, description, readOnly, animatePress)

@Composable
fun CheckItem(
    title: String,
    state: ToggleableState,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null,
    readOnly: Boolean = false,
    animatePress: Boolean = true
) {
    ItemRow(title, icon, description, modifier.clip(squircleShapeSmall)
        .controlOpacity(readOnly = readOnly).checkSelection(state, readOnly, true, onCheckedChange, animatePress)) {
        CheckBox(state = state, onCheckedChange = null, size = 26.dp)
    }
}

@Composable
private fun ItemRow(
    title: String,
    icon: Painter?,
    description: String?,
    modifier: Modifier,
    iconFilter: ColorFilter? = null,
    trailingContent: @Composable () -> Unit
) {
    val colors = componentStyle.fields()
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp), colorFilter = iconFilter)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.hintColor
                )
            }
        }
        trailingContent()
    }
}
