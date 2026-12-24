package com.hamster.destop.component

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.*
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.function.SliderValue
import com.hamster.destop.component.function.controlOpacity
import com.hamster.destop.component.function.rememberAnchoredPopupPositionProvider
import com.hamster.destop.component.parameter.blueLight
import com.hamster.destop.component.parameter.gray2Light
import com.hamster.destop.component.parameter.gray5Light
import com.hamster.destop.component.parameter.squircleShapeSmall
import kotlin.math.roundToInt

/**
 * 拖动时 [onValueChange] 连续回传数值，调用方应及时回写 [value]。
 * [step] 为 0 时连续取值，否则释放时吸附到最近刻度。[onValueChangeFinished] 只回传最终值。
 * [showIndicator] 控制悬停和拖动竖条，[showStepDots] 只在未填充部分绘制步长刻度。
 */
@Composable
fun Slider(
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    size: DpSize = DpSize(240.dp, 32.dp),
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    step: Float = 0f,
    shape: Shape = squircleShapeSmall,
    fillShape: Shape = shape,
    trackColor: Color = gray5Light,
    fillColor: Color = blueLight,
    indicatorColor: Color = Color.White,
    showIndicator: Boolean = true,
    showStepDots: Boolean = false,
    stepDotColor: Color = gray2Light,
    showTooltip: Boolean = false,
    valueFormatter: (Float) -> String = { it.toString() },
    readOnly: Boolean = false,
    onValueChangeFinished: ((Float) -> Unit)? = null
) {
    require(!value.isNaN()) { "value 不能为 NaN" }
    require(size.width > 0.dp && size.height > 0.dp) { "Slider 的宽高必须为正数" }
    val scale = remember(valueRange, step) { SliderValue(valueRange, step) }
    val current = value.coerceIn(valueRange)
    val target = scale.fraction(current)
    val change by rememberUpdatedState(onValueChange)
    val finish by rememberUpdatedState(onValueChangeFinished)
    val focus = remember { FocusRequester() }
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    var dragging by remember(scale, readOnly) { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(target) }
    var settling by remember { mutableStateOf(false) }

    // 只对视觉进度做插值，动画帧不会触发业务回调。
    LaunchedEffect(target, dragging, settling) {
        if (!dragging && progress != target) {
            animate(progress, target, animationSpec = tween(if (settling) 180 else 200)) { fraction, _ ->
                if (!dragging) progress = fraction
            }
        }
        if (!dragging) settling = false
    }

    fun commit(raw: Float) {
        val result = scale.snap(raw)
        settling = step > 0f
        if (!dragging || raw != result) change(result)
        dragging = false
        finish?.invoke(result)
    }

    val active = !readOnly && (hovered || dragging)
    val indicatorAlpha by animateFloatAsState(
        if (showIndicator && active) 1f else 0f, tween(120), label = "SliderIndicator"
    )
    val growth by animateFloatAsState(if (dragging) 1f else 0f, tween(150), label = "SliderDrag")
    val input = if (readOnly) Modifier else Modifier
        .hoverable(interactions)
        .focusRequester(focus)
        .onKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || dragging) return@onKeyEvent false
            val next = when (event.key) {
                Key.DirectionLeft -> scale.move(current, false)
                Key.DirectionRight -> scale.move(current, true)
                Key.MoveHome -> valueRange.start
                Key.MoveEnd -> valueRange.endInclusive
                else -> return@onKeyEvent false
            }
            if (current != next) commit(next)
            true
        }
        .focusable()
        .pointerInput(scale) {
            detectTapGestures { point ->
                focus.requestFocus()
                commit(scale.valueAt(point.x / this.size.width))
            }
        }
        .pointerInput(scale) {
            detectHorizontalDragGestures(
                onDragStart = {
                    focus.requestFocus()
                    dragging = true
                },
                onDragCancel = { dragging = false },
                onDragEnd = { commit(scale.valueAt(progress)) }
            ) { pointer, _ ->
                progress = (pointer.position.x / this.size.width).coerceIn(0f, 1f)
                change(scale.valueAt(progress))
            }
        }

    Box(
        modifier.size(size).controlOpacity(readOnly = readOnly)
            .semantics {
                progressBarRangeInfo = ProgressBarRangeInfo(current, valueRange, scale.steps)
                if (readOnly) disabled() else setProgress { requested ->
                    val next = scale.snap(requested)
                    if (current == next) return@setProgress false
                    commit(next)
                    true
                }
            }
            .then(input)
            .clip(shape)
            .background(trackColor)
    ) {
        Box(
            Modifier.align(AbsoluteAlignment.CenterLeft).fillMaxWidth(progress).fillMaxHeight(),
            contentAlignment = AbsoluteAlignment.CenterRight
        ) {
            if (progress > 0f) Box(Modifier.matchParentSize().background(fillColor, fillShape))
            if (showTooltip && !readOnly) {
                SliderTooltip(active, valueFormatter(if (dragging) scale.valueAt(progress) else current))
            }
        }
        Canvas(Modifier.matchParentSize()) {
            // 与 fillMaxWidth 的像素取整保持一致，刻度点不能跨过填充边缘。
            val edge = (this.size.width * progress).roundToInt().toFloat()
            val height = this.size.height
            if (showStepDots && step > 0f) {
                val radius = minOf(2.dp.toPx(), height / 8)
                scale.forEachDot(this.size.width, radius * 3) { x ->
                    if (x - radius >= edge && x + radius <= this.size.width) {
                        drawCircle(stepDotColor, radius, Offset(x, center.y))
                    }
                }
            }
            if (showIndicator && !readOnly && indicatorAlpha > 0f) {
                val width = minOf(this.size.width, height * (3f + growth) / 32f)
                val barHeight = height * (12f + 8f * growth) / 32f
                val margin = minOf(height * 6f / 32f, (this.size.width - width) / 2)
                drawRoundRect(
                    color = indicatorColor,
                    topLeft = Offset((edge - margin - width).coerceAtLeast(margin), center.y - barHeight / 2),
                    size = Size(width, barHeight),
                    cornerRadius = CornerRadius(width / 2),
                    alpha = indicatorAlpha
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SliderTooltip(visible: Boolean, text: String) {
    val state = rememberTooltipState(isPersistent = true)
    val provider = rememberAnchoredPopupPositionProvider(PopupDirection.Top, 6.dp)
    LaunchedEffect(visible) {
        if (visible) state.show() else state.dismiss()
    }
    TooltipBox(
        state = state,
        positionProvider = provider,
        // 按下轨道也会触发弹窗的外部点击。显隐只由悬停和拖动状态决定。
        onDismissRequest = {},
        enableUserInput = false,
        tooltip = { TooltipContent(text) }
    ) {
        Spacer(Modifier.width(1.dp).fillMaxHeight())
    }
}
