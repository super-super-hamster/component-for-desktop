package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import com.hamster.destop.component.function.parsePickerTime
import com.hamster.destop.component.function.picker.TimePart
import com.hamster.destop.component.function.picker.TimeRules
import com.hamster.destop.component.function.picker.pickerText
import com.hamster.destop.component.parameter.*
import kotlinx.datetime.LocalTime
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class TimePickerTest {
    private val config = TimePickerConfig(format = TimeFormat.Hour24)
    private val start = LocalTime(14, 30, 25)

    @Test
    fun parseAndDisplayBothHourCycles() {
        assertEquals(start, parsePickerTime("143025"))
        assertEquals(start, parsePickerTime(" 下午 2：30：25 "))
        assertEquals(start, parsePickerTime("02:30:25 pm"))
        assertEquals(LocalTime(0, 15), parsePickerTime("12:15 AM"))
        assertEquals(LocalTime(12, 0), parsePickerTime("下午12:00"))
        for (input in listOf("24:00", "00:60", "123060", "00:00 PM", "AM 11:30 pm", "1:2")) {
            assertNull(parsePickerTime(input))
        }
        for (hour in 0..23) {
            val time = LocalTime(hour, 3, 4)
            assertEquals(time, parsePickerTime(time.pickerText(true, true, "AM", "PM")))
            assertEquals(time, parsePickerTime(time.pickerText(true, true, "上午", "下午")))
        }
    }

    @Test
    fun stepsAndInclusiveBounds() {
        assertFailsWith<IllegalArgumentException> { TimePickerConfig(minuteStep = 0) }
        assertFailsWith<IllegalArgumentException> { TimePickerConfig(secondStep = 7) }
        val steps = config.copy(minuteStep = 15, secondStep = 10)
        val rules = TimeRules(steps, false, LocalTime(9, 30, 0, 1), LocalTime(17, 20))
        assertEquals(LocalTime(9, 30, 10), rules.nearest(LocalTime(0, 0)))
        assertEquals(LocalTime(17, 15, 50), rules.nearest(LocalTime(23, 59)))
        assertEquals(LocalTime(10, 15), rules.nearest(LocalTime(10, 12)))
        assertEquals(LocalTime(9, 30, 10), rules.select(LocalTime(10, 15), TimePart.Hour, 9))
        assertNull(rules.select(LocalTime(10, 15), TimePart.Hour, 8))
        assertFalse(TimeRules(steps, false, LocalTime(1, 1), LocalTime(1, 2)).available)
        val minutes = TimeRules(steps.copy(precision = TimePrecision.Minute), false, null, null)
        assertEquals(LocalTime(14, 30), minutes.nearest(start))
        assertFalse(minutes.aligned(start))
    }

    @Test
    fun draftsCancelAndDismissWithoutChangingValue() = runComposeUiTest {
        var value by mutableStateOf<LocalTime?>(start)
        setContent {
            Box(Modifier.fillMaxSize().testTag("outside")) {
                TimePicker(value, { value = it }, timeConfig = config)
            }
        }
        val field = onNodeWithText("14:30:25")
        field.performClick()
        onNodeWithContentDescription("时").performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("取消").performClick()
        field.performClick()
        onNodeWithContentDescription("分").performMouseInput { moveTo(center); scroll(1f) }
        onNodeWithTag("outside").performMouseInput { click(bottomRight) }
        onNode(isPopup()).assertDoesNotExist()
        field.performClick()
        onNodeWithContentDescription("时").performKeyInput { pressKey(Key.Escape) }
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(start, value)
        onNodeWithContentDescription("清除内容").performClick()
        onNodeWithText("请选择时间").assertIsDisplayed()
        assertNull(value)
    }

    @Test
    fun scrollAndTapPreserveOtherColumns() = runComposeUiTest {
        var value by mutableStateOf(LocalTime(23, 59, 59))
        setContent { TimePicker(value, { value = it!! }, timeConfig = config) }
        onNodeWithText("23:59:59").performClick()
        onNodeWithContentDescription("分").performMouseInput { moveTo(center); scroll(1f) }
        onNodeWithContentDescription("秒").performMouseInput { click(percentOffset(0.5f, 0.7f)) }
        onNodeWithContentDescription("时").performMouseInput { click(percentOffset(0.5f, 0.3f)) }
        assertEquals(LocalTime(23, 59, 59), value)
        onNodeWithText("确认").performClick()
        onNodeWithText("22:00:00").assertIsDisplayed()
    }

    @Test
    fun digitsAndArrowsEditSegments() = runComposeUiTest {
        var value by mutableStateOf(start)
        setContent { TimePicker(value, { value = it!! }, timeConfig = config) }
        onNodeWithText("14:30:25").performClick()
        val hour = onNodeWithContentDescription("时")
        hour.assertIsFocused().performKeyInput { pressKey(Key.Zero) }
        hour.performKeyInput { pressKey(Key.Nine) }
        val minute = onNodeWithContentDescription("分")
        minute.assertIsFocused().performKeyInput { pressKey(Key.DirectionUp) }
        minute.performKeyInput { pressKey(Key.DirectionRight) }
        val second = onNodeWithContentDescription("秒")
        second.assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        second.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("09:29:26").assertIsDisplayed()
    }

    @Test
    fun typingValidatesPrecisionRangeAndCustomRule() = runComposeUiTest {
        var value by mutableStateOf<LocalTime?>(null)
        setContent {
            TimePicker(value, { value = it }, allowTextInput = true,
                minTime = LocalTime(9, 0), maxTime = LocalTime(18, 0),
                timeConfig = config.copy(precision = TimePrecision.Minute, minuteStep = 15),
                validateTime = { if (it.hour == 12) "午休" else null })
        }
        val input = onNode(hasSetTextAction())
        fun submit(text: String) {
            input.performClick().performTextReplacement(text)
            input.performKeyInput { pressKey(Key.Enter) }
        }
        submit("24:00")
        onNodeWithText("请输入有效时间").assertIsDisplayed()
        submit("08:30")
        onNodeWithText("该时间超出可选范围").assertIsDisplayed()
        submit("10:00:10")
        onNodeWithText("时间不符合设定的步长").assertIsDisplayed()
        submit("09:16")
        onNodeWithText("时间不符合设定的步长").assertIsDisplayed()
        submit("1230")
        onNodeWithText("午休").assertIsDisplayed()
        assertNull(value)
        input.performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("午休").assertDoesNotExist()
        submit("下午 6:00")
        input.assertTextEquals("18:00")
        assertEquals(LocalTime(18, 0), value)
    }

    @Test
    fun presetValidationAndImmediateMode() = runComposeUiTest {
        val calls = mutableListOf<LocalTime?>()
        var value by mutableStateOf(LocalTime(10, 0))
        setContent {
            TimePicker(value, { calls += it; value = it!! }, commitMode = DateCommitMode.Immediate,
                timeConfig = config.copy(format = TimeFormat.Hour12, precision = TimePrecision.Minute),
                presets = listOf(DatePreset("中午") { LocalTime(12, 0) }),
                validateTime = { if (it.hour == 12) "午休" else null })
        }
        onNodeWithText("上午 10:00").performClick()
        onNodeWithText("秒").assertDoesNotExist()
        onNodeWithText("快捷时间").performClick()
        onNodeWithText("中午").performClick()
        onNodeWithText("午休").assertIsDisplayed()
        assertTrue(calls.isEmpty())
        onNodeWithContentDescription("时段").performMouseInput { click(percentOffset(0.5f, 0.3f)) }
        onNodeWithText("上午 12:00").assertIsDisplayed()
        onNode(isPopup()).assertExists()
        assertEquals(LocalTime(0, 0), calls.single())
    }

    @Test
    fun customErrorsDisableConfirmationAndDraggingChangesTime() = runComposeUiTest {
        var value by mutableStateOf(start)
        setContent {
            TimePicker(value, { value = it!! }, timeConfig = config,
                validateTime = { if (it == start) "已约满" else null })
        }
        onNodeWithContentDescription("打开时间选择器").performClick()
        onNodeWithText("已约满").assertIsDisplayed()
        onNodeWithText("确认").assertIsNotEnabled()
        onNodeWithContentDescription("分").performMouseInput {
            moveTo(center)
            press()
            moveTo(percentOffset(0.5f, 0.25f), 100)
            release()
        }
        onNodeWithText("确认").assertIsEnabled().performClick()
        assertNotEquals(start.minute, value.minute)
        assertEquals(start.hour, value.hour)
    }

    @Test
    fun immediateEnterDoesNotResendAnAdjustment() = runComposeUiTest {
        val calls = mutableListOf<LocalTime?>()
        var value by mutableStateOf<LocalTime?>(start)
        setContent {
            TimePicker(value, { calls += it; value = it }, timeConfig = config, commitMode = DateCommitMode.Immediate)
        }
        onNodeWithText("14:30:25").performClick()
        val hour = onNodeWithContentDescription("时")
        hour.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("15:30:25").assertIsDisplayed()
        hour.performKeyInput { pressKey(Key.Enter) }
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(LocalTime(15, 30, 25), calls.single())
    }

    @Test
    fun rapidNumberEntryCommitsLatestDraft() = runComposeUiTest {
        var value by mutableStateOf<LocalTime?>(start)
        setContent { TimePicker(value, { value = it }, timeConfig = config) }
        onNodeWithText("14:30:25").performClick()
        onNodeWithContentDescription("时").performKeyInput {
            for (key in listOf(Key.One, Key.Zero, Key.Two, Key.Zero, Key.Three, Key.Zero, Key.Enter)) pressKey(key)
        }
        onNodeWithText("10:20:30").assertIsDisplayed()
    }

    @Test
    fun wheelChangeKeepsSingleDigitHour() = runComposeUiTest {
        var value by mutableStateOf<LocalTime?>(start)
        setContent { TimePicker(value, { value = it }, timeConfig = config) }
        onNodeWithText("14:30:25").performClick()
        onNodeWithContentDescription("时").performKeyInput { pressKey(Key.Seven) }
        onNodeWithContentDescription("分").performMouseInput { moveTo(center); scroll(1f) }
        onNodeWithText("确认").performClick()
        onNodeWithText("07:31:25").assertIsDisplayed()
    }

    @Test
    fun showcaseTimePickerOpensAndConfirmsPreset() = runComposeUiTest {
        setContent { App() }
        val grid = onNode(hasScrollToIndexAction() and !hasAnyAncestor(hasScrollToIndexAction()))
        grid.performScrollToNode(hasText("TimePicker"))
        onNodeWithContentDescription("打开时间选择器").performScrollTo().performClick()
        onNodeWithText("快捷时间").performClick()
        onNodeWithText("早晨").performScrollTo().performClick()
        onNodeWithText("确认").performClick()
        onNode(hasText("08:00:00", substring = true)).assertExists()
    }
}
