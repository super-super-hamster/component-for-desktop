package com.hamster.destop.component

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import com.hamster.destop.component.function.*
import com.hamster.destop.component.parameter.*
import kotlin.test.*
import kotlinx.datetime.*

@OptIn(ExperimentalTestApi::class)
class DatePickerTest {
    private fun dec(day: Int) = LocalDate(2026, 12, day)
    private val week = DateRange(dec(1), dec(7))

    @Test
    fun datesAndCalendarArithmetic() {
        assertEquals(7, week.days)
        assertTrue(dec(7) in week)
        assertFalse(dec(8) in week)
        assertEquals(1, dayRange(dec(1)).days)
        assertEquals(week, orderedRange(dec(7), dec(1)))
        assertFailsWith<IllegalArgumentException> { DateRange(dec(7), dec(1)) }
        val grid = calendarDates(dec(7), DayOfWeek.SUNDAY)
        assertEquals(42, grid.size)
        assertEquals(LocalDate(2026, 11, 29), grid.first())
        assertEquals(LocalDate(2027, 1, 9), grid.last())
        val state = CalendarState(LocalDate(2024, 1, 31))
        state.nextMonth()
        assertEquals(LocalDate(2024, 2, 29), state.cursor)
        state.nextYear()
        assertEquals(LocalDate(2025, 2, 28), state.cursor)
        state.goToMonth(2026, 12)
        state.nextMonth()
        assertEquals(2027, state.displayedYear)
        assertEquals(1, state.displayedMonth)
        assertEquals(7, DatePresets.lastDays(7).value().days)
    }

