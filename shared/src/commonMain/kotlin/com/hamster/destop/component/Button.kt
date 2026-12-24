package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.*
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.gray4Light
import com.hamster.destop.component.parameter.hoverBackgroundColor
import com.hamster.destop.component.parameter.squircleShape
import com.hamster.destop.component.parameter.squircleShapeSmall

@Composable
fun IconButton(
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = hoverBackgroundColor,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    contentDescription: String? = null,
    shape: Shape = squircleShapeSmall,
    enabled: Boolean = true
) {
    IconButton(onClick, modifier, backgroundColor, hoverColor, size, shape, enabled) {
        Image(
            painter = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(iconSize)
        )
    }
}

@Composable
internal fun IconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = hoverBackgroundColor,
    size: Dp = 36.dp,
    shape: Shape = squircleShapeSmall,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.size(size),
        backgroundColor = backgroundColor,
        hoverColor = hoverColor,
        shape = shape,
        enabled = enabled,
        contentPadding = PaddingValues(0.dp),
        content = content
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = hoverBackgroundColor,
    hoverColor: Color = gray4Light,
    shape: Shape = squircleShapeSmall,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }

    Box(
        modifier = modifier
            .controlOpacity(enabled)
            .clip(shape)
            .hoverBackground(interactionSource, enabled, background = backgroundColor, hover = hoverColor)
            .noRippleClickable(enabled, interactionSource, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * 单选。传入 null 表示尚未选择。optionKey 应为每个选项提供唯一、稳定的标识。
 */
@Composable
fun <T : Any> SelectButton(
    options: List<T>,
    selectedOption: T?,
    onSelectionChange: (T) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: (T) -> String = { it.toString() },
    optionKey: (T) -> Any = { it },
    optionEnabled: (T) -> Boolean = { true },
    optionContent: (@Composable (T) -> Unit)? = null,
    closeOnSelect: Boolean = true,
    shape: Shape = squircleShapeSmall,
    popupConfig: PopupConfig = PopupConfig(),
    content: @Composable () -> Unit
) {
    SelectButtonImpl(
        options, singleSelection(selectedOption, optionKey, onSelectionChange),
        modifier, optionLabel, optionEnabled, optionContent, closeOnSelect, shape,
        popupConfig,
        content
    )
}

/**
 * 多选。每次切换都返回新集合，按 optionKey 匹配重新加载的选项。
 */
@Composable
fun <T : Any> SelectButton(
    options: List<T>,
    selectedOptions: Set<T>,
    onSelectionChange: (Set<T>) -> Unit,
    modifier: Modifier = Modifier,
    optionLabel: (T) -> String = { it.toString() },
    optionKey: (T) -> Any = { it },
    optionEnabled: (T) -> Boolean = { true },
    optionContent: (@Composable (T) -> Unit)? = null,
    closeOnSelect: Boolean = false,
    shape: Shape = squircleShapeSmall,
    popupConfig: PopupConfig = PopupConfig(),
    content: @Composable () -> Unit
) {
    SelectButtonImpl(
        options, multiSelection(selectedOptions, optionKey, onSelectionChange),
        modifier, optionLabel, optionEnabled, optionContent, closeOnSelect, shape,
        popupConfig,
        content
    )
}

@Composable
private fun <T : Any> SelectButtonImpl(
    options: List<T>,
    selection: Selection<T>,
    modifier: Modifier,
    optionLabel: (T) -> String,
    optionEnabled: (T) -> Boolean,
    optionContent: (@Composable (T) -> Unit)?,
    closeOnSelect: Boolean,
    shape: Shape,
    panel: PopupConfig,
    content: @Composable () -> Unit
) {
    var expanded by remember(options.isEmpty()) { mutableStateOf(false) }
    val navigation = rememberPopupNavigation(options, selection.key, optionEnabled, expanded)
    Box(modifier, propagateMinConstraints = true) {
        Button(
            onClick = { expanded = !expanded && options.isNotEmpty() },
            shape = shape,
            content = content
        )
        OptionPanel(
            expanded, panel, options, selection, optionLabel, optionEnabled, optionContent,
            navigation, closeOnSelect, defaultShape = squircleShape, defaultSize = PopupSize(200.dp),
            onDismiss = { expanded = false }
        )
    }
}

