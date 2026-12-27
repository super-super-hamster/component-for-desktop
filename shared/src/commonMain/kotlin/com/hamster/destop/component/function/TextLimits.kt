package com.hamster.destop.component.function

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

internal expect fun characterCount(text: String): Int
internal expect fun splitCharacters(text: String): List<String>

private val breaks = Regex("[\\r\\n]+")

internal fun normalizeLineBreaks(text: String, singleLine: Boolean): String =
    if (singleLine) text.replace(breaks, " ") else text.replace("\r\n", "\n").replace('\r', '\n')

internal fun normalizeInput(value: TextFieldValue, singleLine: Boolean): TextFieldValue {
    if ('\r' !in value.text && (!singleLine || '\n' !in value.text)) return value
    fun index(position: Int) = normalizeLineBreaks(value.text.take(position), singleLine).length
    return TextFieldValue(normalizeLineBreaks(value.text, singleLine), TextRange(index(value.selection.start), index(value.selection.end)))
}

internal enum class TextLimit { Length, Lines }

internal fun limitError(before: String, after: String, maxLength: Int?, maxLines: Int?): TextLimit? {
    if (maxLength != null) {
        val count = characterCount(after)
        if (count > maxLength && count >= characterCount(before)) return TextLimit.Length
    }
    if (maxLines != null) {
        val breaks = after.count { it == '\n' }
        if (breaks >= maxLines && breaks >= before.count { it == '\n' }) return TextLimit.Lines
    }
    return null
}
