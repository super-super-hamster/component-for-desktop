package com.hamster.destop.component.function.picker

import com.hamster.destop.component.parameter.TimePickerConfig
import com.hamster.destop.component.parameter.TimePrecision
import kotlinx.datetime.*
import kotlin.time.Clock
import kotlin.math.roundToInt

internal fun localTimeNow() = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()).time

/** 手势决定目标行，减少动态效果只影响到达目标的方式。 */
internal fun wheelLanding(offset: Float, velocity: Float, rowPx: Float): Int {
    val travel = (velocity * 0.09f / rowPx).coerceIn(-5f, 5f)
    return (offset - travel).roundToInt()
}

internal enum class TimePart { Period, Hour, Minute, Second }

/** 用步长对应的序号定位有效时间，无需生成全天所有秒。 */
internal class TimeRules(
    val config: TimePickerConfig, val twelve: Boolean,
    private val min: LocalTime?, private val max: LocalTime?
) {
    val seconds = config.precision == TimePrecision.Second
    private val secondStep = if (seconds) config.secondStep else 60
    private val minutes = 60 / config.minuteStep
    private val ticks = 60 / secondStep
    val parts = buildList {
        if (twelve) add(TimePart.Period)
        add(TimePart.Hour)
        add(TimePart.Minute)
        if (seconds) add(TimePart.Second)
    }

    private fun at(i: Int) = LocalTime(i / ticks / minutes, i / ticks % minutes * config.minuteStep, i % ticks * secondStep)

    private fun floorIndex(t: LocalTime): Int {
        val minute = t.hour * minutes + t.minute / config.minuteStep
        return minute * ticks + if (t.minute % config.minuteStep == 0) t.second / secondStep else ticks - 1
    }

    private val first = min?.let { floorIndex(it) + if (aligned(it)) 0 else 1 } ?: 0
    private val last = max?.let(::floorIndex) ?: (24 * minutes * ticks - 1)
    val available = first <= last

    init {
        require(min == null || max == null || min <= max) { "minTime 不能晚于 maxTime" }
    }

    fun aligned(t: LocalTime) = t.minute % config.minuteStep == 0 && t.second % secondStep == 0 && t.nanosecond == 0

    fun inBounds(t: LocalTime) = (min == null || t >= min) && (max == null || t <= max)

    fun nearest(time: LocalTime): LocalTime {
        val i = floorIndex(time)
        if (!available) return at(i)
        if (i < first) return at(first)
        if (i >= last) return at(last)
        val a = at(i)
        val b = at(i + 1)
        return if (time.toNanosecondOfDay() - a.toNanosecondOfDay() <
            b.toNanosecondOfDay() - time.toNanosecondOfDay()) a else b
    }

    fun count(part: TimePart) = when (part) {
        TimePart.Period -> 2
        TimePart.Hour -> if (twelve) 12 else 24
        TimePart.Minute -> minutes
        TimePart.Second -> ticks
    }

    fun index(t: LocalTime, part: TimePart) = when (part) {
        TimePart.Period -> t.hour / 12
        TimePart.Hour -> t.hour % count(part)
        TimePart.Minute -> t.minute / config.minuteStep
        TimePart.Second -> t.second / secondStep
    }

    fun number(part: TimePart, index: Int) = when (part) {
        TimePart.Hour -> if (twelve && index == 0) 12 else index
        TimePart.Minute -> index * config.minuteStep
        TimePart.Second -> index * secondStep
        TimePart.Period -> index
    }

    /** 上级列切换至边界时，只有下级列可自动收进可选范围。 */
    fun select(t: LocalTime, part: TimePart, index: Int): LocalTime? {
        if (!available || index !in 0 until count(part)) return null
        val candidate = when (part) {
            TimePart.Period -> LocalTime(index * 12 + t.hour % 12, t.minute, t.second)
            TimePart.Hour -> LocalTime(index + if (twelve) t.hour / 12 * 12 else 0, t.minute, t.second)
            TimePart.Minute -> LocalTime(t.hour, number(part, index), t.second)
            TimePart.Second -> LocalTime(t.hour, t.minute, number(part, index))
        }
        val adjusted = nearest(candidate)
        return adjusted.takeIf {
            when (part) {
                TimePart.Period -> it.hour / 12 == index
                TimePart.Hour -> it.hour == candidate.hour
                TimePart.Minute -> it.hour == t.hour && it.minute == candidate.minute
                TimePart.Second -> it == candidate
            }
        }
    }
}

internal expect fun systemUses12Hours(): Boolean

internal fun Int.twoDigits() = toString().padStart(2, '0')

internal fun LocalTime.pickerText(twelve: Boolean, seconds: Boolean, am: String, pm: String): String {
    val h = if (twelve) (hour + 11) % 12 + 1 else hour
    val digits = h.twoDigits() + ":" + minute.twoDigits() + if (seconds) ":" + second.twoDigits() else ""
    if (!twelve) return digits
    val period = if (hour < 12) am else pm
    return if (period == "AM" || period == "PM") "$digits $period" else "$period $digits"
}
