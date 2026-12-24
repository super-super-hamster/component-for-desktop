package com.hamster.destop.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.controlOpacity
import com.hamster.destop.component.function.noRippleClickable
import com.hamster.destop.component.parameter.FieldDefaults
import com.hamster.destop.component.parameter.squircleShapeSmall
import component.shared.generated.resources.Res
import component.shared.generated.resources.right_line
import org.jetbrains.compose.resources.painterResource

@Composable
fun ClickItem(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Painter? = null,
    description: String? = null
) {
    ArrowItemRow(title, icon, description, modifier.clip(squircleShapeSmall), onClick)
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
    content: @Composable () -> Unit
) {
    Column(modifier.fillMaxWidth().clip(squircleShapeSmall)) {
        ArrowItemRow(
            title, icon, description,
            modifier = Modifier.semantics {
                stateDescription = if (expanded) "已展开" else "已折叠"
                if (expanded) collapse { onExpandedChange(false); true }
                else expand { onExpandedChange(true); true }
            },
            onClick = { onExpandedChange(!expanded) },
            expanded = expanded
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(250), expandFrom = Alignment.Top),
            exit = shrinkVertically(tween(250), shrinkTowards = Alignment.Top)
        ) {
            Column(Modifier.fillMaxWidth()) {
                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    color = FieldDefaults.colors().borderColor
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
    expanded: Boolean? = null
) {
    ItemRow(
        title, icon, description,
        modifier.noRippleClickable(onClick = onClick)
    ) {
        if (expanded == null) {
            Image(painterResource(Res.drawable.right_line), null, Modifier.size(20.dp))
        } else {
            LottieIcon(LottieIcons.FoldArrow, atEnd = expanded)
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
    readOnly: Boolean = false
) {
    ItemRow(
        title, icon, description,
        modifier.itemToggle(checked, readOnly, Role.Switch, onCheckedChange)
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
    readOnly: Boolean = false
) {
    ItemRow(
        title, icon, description,
        modifier.clip(squircleShapeSmall).radioSelection(selected, readOnly, onClick)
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
    readOnly: Boolean = false
) {
    ItemRow(
        title, icon, description,
        modifier.itemToggle(checked, readOnly, Role.Checkbox, onCheckedChange)
    ) {
        CheckBox(checked = checked, onCheckedChange = null, size = 26.dp)
    }
}

private fun Modifier.itemToggle(
    checked: Boolean,
    readOnly: Boolean,
    role: Role,
    onCheckedChange: (Boolean) -> Unit
) = clip(squircleShapeSmall)
    .controlOpacity(readOnly = readOnly)
    .controlToggle(checked, readOnly, role, onCheckedChange)

@Composable
private fun ItemRow(
    title: String,
    icon: Painter?,
    description: String?,
    modifier: Modifier,
    trailingContent: @Composable () -> Unit
) {
    val colors = FieldDefaults.colors()
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = colors.textColor,
                maxLines = 1,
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
