package com.hamster.destop.component

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import com.hamster.destop.component.parameter.*
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalTime
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PickerStyleTest {
    private fun SemanticsNodeInteraction.assertFill(color: Color) {
        val pixels = captureToImage().toPixelMap()
        assertEquals(color, pixels[4, pixels.height / 2])
    }

    private fun SemanticsNodeInteraction.assertPlain(background: Color) {
        assertFill(background)
        performMouseInput { moveTo(center) }
        assertFill(background)
        performMouseInput { exit() }
    }

    @Test
    fun timeShortcutsLeaveFocusOnTheWheel() = runComposeUiTest {
        val style = ComponentStyle(reduceMotion = true)
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides style) {
                TimePicker(LocalTime(8, 30), {}, presetsExpanded = true,
                    presets = listOf(DatePreset("午间") { LocalTime(12, 30) }))
            }
        }
        onNodeWithContentDescription("打开时间选择器").performClick()
        onNodeWithText("快捷时间").assertPlain(style.panel)
        val preset = onNodeWithText("午间")
        preset.assertPlain(style.panel)
        preset.performMouseInput { click() }
        preset.assertIsNotFocused()
        val now = onNodeWithText("现在")
        now.performMouseInput { click() }
        now.assertIsNotFocused()
        onNodeWithContentDescription("时").assertIsFocused()
        onNodeWithText("确认").assertFill(greenLight)
    }

    @Test
    fun dateShortcutsStayTransparentInDarkMode() = runComposeUiTest {
        val style = ComponentStyle(dark = true, reduceMotion = true)
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides style) {
                DateRangePicker(DateRange(LocalDate(2026, 1, 1), LocalDate(2026, 1, 2)), {},
                    presetsExpanded = true, presets = listOf(DatePresets.lastDays(7)))
            }
        }
        onNodeWithContentDescription("打开日历").performClick()
        onNodeWithText("快捷日期").assertPlain(style.panel)
        onNodeWithText("最近7天").assertPlain(style.panel)
        onNodeWithText("确认").assertFill(greenDark)
    }

    @Test
    fun dialogsUseTheThemeGreenByDefault() = runComposeUiTest {
        var input by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(dark = input, reduceMotion = true)) {
                if (input) InputDialog(onDismissRequest = {}, onConfirm = {})
                else ConfirmDialog(onDismissRequest = {}, onConfirm = {}) { Text("继续？") }
            }
        }
        onNodeWithText("确认").assertFill(greenLight)
        runOnIdle { input = true }
        onNodeWithText("确认").assertFill(greenDark)
    }
}
