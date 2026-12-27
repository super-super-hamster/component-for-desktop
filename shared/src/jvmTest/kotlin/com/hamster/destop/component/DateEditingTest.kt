package com.hamster.destop.component

import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.parseCalendarDate
import com.hamster.destop.component.function.picker.calendarWeek
import com.hamster.destop.component.parameter.CalendarConfig
import kotlin.test.*
import kotlinx.datetime.*

@OptIn(ExperimentalTestApi::class)
class DateEditingTest {
    private fun dec(day: Int) = LocalDate(2026, 12, day)

    @Test
    fun commonFormatsAndLeapDays() {
        for (text in listOf("20261207", "2026-12-7", "2026/12/07", "2026.12.7", " 2026 年 12 月 7 日 ")) {
            assertEquals(dec(7), parseCalendarDate(text), text)
        }
        assertEquals(LocalDate(2024, 2, 29), parseCalendarDate("20240229"))
        for (text in listOf("", "20260229", "2026-13-1", "2026/01-02", "12/07/2026", "2026011", "00000101")) {
            assertNull(parseCalendarDate(text), text)
        }
    }

    @Test
    fun manualSingleCommitsOnlyValidValuesAndRestoresOnEscape() = runComposeUiTest {
        var value by mutableStateOf<LocalDate?>(dec(1))
        val calls = mutableListOf<LocalDate?>()
        setContent {
            DatePicker(value, { calls += it; value = it }, allowTextInput = true,
                minDate = dec(1), dateEnabled = { it != dec(2) },
                validateDate = { if (it == dec(3)) "Booked" else null })
        }
        val editor = onNode(hasSetTextAction())
        fun submit(input: String) {
            editor.performClick().performTextReplacement(input)
            editor.performKeyInput { pressKey(Key.Enter) }
        }
        submit("2026-02-30")
        onNodeWithText("请输入有效日期").assertIsDisplayed()
        submit("20261130")
        onNodeWithText("该日期不可选").assertIsDisplayed()
        submit("20261202")
        onNodeWithText("该日期不可选").assertIsDisplayed()
        submit("20261203")
        onNodeWithText("Booked").assertIsDisplayed()
        editor.assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        editor.assertTextEquals("2026-12-01")
        onNodeWithText("Booked").assertDoesNotExist()
        assertTrue(calls.isEmpty())
        submit("20261207")
        editor.assertTextEquals("2026-12-07")
        assertEquals(listOf<LocalDate?>(dec(7)), calls)
        onNodeWithContentDescription("清除内容").performClick()
        runOnIdle { assertNull(value) }
    }

    @Test
    fun twoEditorsKeepDraftAcrossTabAndAcceptRangePaste() = runComposeUiTest {
        var value by mutableStateOf<DateRange?>(null)
        val calls = mutableListOf<DateRange?>()
        setContent {
            DateRangePicker(value, { calls += it; value = it }, allowTextInput = true,
                maxRangeDays = 10, validateRange = { if (it.days == 2) "Too short" else null })
        }
        val start = onNodeWithContentDescription("开始日期")
        val end = onNodeWithContentDescription("结束日期")
        start.performClick().performTextInput("20261207")
        start.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("请填写完整的起止日期").assertExists()
        start.performKeyInput { pressKey(Key.Tab) }
        end.assertIsFocused().performTextInput("2026-12-6")
        end.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Too short").assertExists()
        end.performTextReplacement("20261230")
        end.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("最多可选择 10 天").assertExists()
        assertTrue(calls.isEmpty())
        end.performTextReplacement("2026-12-1")
        end.performKeyInput { pressKey(Key.Enter) }
        start.assertTextEquals("2026-12-01")
        end.assertTextEquals("2026-12-07")
        start.performClick().performTextReplacement("2026年12月30日 至 2027/1/2")
        end.assertTextEquals("2027/1/2")
        start.performKeyInput { pressKey(Key.Enter) }
        end.assertTextEquals("2027-01-02")
        assertEquals(listOf<DateRange?>(DateRange(dec(1), dec(7)), DateRange(dec(30), LocalDate(2027, 1, 2))), calls)
    }

