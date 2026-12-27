package com.hamster.destop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DialogTest {
    @Test
    fun cardGrowsAndRisesThenShrinksAndDropsBeforeDismissal() = runComposeUiTest {
        var visible by mutableStateOf(false)
        setContent {
            Dialog(visible, { visible = false }) {
                Box(Modifier.size(220.dp, 100.dp).background(Color.Red))
            }
        }
        val window = onNode(isDialog())
        // 退场时卡片语义已隐藏，直接检查窗口中红色内容的宽度和中心位置。
        fun bounds(): Pair<Int, Float> {
            val pixels = window.captureToImage().toPixelMap()
            fun red(x: Int, y: Int) = pixels[x, y].let { it.red - it.green > 0.1f }
            val width = (0 until pixels.width).count { red(it, pixels.height / 2) }
            val rows = (0 until pixels.height).filter { red(pixels.width / 2, it) }
            assertTrue(rows.isNotEmpty())
            return width to (rows.first() + rows.last()) / 2f
        }
        mainClock.autoAdvance = false
        runOnIdle { visible = true }
        mainClock.advanceTimeBy(96)
        val opening = bounds()
        mainClock.advanceTimeBy(200)
        val open = bounds()
        assertTrue(opening.first < open.first && opening.second > open.second, "$opening -> $open")
        runOnIdle { visible = false }
        mainClock.advanceTimeBy(96)
        val closing = bounds()
        assertTrue(closing.first < open.first && closing.second > open.second, "$open -> $closing")
        mainClock.advanceTimeBy(144)
        window.assertDoesNotExist()
    }

    @Test
    fun baseTitleIsCenteredAboveCustomContentAndOptional() = runComposeUiTest {
        val visible = mutableStateOf(true)
        var title by mutableStateOf<String?>("Details")
        setContent {
            DialogHost {
                Dialog(visible, Modifier.testTag("card").width(360.dp), title = title) {
                    Text("Content")
                }
            }
        }
        val card = onNodeWithTag("card").fetchSemanticsNode().boundsInWindow
        val heading = onNodeWithText("Details").fetchSemanticsNode().boundsInWindow
        val body = onNodeWithText("Content")
        assertEquals(card.center.x, heading.center.x, 1f)
        assertTrue(heading.bottom < body.fetchSemanticsNode().boundsInWindow.top)
        runOnIdle { title = null }
        onNodeWithText("Details").assertDoesNotExist()
        body.assertIsDisplayed()
        runOnIdle { visible.value = false }
        body.assertDoesNotExist()
    }

    @Test
    fun confirmSupportsCustomContentButtonOrderColorsAndDismissal() = runComposeUiTest {
        var visible by mutableStateOf(true)
        var checked by mutableStateOf(false)
        val events = mutableListOf<String>()
        setContent {
            ConfirmDialog(
                visible = visible,
                title = "Save changes",
                confirmText = "Save",
                cancelText = "Discard",
                confirmButtonColor = Color.Red,
                cancelButtonColor = Color.Blue,
                onDismissRequest = { events.add("dismiss"); visible = false },
                onConfirm = { events.add("save:$checked") }
            ) {
                CheckBox(checked, { checked = it }, Modifier.testTag("check"))
            }
        }
        onNodeWithTag("check").performClick()
        val cancel = onNodeWithText("Discard")
        val confirm = onNodeWithText("Save")
        val left = cancel.fetchSemanticsNode().boundsInWindow
        val right = confirm.fetchSemanticsNode().boundsInWindow
        assertTrue(left.right < right.left)
        assertEquals(left.center.y, right.center.y, 1f)
        fun buttonColor(node: SemanticsNodeInteraction): Color {
            val pixels = node.captureToImage().toPixelMap()
            return pixels[8, pixels.height / 2]
        }
        assertEquals(Color.Blue, buttonColor(cancel))
        assertEquals(Color.Red, buttonColor(confirm))
        confirm.performClick()
        runOnIdle { assertEquals(listOf("save:true"), events) }
        cancel.performClick()
        confirm.assertDoesNotExist()
        runOnIdle { assertEquals(listOf("save:true", "dismiss"), events) }
    }

    @Test
    fun customCancelReplacesDefaultButOutsideClickStillDismisses() = runComposeUiTest {
        val visible = mutableStateOf(true)
        var canceled = 0
        setContent {
            ConfirmDialog(
                visible = visible,
                onConfirm = { error("unexpected confirm") },
                onCancel = { canceled++ }
            ) { Text("Question") }
        }
        onNodeWithText("取消").performClick()
        runOnIdle {
            assertEquals(1, canceled)
            assertTrue(visible.value)
        }
        onNode(isDialog()).performMouseInput { click(topLeft) }
        onNodeWithText("Question").assertDoesNotExist()
        runOnIdle {
            assertFalse(visible.value)
            assertEquals(1, canceled)
        }
    }

    @Test
    fun inputUsesTheProvidedHintAndIndependentCancelAction() = runComposeUiTest {
        var visible by mutableStateOf(true)
        var canceled = false
        setContent {
            InputDialog(
                visible = visible,
                title = "Create",
                hint = "Enter a name",
                cancelText = "Back",
                onDismissRequest = { error("unexpected dismiss") },
                onCancel = { canceled = true; visible = false },
                onConfirm = { error("unexpected confirm") }
            )
        }
        onNodeWithText("Enter a name").assertIsDisplayed()
        onNode(hasSetTextAction()).performTextInput("Draft")
        onNodeWithText("Back").performClick()
        onNode(hasSetTextAction()).assertDoesNotExist()
        runOnIdle { assertTrue(canceled) }
    }

    @Test
    fun inputStartsFocusedAndSubmitsByButtonOrEnterWithoutRetainingCanceledEdits() = runComposeUiTest {
        val visible = mutableStateOf(true)
        val values = mutableListOf<String>()
        setContent {
            InputDialog(
                visible = visible,
                title = "Rename",
                initialValue = "Original",
                confirmText = "Apply",
                onConfirm = { values.add(it); visible.value = false }
            )
        }
        val editor = onNode(hasSetTextAction())
        editor.assertIsFocused().assertTextEquals("Original").performTextReplacement("Discard me")
        onNodeWithText("取消").performClick()
        editor.assertDoesNotExist()
        runOnIdle {
            assertTrue(values.isEmpty())
            visible.value = true
        }
        editor.assertIsFocused().assertTextEquals("Original").performTextReplacement("新名称")
        onNodeWithText("Apply").performMouseInput { click() }
        editor.assertDoesNotExist()
        runOnIdle { visible.value = true }
        editor.assertIsFocused().performTextReplacement("Final")
        editor.performKeyInput { pressKey(Key.Enter) }
        editor.assertDoesNotExist()
        runOnIdle { assertEquals(listOf("新名称", "Final"), values) }
    }
}
