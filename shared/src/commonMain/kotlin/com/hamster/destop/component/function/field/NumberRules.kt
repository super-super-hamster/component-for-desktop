package com.hamster.destop.component.function.field

import org.jetbrains.compose.resources.StringResource

internal class NumberError(val message: StringResource, vararg val arguments: Any)
internal data class NumberResult<T>(val value: T? = null, val error: NumberError? = null)

internal interface NumberRules<T> {
    fun format(value: T): String
    fun evaluate(text: String, direction: Int = 0): NumberResult<T>
}

internal expect fun integerRules(range: IntRange?, step: Int): NumberRules<Int>

internal expect fun decimalRules(
    range: ClosedFloatingPointRange<Double>?,
    step: Double,
    decimalPlaces: Int
): NumberRules<Double>