    @Test
    fun validationIsSharedWithPresetsAndDoesNotCommitInvalidDrafts() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        var range by mutableStateOf<DateRange?>(week)
        val changes = mutableListOf<DateRange?>()
        setContent {
            DateRangePicker(
                range, { range = it; changes += it },
                presets = listOf(DatePreset("Too long") { DateRange(dec(1), dec(20)) }),
                presetsExpanded = expanded, onPresetsExpandedChange = { expanded = it },
                selectionHint = { start, end -> if (start != null && end == null) "Pick end" else "" },
                validateRange = { if (it.days > 7) "Seven days maximum" else null }
            )
        }
        onNodeWithContentDescription("打开日历").performClick()
        onNodeWithText("Too long").assertDoesNotExist()
        onNodeWithText("快捷日期").performClick()
        onNodeWithText("Too long").performClick()
        assertTrue(expanded)
        val message = onNodeWithText("Seven days maximum")
        message.assertIsDisplayed()
        assertTrue(message.fetchSemanticsNode().boundsInWindow.bottom <=
            onNodeWithText("一").fetchSemanticsNode().boundsInWindow.top)
        onNodeWithText("确认").assertIsNotEnabled().performMouseInput { click() }
        assertTrue(changes.isEmpty())
        onNodeWithContentDescription("2026-12-15").performClick()
        message.assertDoesNotExist()
        onNodeWithText("Pick end").assertIsDisplayed()
        onNodeWithText("确认").assertIsNotEnabled()
        onNodeWithContentDescription("2026-12-09").performClick()
        onNodeWithText("Pick end").assertDoesNotExist()
        onNodeWithText("共 7 天").assertIsDisplayed()
        assertTrue(changes.isEmpty())
        onNodeWithText("确认").assertIsEnabled().performClick()
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(listOf<DateRange?>(DateRange(dec(9), dec(15))), changes)
    }

    @Test
    fun editingEndpointsAndCancellingRestoresOriginalValue() = runComposeUiTest {
        var range by mutableStateOf<DateRange?>(week)
        setContent {
            Box(Modifier.fillMaxSize().testTag("surface")) {
                DateRangePicker(range, { range = it })
            }
        }
        onNodeWithText("2026-12-01").performClick()
        onNodeWithContentDescription("2026-12-04").performClick()
        onNodeWithText("共 4 天").assertExists()
        onNodeWithText("取消").performClick()
        assertEquals(week, range)
        onNodeWithText("2026-12-07").performClick()
        onNodeWithContentDescription("2026-12-10").performClick()
        onNodeWithText("共 10 天").assertExists()
        onNodeWithTag("surface").performMouseInput { click(bottomRight) }
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(week, range)
        onNodeWithText("2026-12-07").performClick()
        onNodeWithContentDescription("2026-12-12").performClick()
        onNodeWithText("确认").performClick()
        onNodeWithText("2026-12-12").assertIsDisplayed()
        assertEquals(DateRange(dec(1), dec(12)), range)
        onNodeWithContentDescription("清除内容").performClick()
        assertNull(range)
    }

    @Test
    fun disabledDatesOnlyConstrainEndpointsAndHoverDoesNotSubmit() = runComposeUiTest {
        var range by mutableStateOf<DateRange?>(week)
        setContent {
            Calendar(
                selectedRange = range, onRangeSelected = { range = it },
                dateEnabled = { it != dec(4) }, minDate = dec(1), maxDate = dec(31)
            )
        }
        onNodeWithContentDescription("2026-12-04").assertIsNotEnabled()
        onNodeWithContentDescription("2026-11-30").assertIsNotEnabled()
        onNodeWithContentDescription("2026-12-02").performClick()
        onNodeWithContentDescription("2026-12-09").performMouseInput { moveTo(center) }
        onNodeWithText("共 8 天").assertExists()
        assertEquals(week, range)
        onNodeWithContentDescription("2026-12-09").performMouseInput { click() }
        runOnIdle { assertEquals(DateRange(dec(2), dec(9)), range) }
        onNodeWithContentDescription("2026-12-09").performClick().performClick()
        runOnIdle { assertEquals(dayRange(dec(9)), range) }
    }

    @Test
    fun singleImmediateValidatesBeforeCallingBack() = runComposeUiTest {
        val changes = mutableListOf<LocalDate?>()
        setContent {
            DatePicker(dec(5), { changes += it }, validateDate = { if (it == dec(7)) "Unavailable" else "" })
        }
        onNodeWithText("2026-12-05").performClick()
        onNodeWithContentDescription("2026-12-07").performClick()
        onNodeWithText("Unavailable").assertIsDisplayed()
        assertTrue(changes.isEmpty())
        onNodeWithContentDescription("2026-12-08").performClick()
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(listOf<LocalDate?>(dec(8)), changes)
    }

    @Test
    fun keysJumpToYearMonthAndLeapDay() = runComposeUiTest {
        var date by mutableStateOf<LocalDate?>(dec(31))
        setContent { DatePicker(date, { date = it }) }
        onNodeWithText("2026-12-31").requestFocus().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("2026年").performClick()
        onNodeWithText("输入四位年份").performKeyInput {
            pressKey(Key.Two); pressKey(Key.Zero); pressKey(Key.Two); pressKey(Key.Four)
        }
        onNodeWithText("2月").performClick()
        onNodeWithContentDescription("2024-02-29").performKeyInput { pressKey(Key.Enter) }
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(LocalDate(2024, 2, 29), date)
    }

    @Test
    fun crossMonthSelectionAndEscape() = runComposeUiTest {
        var range by mutableStateOf<DateRange?>(week)
        setContent {
            DateRangePicker(range, { range = it }, minRangeDays = 2, maxRangeDays = 10)
        }
        val open = onNodeWithContentDescription("打开日历")
        open.performClick()
        onNodeWithContentDescription("2026-12-30").performClick()
        onNodeWithContentDescription("下一页").performClick()
        onNodeWithContentDescription("2027-01-03").performClick()
        onNodeWithText("共 5 天").assertExists()
        onNodeWithText("确认").performClick()
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(DateRange(dec(30), LocalDate(2027, 1, 3)), range)
        open.performClick()
        onNodeWithContentDescription("2026-12-03").performClick().performClick()
        onNodeWithText("请至少选择 2 天").assertExists()
        onNodeWithText("确认").assertIsNotEnabled().performKeyInput { pressKey(Key.Escape) }
        onNode(isPopup()).assertDoesNotExist()
        assertEquals(dec(30), range?.start)
    }

    @Test
    fun controlledPresetsAndShortPanelKeepActionsReachable() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        val requested = mutableListOf<Boolean>()
        val changes = mutableListOf<DateRange?>()
        setContent {
            DateRangePicker(
                week, { changes += it }, popupConfig = PopupConfig(size = PopupSize(310.dp, 280.dp)),
                presets = listOf(DatePreset("Special") { DateRange(dec(3), dec(5)) }),
                presetsExpanded = expanded, onPresetsExpandedChange = { requested += it }
            )
        }
        onNodeWithContentDescription("打开日历").performClick()
        onNodeWithText("快捷日期").performScrollTo().performClick()
        assertEquals(listOf(true), requested)
        onNodeWithText("Special").assertDoesNotExist()
        runOnIdle { expanded = true }
        onNodeWithText("Special").performScrollTo().performClick()
        onNodeWithText("确认").assertIsDisplayed().performClick()
        assertEquals(listOf<DateRange?>(DateRange(dec(3), dec(5))), changes)
    }

    @Test
    fun wheelAndKeyboardNavigationLeaveSelectionAlone() = runComposeUiTest {
        var value by mutableStateOf<LocalDate?>(dec(7))
        lateinit var state: CalendarState
        setContent {
            state = rememberCalendarState(dec(7))
            Calendar(selectedDate = value, onDateSelected = { value = it }, state = state)
        }
        onNodeWithContentDescription("2026-12-07").performMouseInput {
            moveTo(center)
            scroll(1f)
        }
        runOnIdle {
            assertEquals(LocalDate(2027, 1, 7), state.cursor)
            assertEquals(dec(7), value)
        }
        onNodeWithContentDescription("2027-01-07").performClick()
        onNodeWithContentDescription("2027-01-07").performKeyInput {
            pressKey(Key.PageUp)
            keyDown(Key.ShiftLeft)
            pressKey(Key.PageUp)
            keyUp(Key.ShiftLeft)
            pressKey(Key.DirectionRight)
        }
        runOnIdle {
            assertEquals(LocalDate(2025, 12, 8), state.cursor)
            assertEquals(LocalDate(2027, 1, 7), value)
        }
        onNodeWithContentDescription("2025-12-08").performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(LocalDate(2025, 12, 8), value) }
    }

    @Test
    fun customSingleHintAndValidationAreSeparate() = runComposeUiTest {
        var value by mutableStateOf<LocalDate?>(dec(1))
        setContent {
            DatePicker(
                value, { value = it }, commitMode = DateCommitMode.Confirm,
                selectionHint = { if (it == dec(1)) "" else "Note" },
                validateDate = { if (it == dec(3)) "Invalid" else null }
            )
        }
        onNodeWithText("2026-12-01").performClick()
        onNodeWithText("Note").assertDoesNotExist()
        onNodeWithContentDescription("2026-12-03").performClick()
        onNodeWithText("Invalid").assertIsDisplayed()
        onNodeWithText("Note").assertDoesNotExist()
        onNodeWithText("确认").assertIsNotEnabled()
        onNodeWithContentDescription("2026-12-04").performClick()
        onNodeWithText("Note").assertIsDisplayed()
        onNodeWithText("确认").assertIsEnabled().performClick()
        onNodeWithText("2026-12-04").assertIsDisplayed()
    }

    @Test
    fun changingRulesAndReadOnlyStateRevokePendingConfirmation() = runComposeUiTest {
        var allowed by mutableStateOf(true)
        var locked by mutableStateOf(false)
        setContent {
            DateRangePicker(week, { fail("Unexpected commit") }, dateEnabled = { allowed }, readOnly = locked)
        }
        val open = onNodeWithContentDescription("打开日历")
        open.performClick()
        onNodeWithText("确认").assertIsEnabled()
        runOnIdle { allowed = false }
        onNodeWithText("该日期不可选").assertIsDisplayed()
        onNodeWithText("确认").assertIsNotEnabled()
        runOnIdle { locked = true }
        onNode(isPopup()).assertDoesNotExist()
        open.assertIsNotEnabled()
        onNodeWithContentDescription("清除内容").assertIsNotEnabled()
    }

    @Test
    fun showcaseUsesThreeIndependentCalendars() = runComposeUiTest {
        setContent { App() }
        val grid = onNode(hasScrollToIndexAction() and !hasAnyAncestor(hasScrollToIndexAction()))
        grid.performScrollToNode(hasText("DateRangePicker"))
        onNodeWithText("Calendar").performScrollTo().assertIsDisplayed()
        onNodeWithText("请选择日期").performScrollTo().performClick()
        onNode(hasText("今天") and hasAnyAncestor(isPopup())).assertIsDisplayed().performClick()
        onNode(isPopup()).assertDoesNotExist()
        onNodeWithText(localToday().toString()).assertIsDisplayed()
        onNodeWithText("开始日期").performScrollTo().performClick()
        onNodeWithText("最近7天").performScrollTo().performClick()
        onNodeWithText("共 7 天").assertIsDisplayed()
        onNodeWithText("确认").assertIsDisplayed().performClick()
        onNode(isPopup()).assertDoesNotExist()
        onNodeWithText(DatePresets.lastDays(7).value().start.toString()).assertIsDisplayed()
    }
}
