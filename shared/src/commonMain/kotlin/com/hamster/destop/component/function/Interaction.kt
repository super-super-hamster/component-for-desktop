package com.hamster.destop.component.function

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.ComponentOpacity
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall

internal fun Modifier.controlOpacity(enabled: Boolean = true, readOnly: Boolean = false): Modifier = when {
    !enabled -> alpha(ComponentOpacity.Disabled)
    readOnly -> alpha(ComponentOpacity.ReadOnly)
    else -> this
}

internal fun Modifier.noRippleClickable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    role: Role = Role.Button,
    onClick: () -> Unit
) = clickable(
    enabled = enabled,
    interactionSource = interactionSource,
    indication = null,
    role = role,
    onClick = onClick
)

@Composable
internal fun MutableInteractionSource.isHighlighted(enabled: Boolean, highlighted: Boolean = false): Boolean {
    val hovered by collectIsHoveredAsState()
    return enabled && (highlighted || hovered)
}

@Composable
internal fun Modifier.hoverBackground(
    interactions: MutableInteractionSource,
    enabled: Boolean,
    highlighted: Boolean = false,
    background: Color = Color.Transparent,
    hover: Color = componentStyle.hover
) = background(if (interactions.isHighlighted(enabled, highlighted)) hover else background)

/** 与选中底色留出间隔，避免同色的焦点环被填充或控件本身的描边覆盖。 */
internal fun Modifier.outerFocusRing(focused: Boolean, shape: Shape, color: Color): Modifier =
    if (!focused) this else drawWithContent {
        drawContent()
        inset(-3.dp.toPx()) {
            drawOutline(shape.createOutline(size, layoutDirection, this), color, style = Stroke(2.dp.toPx()))
        }
    }

/** 点击、勾选和单选共享同一交互源。轮廓不占用布局空间。 */
@Composable
internal fun Modifier.controlFeedback(
    source: MutableInteractionSource,
    enabled: Boolean,
    shape: Shape = squircleShapeSmall,
    row: Boolean = false,
    focusColor: Color = componentStyle.accent,
    outerRing: Boolean = false
): Modifier {
    val style = componentStyle
    val pressed by source.collectIsPressedAsState()
    val focused by source.collectIsFocusedAsState()
    val hover = source.isHighlighted(enabled)
    if (!enabled) return this
    if (outerRing) {
        val ring = if (focused) focusColor else focusColor.copy(alpha = 0.28f)
        val base = outerFocusRing(focused || hover, shape, ring)
        return if (!pressed) base else base.drawWithContent {
            drawContent()
            drawOutline(shape.createOutline(size, layoutDirection, this), style.text.copy(alpha = 0.15f))
        }
    }
    val color = when {
        pressed -> style.text.copy(alpha = 0.15f)
        row && focused -> style.accent.copy(alpha = 0.18f)
        row && hover -> style.hover
        else -> Color.Transparent
    }
    val base = background(color, shape)
    return if (focused && (!row || style.highContrast)) base.border(2.dp, focusColor, shape) else base
}

@Composable
internal fun Modifier.actionFeedback(
    enabled: Boolean = true,
    row: Boolean = false,
    onClick: () -> Unit
): Modifier {
    val source = remember { MutableInteractionSource() }
    return controlFeedback(source, enabled, row = row).noRippleClickable(enabled, source, onClick = onClick)
}

@Composable
internal fun Modifier.mirrorForRtl(): Modifier =
    if (LocalLayoutDirection.current == LayoutDirection.Rtl) scale(-1f, 1f) else this

/** 组内方向键只在可选项之间移动，读出和点击仍由每一行处理。 */
@Composable
internal fun Modifier.radioKeys(
    index: Int,
    focus: List<FocusRequester>,
    enabled: (Int) -> Boolean = { true },
    onSelected: (Int) -> Unit
): Modifier {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return focusRequester(focus[index]).onPreviewKeyEvent { event ->
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val step = when (event.key) {
            Key.DirectionUp -> -1
            Key.DirectionDown -> 1
            Key.DirectionRight -> if (rtl) -1 else 1
            Key.DirectionLeft -> if (rtl) 1 else -1
            else -> return@onPreviewKeyEvent false
        }
        var next = index + step
        while (next in focus.indices && !enabled(next)) next += step
        if (next in focus.indices && focus[next].requestFocus()) onSelected(next)
        true
    }
}
