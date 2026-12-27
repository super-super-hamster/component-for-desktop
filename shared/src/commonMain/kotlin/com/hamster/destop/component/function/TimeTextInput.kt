package com.hamster.destop.component.function

import kotlinx.datetime.LocalTime

private val timePattern = Regex(
    """(?:(上午|下午|am|pm)\s*)?([0-9]{1,2}):([0-9]{2})(?::([0-9]{2}))?(?:\s*(am|pm|上午|下午))?""",
    RegexOption.IGNORE_CASE
)

/** 接受 H:mm、HH:mm:ss、HHmm、HHmmss，以及带上午/下午或 AM/PM 的时间。 */
fun parsePickerTime(text: String): LocalTime? {
    val raw = text.trim().replace('：', ':')
    val value = if (raw.length in setOf(4, 6) && raw.all { it.isDigit() }) raw.chunked(2).joinToString(":") else raw
    val (before, hours, minutes, seconds, after) = timePattern.matchEntire(value)?.destructured ?: return null
    if (before.isNotEmpty() && after.isNotEmpty()) return null
    val period = (before + after).lowercase()
    var hour = hours.toInt()
    if (period.isNotEmpty()) {
        if (hour !in 1..12) return null
        hour = hour % 12 + if (period == "pm" || period == "下午") 12 else 0
    }
    val minute = minutes.toInt()
    val second = seconds.toIntOrNull() ?: 0
    if (hour > 23 || minute > 59 || second > 59) return null
    return LocalTime(hour, minute, second)
}
