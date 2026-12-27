package com.hamster.destop.component.function

import kotlinx.datetime.LocalDate

private val compact = Regex("""([0-9]{4})([0-9]{2})([0-9]{2})""")
private val separated = Regex("""([0-9]{4})\s*([-/.])\s*([0-9]{1,2})\s*\2\s*([0-9]{1,2})""")
private val chinese = Regex("""([0-9]{4})\s*年\s*([0-9]{1,2})\s*月\s*([0-9]{1,2})\s*日?""")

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
