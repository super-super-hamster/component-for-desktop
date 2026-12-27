package com.hamster.destop.component.function.interaction

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.round

/** 步长以范围下限为起点。末段可以短于步长，两个端点始终可达。 */
internal class SliderValue(range: ClosedFloatingPointRange<Float>, step: Float) {
    init {
        require(range.start.isFinite() && range.endInclusive.isFinite() && range.start < range.endInclusive) {
            "valueRange 必须是递增的有限范围"
        }
        require(step.isFinite() && step >= 0f) { "step 必须是非负有限数" }
    }

    // 根据十进制参数和刻度序号直接计算，避免逐次累加 Float 产生误差。
    private val min = range.start.toString().toDouble()
    private val max = range.endInclusive.toString().toDouble()
    private val span = max - min
    private val interval = step.toString().toDouble()
    private val divisions = if (step == 0f) 0.0 else span / interval
    private val lastTick = if (divisions >= 1 && abs(divisions - round(divisions)) < 1e-9) {
        round(divisions)
    } else ceil(divisions)
    val steps = (lastTick - 1).coerceAtLeast(0.0).toInt()

    fun fraction(value: Float): Float = when {
        value <= min.toFloat() -> 0f
        value >= max.toFloat() -> 1f
        else -> ((value - min) / span).toFloat()
    }

    fun valueAt(fraction: Float): Float = when {
        fraction <= 0f -> min.toFloat()
        fraction >= 1f -> max.toFloat()
        else -> (min + span * fraction).toFloat()
    }

    private fun tick(index: Double): Double {
        if (index <= 0.0) return min
        if (index >= lastTick) return max
        val value = min + interval * index
        return if (abs(value) < interval * 1e-12) 0.0 else value
    }

    fun snap(value: Float): Float {
        val clamped = value.coerceIn(min.toFloat(), max.toFloat())
        if (interval == 0.0) return clamped
        val index = floor((clamped - min) / interval)
        val lower = tick(index)
        val upper = tick(index + 1)
        return if (clamped >= ((lower + upper) / 2).toFloat()) upper.toFloat() else lower.toFloat()
    }

    fun move(value: Float, forward: Boolean): Float {
        if (interval == 0.0) {
            return (value + (if (forward) span else -span) / 100).coerceIn(min, max).toFloat()
        }
        val index = floor((value - min) / interval)
        val lower = tick(index).toFloat()
        val upper = tick(index + 1).toFloat()
        return when {
            forward && upper > value -> upper
            forward -> tick(index + 2).toFloat()
            lower < value -> lower
            else -> tick(index - 1).toFloat()
        }
    }

    /** 仅枚举轨道内部可见的刻度。密集刻度按像素间距抽取，避免绘制大量重叠圆点。 */
    fun forEachDot(width: Float, minSpacing: Float, draw: (Float) -> Unit) {
        if (steps == 0 || width <= 0f || minSpacing <= 0f) return
        val distance = width / divisions
        val stride = ceil(minSpacing / distance).coerceAtLeast(1.0)
        var index = stride
        while (index < lastTick) {
            draw((index * distance).toFloat())
            index += stride
        }
    }
}
