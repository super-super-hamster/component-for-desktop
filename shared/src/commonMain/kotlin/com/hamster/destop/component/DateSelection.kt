package com.hamster.destop.component

import androidx.compose.runtime.*
import com.hamster.destop.component.function.picker.firstCalendarDay
import com.hamster.destop.component.function.picker.lastCalendarDay
import com.hamster.destop.component.function.picker.localToday
import com.hamster.destop.component.function.picker.monthStart
import kotlinx.datetime.*

/** 闭区间，首尾都计入天数。 */
data class DateRange(val start: LocalDate, val endInclusive: LocalDate) {
    init { require(start <= endInclusive) { "结束日期不能早于开始日期" } }

    val days: Int get() = start.daysUntil(endInclusive) + 1
    operator fun contains(date: LocalDate) = date in start..endInclusive
}

enum class DateCommitMode { Immediate, Confirm }

/** 在点击时计算日期，适用于跨天运行的窗口。 */
class DatePreset<T>(val label: String, val value: () -> T)

object DatePresets {
    fun today(label: String = "今天") = lastDays(1, label)

    fun lastDays(days: Int, label: String = "最近${days}天"): DatePreset<DateRange> {
        require(days > 0)
        return DatePreset(label) {
            val today = localToday()
            DateRange(today.minus(days - 1, DateTimeUnit.DAY), today)
        }
    }

    fun thisMonth(label: String = "本月") = month(label, 0)
    fun lastMonth(label: String = "上月") = month(label, -1)

    private fun month(label: String, delta: Int) = DatePreset(label) {
        val start = localToday().monthStart().plus(delta, DateTimeUnit.MONTH)
        DateRange(start, start.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY))
    }
}

@Composable
fun rememberCalendarState(initialDate: LocalDate = localToday()): CalendarState =
    remember { CalendarState(initialDate) }

/** 浏览位置和已提交的日期相互独立。 */
@Stable
class CalendarState internal constructor(initialDate: LocalDate) {
    internal var cursor by mutableStateOf(initialDate.coerceIn(firstCalendarDay, lastCalendarDay))
        private set
    val displayedYear get() = cursor.year
    val displayedMonth get() = cursor.month.number

    fun goToDate(date: LocalDate) { cursor = date.coerceIn(firstCalendarDay, lastCalendarDay) }
    fun goToToday() = goToDate(localToday())
    fun goToMonth(year: Int, month: Int) {
        require(year in 1..9999 && month in 1..12)
        goToDate(cursor.plus((year - displayedYear) * 12 + month - displayedMonth, DateTimeUnit.MONTH))
    }

    fun nextMonth() = goToDate(cursor.plus(1, DateTimeUnit.MONTH))
    fun previousMonth() = goToDate(cursor.minus(1, DateTimeUnit.MONTH))
    fun nextYear() = goToDate(cursor.plus(1, DateTimeUnit.YEAR))
    fun previousYear() = goToDate(cursor.minus(1, DateTimeUnit.YEAR))
}
