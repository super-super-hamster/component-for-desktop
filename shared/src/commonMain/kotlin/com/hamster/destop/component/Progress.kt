package com.hamster.destop.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.remember
import androidx.compose.runtime.derivedStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall
import kotlin.math.PI
import kotlin.math.cos

/**
 * [progress] 和 [bufferProgress] 使用相同的 [valueRange]，超出范围的值会被限制在两端。
 * [progress] 为空时循环加载，忽略缓冲值。[animated] 只影响确定进度的过渡。
 */
@Composable
fun LinearProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    size: DpSize = DpSize(240.dp, 12.dp),
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    shape: Shape = squircleShapeSmall,
    fillShape: Shape = shape,
    trackColor: Color = componentStyle.track,
    fillColor: Color = componentStyle.accent,
    bufferProgress: Float? = null,
    bufferColor: Color = fillColor.copy(alpha = 0.3f),
    animated: Boolean = true
) {
    require(size.width > 0.dp && size.height > 0.dp) { "LinearProgress 的宽高必须为正数" }
    val state = progressState(progress, bufferProgress, valueRange, animated)
    Canvas(
        modifier.size(size).semantics { progressBarRangeInfo = state.info }.clip(shape)
    ) {
        val track = this.size
        fun segment(start: Float, length: Float, color: Color) {
            if (length <= 0f || track.isEmpty()) return
            if (length >= 1f) {
                drawRect(color)
                return
            }
            val bounds = Size(track.width * length, track.height)
            val outline = fillShape.createOutline(bounds, layoutDirection, this)
            translate(left = track.width * if (layoutDirection == LayoutDirection.Rtl) 1f - start - length else start) { drawOutline(outline, color) }
        }

        drawRect(trackColor)
        state.drawLayers(fillColor, bufferColor, ::segment) { phase, color ->
            // 前端先行，后端逐渐加速追上。两端在循环交界处重合。
            segment(phase * phase, 2f * phase * (1f - phase), color)
        }
    }
}

/**
 * 从 [startAngle] 开始绘制进度，默认从顶部顺时针增长。[content] 在环形中心显示。
 * [progress]、[bufferProgress] 和 [animated] 的用法与 [LinearProgress] 相同。
 */
@Composable
fun CircularProgress(
    progress: Float? = null,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    strokeWidth: Dp = 6.dp,
    strokeCap: StrokeCap = StrokeCap.Round,
    trackColor: Color = componentStyle.track,
    fillColor: Color = componentStyle.accent,
    bufferProgress: Float? = null,
    bufferColor: Color = fillColor.copy(alpha = 0.3f),
    startAngle: Float = -90f,
    clockwise: Boolean = true,
    animated: Boolean = true,
    content: (@Composable BoxScope.() -> Unit)? = null
) {
    require(size > 0.dp && strokeWidth > 0.dp) { "CircularProgress 的直径和线宽必须为正数" }
    require(startAngle.isFinite()) { "startAngle 必须是有限数" }
    val state = progressState(progress, bufferProgress, valueRange, animated)
    Box(
        modifier.size(size).semantics { progressBarRangeInfo = state.info }.drawBehind {
            val diameter = this.size.minDimension
            if (diameter <= 0f) return@drawBehind
            val width = strokeWidth.toPx().coerceAtMost(diameter / 2)
            val radius = (diameter - width) / 2
            val stroke = Stroke(width, cap = strokeCap)
            val turn = if (clockwise) 360f else -360f
            fun arc(start: Float, length: Float, color: Color) {
                if (length <= 0f) return
                if (length >= 1f) {
                    drawCircle(color, radius, style = stroke)
                } else {
                    drawArc(
                        color = color,
                        startAngle = startAngle + turn * start,
                        sweepAngle = turn * length,
                        useCenter = false,
                        topLeft = center - Offset(radius, radius),
                        size = Size(radius * 2, radius * 2),
                        style = stroke
                    )
                }
            }

            drawCircle(trackColor, radius, style = stroke)
            state.drawLayers(fillColor, bufferColor, ::arc) { phase, color ->
                // 圆弧以中心为基准在 30° 和 270° 之间伸缩。
                val expansion = (1f - cos(2 * PI * phase).toFloat()) / 3f
                arc(2 * phase - expansion / 2, 30f / 360f + expansion, color)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        content?.invoke(this)
    }
}

// 绘制时读取动画值，避免每一帧都重组进度条及其中心内容。
private class ProgressState(
    val info: ProgressBarRangeInfo,
    val fill: State<Float>,
    val buffer: State<Float>?,
    val phase: State<Float>?,
    val loadingAlpha: State<Float>
) {
    inline fun drawLayers(
        fillColor: Color,
        bufferColor: Color,
        draw: (Float, Float, Color) -> Unit,
        loading: (Float, Color) -> Unit
    ) {
        if (info !== ProgressBarRangeInfo.Indeterminate) {
            val length = fill.value
            val buffered = buffer?.value ?: 0f
            if (buffered > length) draw(0f, buffered, bufferColor)
            draw(0f, length, fillColor)
        }
        if (phase != null) loading(phase.value, fillColor.copy(alpha = fillColor.alpha * loadingAlpha.value))
    }
}

@Composable
private fun progressState(
    progress: Float?,
    bufferProgress: Float?,
    range: ClosedFloatingPointRange<Float>,
    animated: Boolean
): ProgressState {
    val min = range.start
    val max = range.endInclusive
    require(min.isFinite() && max.isFinite() && min < max) { "valueRange 必须是递增的有限范围" }
    fun fraction(value: Float): Float {
        require(!value.isNaN()) { "进度值不能为 NaN" }
        return ((value.coerceIn(range).toDouble() - min) / (max.toDouble() - min)).toFloat()
    }

    val info = if (progress == null) {
        ProgressBarRangeInfo.Indeterminate
    } else {
        ProgressBarRangeInfo(progress.coerceIn(range), range)
    }
    val reduced = componentStyle.reduceMotion
    val animate = animated && !reduced
    val fill = progressAnimation(progress?.let(::fraction) ?: 0f, animate)
    val buffer = if (progress != null && bufferProgress != null) {
        progressAnimation(fraction(bufferProgress), animate)
    } else null
    // 切换到确定进度时淡出加载动画。animated 只控制确定进度的过渡。
    val alpha = progressAnimation(if (progress == null) 1f else 0f, animate)
    // 减少动态效果时保留缓慢的明暗提示，不再移动或旋转。
    if (reduced && progress == null) {
        val pulse = rememberInfiniteTransition(label = "Busy").animateFloat(
            initialValue = 0.6f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1200), androidx.compose.animation.core.RepeatMode.Reverse),
            label = "BusyOpacity"
        )
        return ProgressState(info, fill, buffer, rememberUpdatedState(0.5f), pulse)
    }
    val loading = remember(alpha) { derivedStateOf { alpha.value > 0f } }
    val phase = if (loading.value) {
        rememberInfiniteTransition(label = "Progress").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing)),
            label = "Loading"
        )
    } else null
    return ProgressState(info, fill, buffer, phase, alpha)
}

@Composable
private fun progressAnimation(target: Float, animated: Boolean): State<Float> =
    if (animated) animateFloatAsState(target, tween(250, easing = LinearOutSlowInEasing), label = "Progress")
    else rememberUpdatedState(target)
