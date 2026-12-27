package com.hamster.destop.component.function.field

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

/** 每个编辑器只缓存最近一次校验的字素数，外部回写其他内容时按实际文本计数。 */
internal class TextLengthCounter {
    private var checkedText: String? = null
    private var checkedLength = 0

    fun count(text: String): Int = if (text == checkedText) checkedLength else characterCount(text)

    fun clear() {
        checkedText = null
    }

    fun limitError(before: String, after: String, maxLength: Int?, maxLines: Int?): TextLimit? {
        val length = if (maxLength != null) count(after) else 0
        if (maxLength != null && length > maxLength && length >= count(before)) return TextLimit.Length
        if (maxLines != null) {
            val breaks = after.count { it == '\n' }
            if (breaks >= maxLines && breaks >= before.count { it == '\n' }) return TextLimit.Lines
        }
        if (maxLength != null) {
            checkedText = after
            checkedLength = length
        }
        return null
    }
}
