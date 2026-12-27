package com.hamster.destop.component.parameter

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.datetime.DayOfWeek

data class CalendarConfig(
    val firstDayOfWeek: DayOfWeek = DayOfWeek.MONDAY,
    val showOutsideDays: Boolean = true,
    val highlightToday: Boolean = true,
    val highlightWeekend: Boolean = false,
    val enableMouseWheel: Boolean = true,
    val daySize: Dp = 40.dp
) {
    init { require(daySize > 0.dp) }
}
