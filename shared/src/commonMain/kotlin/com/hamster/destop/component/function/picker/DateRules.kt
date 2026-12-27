package com.hamster.destop.component.function.picker

import com.hamster.destop.component.DateRange
import kotlin.time.Clock
import kotlinx.datetime.*

internal fun localToday() = Clock.System.todayIn(TimeZone.currentSystemDefault())
internal val firstCalendarDay = LocalDate(1, 1, 1)
internal val lastCalendarDay = LocalDate(9999, 12, 31)
internal fun LocalDate.monthStart() = LocalDate(year, month, 1)
internal fun LocalDate.weekStart(first: DayOfWeek) = minus((dayOfWeek.ordinal - first.ordinal + 7) % 7, DateTimeUnit.DAY)

internal fun calendarDates(month: LocalDate, first: DayOfWeek): List<LocalDate> {
    val start = month.monthStart().weekStart(first)
    return List(42) { start.plus(it, DateTimeUnit.DAY) }
}

internal fun dayRange(date: LocalDate) = DateRange(date, date)
internal fun orderedRange(a: LocalDate, b: LocalDate) = DateRange(minOf(a, b), maxOf(a, b))

/** 端点受 dateEnabled 限制。区间内部的业务规则只由 validate 判断。 */
internal class DateRules(
    minDate: LocalDate?,
    maxDate: LocalDate?,
    private val enabled: (LocalDate) -> Boolean,
    private val unavailable: String,
    private val validate: (DateRange) -> String?
) {
    val first = minDate ?: firstCalendarDay
    val last = maxDate ?: lastCalendarDay
    init { require(first >= firstCalendarDay && last <= lastCalendarDay && first <= last) }
    fun selectable(date: LocalDate) = date in first..last && enabled(date)
    fun error(range: DateRange): String? = when {
        !selectable(range.start) || !selectable(range.endInclusive) -> unavailable
        else -> validate(range)?.takeIf { it.isNotBlank() }
    }
}

/** 起点未配对时只保留一个端点，反向点击也返回按时间排序的闭区间。 */
internal data class DateDraft(val range: DateRange? = null, val anchor: LocalDate? = null) {
    fun choose(day: LocalDate, single: Boolean): DateDraft = when {
        single -> DateDraft(dayRange(day))
        anchor == null -> DateDraft(anchor = day)
        else -> DateDraft(orderedRange(anchor, day))
    }

    fun preview(day: LocalDate?) = when {
        anchor == null -> range
        day == null -> dayRange(anchor)
        else -> orderedRange(anchor, day)
    }
}

/** ISO 周的年份取决于这一周的星期四。更换每周首日后也以该行的星期四为准。 */
internal fun calendarWeek(rowStart: LocalDate): Pair<Int, Int> {
    val thursday = rowStart.plus((DayOfWeek.THURSDAY.ordinal - rowStart.dayOfWeek.ordinal + 7) % 7, DateTimeUnit.DAY)
    return thursday.year to (1 + (thursday.dayOfYear - 1) / 7)
}
