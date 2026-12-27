package com.hamster.destop.component.function.field

import component.shared.generated.resources.*
import java.math.BigDecimal

private val integerPattern = Regex("[+-]?[0-9]+")
private val decimalPattern = Regex("[+-]?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)")

internal actual fun integerRules(range: IntRange?, step: Int): NumberRules<Int> {
    require(step > 0) { "step 必须为正数" }
    require(range == null || !range.isEmpty()) { "range 不能反向" }
    val min = range?.first ?: Int.MIN_VALUE
    val max = range?.last ?: Int.MAX_VALUE
    return object : NumberRules<Int> {
        override fun format(value: Int) = value.toString()
        override fun evaluate(text: String, direction: Int): NumberResult<Int> {
            val raw = text.trim()
            val n = raw.takeIf(integerPattern::matches)?.toIntOrNull()
                ?: return NumberResult(error = NumberError(Res.string.invalid_integer))
            if (n !in min..max) return NumberResult(error = NumberError(Res.string.integer_range, min.toString(), max.toString()))
            val next = n.toLong() + direction * step.toLong()
            return NumberResult(next.coerceIn(min.toLong(), max.toLong()).toInt())
        }
    }
}

internal actual fun decimalRules(
    range: ClosedFloatingPointRange<Double>?,
    step: Double,
    decimalPlaces: Int
): NumberRules<Double> {
    require(decimalPlaces in 0..8) { "decimalPlaces 必须在 0 到 8 之间" }
    fun representable(n: Double) = n.isFinite() && BigDecimal.valueOf(n).stripTrailingZeros().scale() <= decimalPlaces
    require(step > 0 && representable(step)) { "step 必须为正数且符合 decimalPlaces 的精度" }
    require(range == null || (representable(range.start) && representable(range.endInclusive) &&
        range.start <= range.endInclusive)) { "range 必须为有序有限区间，且端点符合 decimalPlaces 的精度" }

    val min = range?.start?.let(BigDecimal::valueOf)
    val max = range?.endInclusive?.let(BigDecimal::valueOf)
    val delta = BigDecimal.valueOf(step)
    fun display(n: BigDecimal) = n.setScale(decimalPlaces).toPlainString()
    return object : NumberRules<Double> {
        override fun format(value: Double): String {
            if (!value.isFinite()) return value.toString()
            val n = BigDecimal.valueOf(value)
            return if (representable(value)) display(n) else n.toPlainString()
        }

        override fun evaluate(text: String, direction: Int): NumberResult<Double> {
            val raw = text.trim()
            if (!decimalPattern.matches(raw)) return NumberResult(error = NumberError(Res.string.invalid_decimal))
            val n = BigDecimal(raw)
            if (n.scale() > decimalPlaces) return NumberResult(error = NumberError(Res.string.decimal_places, decimalPlaces))
            if (min != null && max != null && (n < min || n > max)) {
                return NumberResult(error = NumberError(Res.string.decimal_range, display(min), display(max)))
            }
            var next = when (direction) {
                1 -> n + delta
                -1 -> n - delta
                else -> n
            }
            if (min != null && max != null) next = next.coerceIn(min, max)
            val result = next.toDouble()
            if (!result.isFinite() || BigDecimal.valueOf(result).compareTo(next) != 0) {
                return NumberResult(error = NumberError(Res.string.invalid_precision))
            }
            return NumberResult(result)
        }
    }
}
