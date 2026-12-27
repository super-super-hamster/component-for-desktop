package com.hamster.destop.component.function.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.ComponentOpacity
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall
import kotlin.math.abs
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterIsInstance

internal val KeyEvent.isEnter: Boolean
    get() = key == Key.Enter || key == Key.NumPadEnter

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
): Modifier {
    if (background == hover || !enabled) return background(background)
    val active = interactions.isHighlighted(enabled, highlighted)
    val style = componentStyle
    if (style.reduceMotion) return background(if (active) hover else background)
    val progress by animateFloatAsState(if (active) 1f else 0f, tween(ComponentMotion.feedback), label = "Hover")
    val from = if (background.alpha == 0f) hover.copy(alpha = 0f) else background
    return drawBehind { drawRect(lerp(from, hover, progress)) }
}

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
    outerRing: Boolean = false,
    animatePress: Boolean = !row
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
    if (!row) {
        val release = if (animatePress && !style.reduceMotion) animateFloatAsState(
            if (pressed) 0.15f else 0f, tween(if (pressed) 0 else ComponentMotion.feedback),
            label = "PressRelease"
        ) else null
        val base = drawBehind {
            val alpha = if (pressed) 0.15f else release?.value ?: 0f
            if (alpha > 0f) drawOutline(shape.createOutline(size, layoutDirection, this), style.text, alpha)
        }
        return if (focused) base.border(2.dp, focusColor, shape) else base
    }
    val color = when {
        pressed -> style.text.copy(alpha = 0.15f)
        focused -> style.accent.copy(alpha = 0.18f)
        hover -> style.hover
        else -> Color.Transparent
    }
    val base = pressScale(source, animatePress).background(color, shape)
    return if (focused && style.highContrast) base.border(2.dp, focusColor, shape) else base
}

/** 按钮和条目只缩放绘制内容，保留原点击区域。连续按压从当前进度接续。 */
@Composable
internal fun Modifier.pressScale(source: MutableInteractionSource, enabled: Boolean): Modifier {
    if (!enabled || componentStyle.reduceMotion) return this
    val depth = remember(source) { Animatable(0f) }
    LaunchedEffect(source) {
        source.interactions.filterIsInstance<PressInteraction>().collectLatest { event ->
            when (event) {
                is PressInteraction.Press -> depth.animateTo(1f, tween(85))
                is PressInteraction.Release -> {
                    if (depth.value < 0.55f) depth.animateTo(0.55f, tween(40))
                    depth.animateTo(0f, spring(dampingRatio = 0.7f, stiffness = 600f))
                }
                is PressInteraction.Cancel -> depth.animateTo(0f, tween(ComponentMotion.feedback))
            }
        }
    }
    return drawWithContent {
        val inset = depth.value * minOf(size.width * 0.01f, 3.dp.toPx())
        // 回弹末段按原始像素绘制，避免小图标因极微小的缩放反复采样。
        if (abs(inset) < 0.02f) {
            drawContent()
            return@drawWithContent
        }
        val factor = 1f - 2f * inset / size.width.coerceAtLeast(1f)
        scale(factor) { this@drawWithContent.drawContent() }
    }
}

@Composable
internal fun Modifier.actionFeedback(
    enabled: Boolean = true,
    row: Boolean = false,
    source: MutableInteractionSource = remember { MutableInteractionSource() },
    animatePress: Boolean = false,
    onClick: () -> Unit
): Modifier = controlFeedback(source, enabled, row = row, animatePress = animatePress)
    .noRippleClickable(enabled, source, onClick = onClick)

/** 位移只作用于箭头，不改变行布局或点击范围。 */
@Composable
internal fun Modifier.forwardArrow(
    source: MutableInteractionSource,
    enabled: Boolean = true,
    animatePress: Boolean = true
): Modifier {
    val hovered by source.collectIsHoveredAsState()
    val pressed by source.collectIsPressedAsState()
    val distance = animateFloatAsState(
        when {
            !enabled -> 0f
            pressed && animatePress -> 5f
            hovered -> 3f
            else -> 0f
        }, tween(componentStyle.duration(ComponentMotion.expand)), label = "ForwardArrow"
    )
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    return graphicsLayer {
        translationX = distance.value.dp.toPx() * if (rtl) -1f else 1f
        alpha = 0.6f + 0.4f * (distance.value / 3f).coerceIn(0f, 1f)
        if (rtl) scaleX = -1f
    }
}

/** 只绘制当前内容，替换字符或按键时中断上一轮动画。 */
@Composable
internal fun Modifier.popIn(token: Any, animate: Boolean = true): Modifier {
    if (componentStyle.reduceMotion) return this
    val scale = remember(token) { Animatable(if (animate) 0.75f else 1f) }
    LaunchedEffect(scale) {
        if (scale.value < 1f) scale.animateTo(1f, keyframes {
            durationMillis = ComponentMotion.toggle
            1.08f at 90
        })
    }
    return graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
        alpha = ((scale.value - 0.75f) * 4f).coerceIn(0f, 1f)
    }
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
