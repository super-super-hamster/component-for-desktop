package com.hamster.destop.component.function

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.TextFieldValue
import com.hamster.destop.component.DateRange
import kotlinx.datetime.LocalDate

private val compact = Regex("""([0-9]{4})([0-9]{2})([0-9]{2})""")
private val separated = Regex("""([0-9]{4})\s*([-/.])\s*([0-9]{1,2})\s*\2\s*([0-9]{1,2})""")
private val chinese = Regex("""([0-9]{4})\s*年\s*([0-9]{1,2})\s*月\s*([0-9]{1,2})\s*日?""")
private val rangeDivider = Regex("""→|至|到|~|～|–|—|\.\.|,|，|[\r\n\t]+|\s-\s""")

/** 默认只接受年在前的完整日期，避免把月和日猜反。 */
fun parseCalendarDate(text: String): LocalDate? {
    val source = text.trim()
    val parts = (compact.matchEntire(source) ?: separated.matchEntire(source)
        ?: chinese.matchEntire(source))?.groupValues ?: return null
    val year = parts[1].toInt()
    if (year == 0) return null
    return try {
        LocalDate(year, parts[parts.size - 2].toInt(), parts.last().toInt())
    } catch (_: IllegalArgumentException) {
        null
    }
}

/** 两个编辑器的草稿同时提交，输入法的组合串与选区由 TextFieldState 管理。 */
internal class DateTextInput(private val originalStart: String, private val originalEnd: String?) {
    val start = TextFieldState(originalStart)
    val end = TextFieldState(originalEnd.orEmpty())
    var error by mutableStateOf<String?>(null)
        private set

    val empty get() = start.text.isBlank() && end.text.isBlank()
    val composing get() = start.composition != null || end.composition != null

    fun reset() {
        start.setTextAndPlaceCursorAtEnd(originalStart)
        end.setTextAndPlaceCursorAtEnd(originalEnd.orEmpty())
        error = null
    }

    private fun splitRange(text: String): Pair<String, String>? {
        val parts = text.split(rangeDivider, limit = 3)
        if (parts.size != 2 || parts.any { it.isBlank() }) return null
        return parts[0].trim() to parts[1].trim()
    }

    suspend fun observe(field: TextFieldState) {
        var previous = TextFieldValue(field.text.toString(), field.selection)
        snapshotFlow { TextFieldValue(field.text.toString(), field.selection, field.composition) }.collect { next ->
            if (next.composition != null) return@collect
            val old = previous
            previous = next
            if (next.text == old.text) return@collect
            error = null
            if (originalEnd == null || next.text == originalStart || next.text == originalEnd) return@collect

            // 既支持插入光标处，也支持选中整段替换。没有保留原前后缀时按完整新文本识别。
            val prefix = old.text.take(old.selection.min)
            val suffix = old.text.drop(old.selection.max)
            val inserted = if (next.text.length >= prefix.length + suffix.length &&
                next.text.startsWith(prefix) && next.text.endsWith(suffix)
            ) next.text.substring(prefix.length, next.text.length - suffix.length) else next.text
            if (inserted.length < 2) return@collect
            // 新旧区间端点相同时，前缀可能是新文本的一部分，需要再尝试完整文本。
            val (from, to) = splitRange(inserted) ?: splitRange(next.text) ?: return@collect
            start.setTextAndPlaceCursorAtEnd(from)
            end.setTextAndPlaceCursorAtEnd(to)
        }
    }

    private fun parse(text: String, parser: (String) -> LocalDate?): LocalDate? {
        if (text.isBlank()) return null
        return try {
            parser(text.trim())
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    /** 打开面板时允许只带入一个端点，不直接提交。 */
    fun draft(parser: (String) -> LocalDate?): DateDraft {
        val a = parse(start.text.toString(), parser)
        if (originalEnd == null) return DateDraft(a?.let(::dayRange))
        val b = parse(end.text.toString(), parser)
        return if (a != null && b != null) DateDraft(orderedRange(a, b)) else DateDraft(anchor = a ?: b)
    }

    fun submit(
        parser: (String) -> LocalDate?, rules: DateRules, invalid: String, incomplete: String,
        commit: (DateRange?) -> Unit
    ): Boolean {
        if (composing) return false
        val range = if (empty) null else draft(parser).range
        error = when {
            empty -> null
            originalEnd != null && (start.text.isBlank() || end.text.isBlank()) -> incomplete
            range == null -> invalid
            else -> rules.error(range)
        }
        if (error != null) return false
        reset()
        commit(range)
        return true
    }
}
