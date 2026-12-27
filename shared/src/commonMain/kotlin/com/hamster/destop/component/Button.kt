package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.interaction.controlFeedback
import com.hamster.destop.component.function.interaction.controlOpacity
import com.hamster.destop.component.function.interaction.hoverBackground
import com.hamster.destop.component.function.interaction.noRippleClickable
import com.hamster.destop.component.function.interaction.pressScale
import com.hamster.destop.component.function.navigation.rememberPopupNavigation
import com.hamster.destop.component.function.popup.OptionPanel
import com.hamster.destop.component.function.popup.Selection
import com.hamster.destop.component.function.popup.multiSelection
import com.hamster.destop.component.function.popup.singleSelection
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShape
import com.hamster.destop.component.parameter.squircleShapeSmall

@Composable
fun IconButton(
    icon: Painter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = componentStyle.hover,
    size: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    contentDescription: String? = null,
    shape: Shape = squircleShapeSmall,
    enabled: Boolean = true,
    tint: Color = Color.Unspecified,
    animatePress: Boolean = true
) {
    IconButton(onClick, modifier, backgroundColor, hoverColor, size, shape, enabled, animatePress) {
        Image(
            painter = icon,
            colorFilter = if (tint == Color.Unspecified) null else androidx.compose.ui.graphics.ColorFilter.tint(tint),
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
    hoverColor: Color = componentStyle.hover,
    size: Dp = 36.dp,
    shape: Shape = squircleShapeSmall,
    enabled: Boolean = true,
    animatePress: Boolean = true,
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
        animatePress = animatePress,
        content = content
    )
}

@Composable
fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color.Unspecified,
    hoverColor: Color = Color.Unspecified,
    shape: Shape = squircleShapeSmall,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    enabled: Boolean = true,
    prominent: Boolean = false,
    animatePress: Boolean = true,
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val style = componentStyle
    val fill = if (backgroundColor != Color.Unspecified) backgroundColor else if (prominent) style.accent else style.hover
    val foreground = when {
        fill.alpha < 1f -> LocalContentColor.current
        fill == style.hover -> style.text
        fill.luminance() < 0.18f -> Color.White
        else -> Color.Black
    }
    val hover = when {
        hoverColor != Color.Unspecified -> hoverColor
        prominent -> androidx.compose.ui.graphics.lerp(fill, foreground, 0.08f)
        else -> style.pressed
    }

    Box(
        modifier = modifier
            .controlOpacity(enabled)
            .pressScale(interactionSource, enabled && animatePress)
            .clip(shape)
            .hoverBackground(interactionSource, enabled, background = fill, hover = hover)
            .controlFeedback(
                interactionSource, enabled, shape,
                focusColor = if (prominent || fill == style.accent) foreground else style.accent,
                animatePress = animatePress
            )
            .noRippleClickable(enabled, interactionSource, onClick = onClick)
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides foreground) { content() }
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
    val active = options.any(optionEnabled)
    var expanded by remember(active) { mutableStateOf(false) }
    val navigation = rememberPopupNavigation(options, selection.key, optionEnabled)
    fun open() {
        if (!active) return
        if (selection.hasSelection) {
            navigation.highlightAt(options.indexOfFirst { optionEnabled(it) && selection.selected(it) })
        } else navigation.clear()
        expanded = true
    }
    Box(modifier, propagateMinConstraints = true) {
        Button(
            enabled = active,
            modifier = Modifier.onPreviewKeyEvent {
                if (active && it.type == KeyEventType.KeyDown && it.key == Key.DirectionDown) {
                    open()
                    if (navigation.current == null) navigation.move(Key.DirectionDown)
                    true
                } else false
            },
            onClick = { if (expanded) expanded = false else open() },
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