    @Test
    fun replacingARangeWithTheSameStartAndPastingAtEitherEndpoint() = runComposeUiTest {
        var value by mutableStateOf<DateRange?>(DateRange(dec(1), dec(7)))
        setContent { DateRangePicker(value, { value = it }, allowTextInput = true) }
        val start = onNodeWithContentDescription("开始日期")
        val end = onNodeWithContentDescription("结束日期")
        start.requestFocus().performTextReplacement("2026-12-01 → 2026-12-11")
        end.assertTextEquals("2026-12-11")
        start.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(DateRange(dec(1), dec(11)), value) }
        end.requestFocus().performTextInput("20261208 ~ 20261219")
        start.assertTextEquals("20261208")
        end.assertTextEquals("20261219")
        end.performKeyInput { pressKey(Key.Escape) }
        start.assertTextEquals("2026-12-01")
        end.assertTextEquals("2026-12-11")
    }

    @Test
    fun customParsingAndExternalValueReset() = runComposeUiTest {
        var value by mutableStateOf<LocalDate?>(dec(1))
        var locked by mutableStateOf(false)
        setContent {
            DatePicker(value, { value = it }, allowTextInput = true, readOnly = locked,
                dateFormatter = { "Dec ${it.day}" },
                dateParser = { dec(it.removePrefix("Dec ").toInt()) })
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextReplacement("abc")
        editor.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("请输入有效日期").assertExists()
        editor.performTextReplacement("Dec 13")
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(dec(13), value) }
        editor.performClick().performTextReplacement("Dec 17")
        runOnIdle { value = dec(20) }
        editor.assertTextEquals("Dec 20")
        runOnIdle { locked = true }
        editor.assertDoesNotExist()
        onNodeWithText("Dec 20").assertIsNotEnabled()
    }

    @Test
    fun calendarCanFinishTypedRangeWithoutEarlyCommit() = runComposeUiTest {
        var value by mutableStateOf<DateRange?>(null)
        setContent { DateRangePicker(value, { value = it }, Modifier.width(210.dp), allowTextInput = true) }
        val start = onNodeWithContentDescription("开始日期")
        start.performClick().performTextInput("2026-12-30")
        start.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithContentDescription("2026-12-30").assertIsSelected()
        onNodeWithContentDescription("2027-01-01").performClick()
        onNodeWithText("共 3 天").assertExists()
        assertNull(value)
        onNodeWithText("确认").performClick()
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(DateRange(dec(30), LocalDate(2027, 1, 1)), value)
    }

    @Test
    fun weekYearsAndCustomCellsFollowTheDisplayedRow() = runComposeUiTest {
        assertEquals(2020 to 53, calendarWeek(LocalDate(2020, 12, 28)))
        assertEquals(2021 to 1, calendarWeek(LocalDate(2021, 1, 3)))
        assertEquals(2026 to 1, calendarWeek(LocalDate(2025, 12, 29)))
        var selected by mutableStateOf<LocalDate?>(LocalDate(2021, 1, 1))
        setContent {
            Calendar(selectedDate = selected, onDateSelected = { selected = it },
                calendarConfig = CalendarConfig(showWeekNumbers = true)) {
                if (date.day == 2 && isCurrentMonth) {
                    Text(if (isSelected) "Chosen" else "Event")
                } else DayNumber()
            }
        }
        onNodeWithContentDescription("2020 年第 53 周").assertIsDisplayed()
        onNodeWithContentDescription("2021 年第 1 周").assertIsDisplayed()
        onNodeWithText("Event").performClick()
        onNodeWithText("Chosen").assertIsSelected()
        assertEquals(LocalDate(2021, 1, 2), selected)
    }
}
