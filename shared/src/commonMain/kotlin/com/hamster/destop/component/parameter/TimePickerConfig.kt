package com.hamster.destop.component.parameter

enum class TimePrecision { Minute, Second }
enum class TimeFormat { System, Hour12, Hour24 }

/** 步长从每小时的 00 分、每分钟的 00 秒开始计算。分钟精度提交时秒为零。 */
data class TimePickerConfig(
    val precision: TimePrecision = TimePrecision.Second,
    val format: TimeFormat = TimeFormat.System,
    val minuteStep: Int = 1,
    val secondStep: Int = 1,
    val showNowButton: Boolean = true
) {
    init {
        require(minuteStep in 1..60 && 60 % minuteStep == 0) { "minuteStep 必须为 60 的正因数" }
        require(secondStep in 1..60 && 60 % secondStep == 0) { "secondStep 必须为 60 的正因数" }
    }
}
