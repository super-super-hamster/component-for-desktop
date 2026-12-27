package com.hamster.destop.component.function.picker

import androidx.compose.ui.input.key.*
import kotlinx.datetime.*

internal enum class CalendarPage(val monthsPerPage: Int) {
    Days(1), Months(12), Years(144)
}

internal val LocalDate.yearPageStart get() = ((year - 1) / 12 * 12 + 1).coerceAtMost(9988)

/** 日期格、月份和年份共用一个焦点。方向键仅移动光标，Enter 或空格才选中。 */
internal fun CalendarPage.keyTarget(
    event: KeyEvent, cursor: LocalDate, firstDayOfWeek: DayOfWeek, rtl: Boolean
): LocalDate? {
    val step = when (event.key) {
        Key.DirectionLeft -> if (rtl) 1 else -1
        Key.DirectionRight -> if (rtl) -1 else 1
        Key.DirectionUp -> if (this == CalendarPage.Days) -7 else -3
        Key.DirectionDown -> if (this == CalendarPage.Days) 7 else 3
        Key.MoveHome, Key.MoveEnd -> {
            val end = event.key == Key.MoveEnd
            val next = when (this) {
                CalendarPage.Days -> cursor.weekStart(firstDayOfWeek).plus(if (end) 6 else 0, DateTimeUnit.DAY)
                CalendarPage.Months -> cursor.plus((if (end) 12 else 1) - cursor.month.number, DateTimeUnit.MONTH)
                CalendarPage.Years -> cursor.plus(cursor.yearPageStart + (if (end) 11 else 0) - cursor.year, DateTimeUnit.YEAR)
            }
            return next
        }
        Key.PageUp, Key.PageDown -> {
            val direction = if (event.key == Key.PageUp) -1 else 1
            val delta = if (this == CalendarPage.Days && event.isShiftPressed) 12 else monthsPerPage
            return cursor.plus(direction * delta, DateTimeUnit.MONTH)
        }
        else -> return null
    }
    val unit = when (this) {
        CalendarPage.Days -> DateTimeUnit.DAY
        CalendarPage.Months -> DateTimeUnit.MONTH
        CalendarPage.Years -> DateTimeUnit.YEAR
    }
    return cursor.plus(step, unit)
}
