package com.hamster.destop.component.function.popup

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.CheckIcon
import com.hamster.destop.component.function.interaction.isHighlighted
import com.hamster.destop.component.function.navigation.PopupNavigation
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.rememberCheckComposition
import io.github.alexzhirkevich.compottie.LottieComposition

internal class Selection<T : Any>(
    val multiple: Boolean,
    val hasSelection: Boolean,
    val key: (T) -> Any,
    val selected: (T) -> Boolean,
    val select: (T) -> Unit
)

internal fun <T : Any> singleSelection(
    value: T?, key: (T) -> Any, change: (T) -> Unit
): Selection<T> {
    val current = value?.let(key)
    return Selection(false, current != null, key, { current != null && key(it) == current }) {
        if (current == null || key(it) != current) change(it)
    }
}

internal fun <T : Any> multiSelection(
    values: Set<T>, key: (T) -> Any, change: (Set<T>) -> Unit
): Selection<T> {
    val keys = values.mapTo(mutableSetOf(), key)
    return Selection(true, keys.isNotEmpty(), key, { keys.isNotEmpty() && key(it) in keys }) { item ->
        val id = key(item)
        change(if (id in keys) values.filterNotTo(linkedSetOf()) { key(it) == id } else values + item)
    }
}

@Composable
internal fun <T : Any> BoxScope.OptionPanel(
    expanded: Boolean,
    config: PopupConfig,
    options: List<T>,
    selection: Selection<T>,
    label: (T) -> String,
    enabled: (T) -> Boolean,
    custom: (@Composable (T) -> Unit)?,
    navigation: PopupNavigation<T>,
    closeOnSelect: Boolean,
    defaultShape: Shape,
    defaultSize: PopupSize = PopupSize(),
    onDismiss: () -> Unit
) {
    val choose: (T) -> Unit = { option ->
        if (expanded && enabled(option)) {
            navigation.highlight(option)
            selection.select(option)
            if (closeOnSelect) onDismiss()
        }
    }
    AnchoredPanel(
        expanded, config, onDismiss, defaultShape, defaultSize,
        onKey = { navigation.onKey(it, choose = choose) }
    ) {
        OptionList(options, selection, label, enabled, custom, navigation.index, choose)
    }
}

@Composable
private fun <T : Any> OptionList(
    options: List<T>,
    selection: Selection<T>,
    label: (T) -> String,
    enabled: (T) -> Boolean,
    custom: (@Composable (T) -> Unit)?,
    highlightedIndex: Int,
    onChoose: (T) -> Unit
) {
    val check = rememberCheckComposition()
    PopupList(highlightedIndex) {
        itemsIndexed(options, key = { _, item -> selection.key(item) }) { index, option ->
            SelectOptionItem(
                selected = selection.selected(option),
                multiple = selection.multiple,
                enabled = enabled(option),
                highlighted = index == highlightedIndex,
                check = check,
                onClick = { onChoose(option) }
            ) {
                if (custom != null) custom(option)
                else Text(label(option), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun SelectOptionItem(
    selected: Boolean,
    multiple: Boolean,
    enabled: Boolean,
    highlighted: Boolean,
    check: LottieComposition?,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val action = if (multiple) {
        Modifier.toggleable(
            value = selected,
            onValueChange = { onClick() },
            enabled = enabled,
            interactionSource = interactions,
            indication = null,
            role = Role.Checkbox
        )
    } else {
        Modifier.selectable(
            selected = selected,
            onClick = onClick,
            enabled = enabled,
            interactionSource = interactions,
            indication = null,
            role = Role.RadioButton
        )
    }
    Row(
        modifier = Modifier
            .popupItem(enabled, interactions.isHighlighted(enabled, highlighted))
            .then(action)
            .heightIn(min = popupItemMinHeight)
            .padding(popupItemPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f).padding(end = 8.dp)) { content() }
        CheckIcon(
            composition = check,
            visible = selected,
            modifier = Modifier.size(22.dp)
        )
    }
}
