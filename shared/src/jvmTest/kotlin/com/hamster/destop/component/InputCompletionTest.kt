package com.hamster.destop.component

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.FieldDefaults
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class InputCompletionTest {
    @Test
    fun regexMatchesTheEntireReplacementAndAllowsClearing() = runComposeUiTest {
        var value by mutableStateOf("123")
        var pattern by mutableStateOf("[0-9]+")
        val changes = mutableListOf<String>()
        setContent {
            Input(value, { changes.add(it); value = it }, inputRegex = pattern)
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextInputSelection(TextRange(1, 2))
        editor.performTextInput("4x")
        editor.assertTextEquals("123")
        editor.performTextInput("45")
        editor.assertTextEquals("1453")
        editor.performTextClearance()
        runOnIdle { pattern = "[a-z]+" }
        editor.performTextReplacement("23")
        editor.assertTextEquals("")
        editor.performTextInput("ok")
        runOnIdle { assertEquals(listOf("1453", "", "ok"), changes) }
    }

    @Test
    fun tabAppendsOnceAndThenMovesFocus() = runComposeUiTest {
        var value by mutableStateOf("")
        val changes = mutableListOf<String>()
        var submitted = ""
        setContent {
            Column {
                Input(
                    value, { value = it; changes.add(it) }, supplementaryText = ".kt",
                    maxLength = 5, showCounter = true, onSubmit = { submitted = it }
                )
                Input("next", {})
            }
        }
        val editor = onAllNodes(hasSetTextAction())[0]
        editor.performClick().performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("next").assertIsFocused()
        editor.performClick().performTextInput("ab")
        editor.assertTextEquals("ab")
        onNodeWithText("2 / 5").assertExists()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals("ab", submitted) }
        editor.performTextInputSelection(TextRange(0, 2))
        editor.performKeyInput { pressKey(Key.Tab) }
        editor.assertIsFocused().assertTextEquals("ab.kt")
        editor.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(5)))
        onNodeWithText("5 / 5").assertExists()
        editor.performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("next").assertIsFocused()
        runOnIdle { assertEquals(listOf("ab", "ab.kt"), changes) }
    }

    @Test
    fun areaRejectsInvalidEditsAndValidatesTheWholeCompletion() = runComposeUiTest {
        var value by mutableStateOf("标题")
        var suggestion by mutableStateOf("123")
        val changes = mutableListOf<String>()
        setContent {
            InputArea(value, { value = it; changes.add(it) }, maxLength = 5, maxLines = 2,
                inputRegex = "[标题正文\\n]+", supplementaryText = suggestion)
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextReplacement("标题1")
        editor.assertTextEquals("标题")
        editor.performKeyInput { pressKey(Key.Tab) }
        editor.assertIsFocused().assertTextEquals("标题")
        runOnIdle { suggestion = "\n正文文" }
        editor.performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("最多输入 5 个字符").assertExists()
        editor.assertTextEquals("标题")
        runOnIdle { suggestion = "\n\n文" }
        editor.performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("最多输入 2 行").assertExists()
        runOnIdle { suggestion = "\r\n正文" }
        editor.performKeyInput { pressKey(Key.Tab) }
        editor.assertTextEquals("标题\n正文")
        runOnIdle { assertEquals(listOf("标题\n正文"), changes) }
    }

    @Test
    fun previewIsPaintedAtHalfOpacityOutsideTheSelectableText() = runComposeUiTest {
        var value by mutableStateOf("")
        val colors = FieldDefaults.colors(
            backgroundColor = Color.White, textColor = Color.Blue, focusedBorderColor = Color.Black
        )
        setContent {
            Column {
                Input(value, { value = it }, size = DpSize(240.dp, 80.dp), supplementaryText = "MMMM", colors = colors)
                InputArea("I\nI", {}, supplementaryText = "MMMM", colors = colors)
            }
        }
        val editors = onAllNodes(hasSetTextAction())
        fun blueStrength(index: Int): Float {
            val pixels = editors[index].captureToImage().toPixelMap()
            return (32 until pixels.width - 10).maxOf { x ->
                (4 until pixels.height - 4).maxOf { y ->
                    val pixel = pixels[x, y]
                    pixel.blue - pixel.red
                }
            }
        }
        assertEquals(0f, blueStrength(0), 0.02f)
        runOnIdle { value = "I" }
        editors[0].assertTextEquals("I")
        assertEquals(0.5f, blueStrength(0), 0.05f)
        val pixels = editors[0].captureToImage().toPixelMap()
        fun firstBlueRow(columns: IntRange) = (0 until pixels.height).first { y ->
            columns.any { x -> pixels[x, y].blue - pixels[x, y].red > 0.3f }
        }
        assertEquals(firstBlueRow(10..17).toFloat(), firstBlueRow(32..54).toFloat(), 1f)
        editors[1].assertTextEquals("I\nI")
        assertEquals(0.5f, blueStrength(1), 0.05f)
    }

    @Test
    fun previewFollowsTheLastLineAndWrapsWithoutChangingTheValue() = runComposeUiTest {
        var suffix by mutableStateOf("")
        val colors = FieldDefaults.colors(backgroundColor = Color.White, textColor = Color.Blue)
        setContent {
            InputArea("I\nI", {}, size = DpSize(120.dp, 144.dp), colors = colors, supplementaryText = suffix)
        }
        val editor = onNode(hasSetTextAction())
        editor.assertTextEquals("I\nI")
        runOnIdle { suffix = "MMMMMMMMMMMMMMM" }
        val pixels = editor.captureToImage().toPixelMap()
        val rows = (0 until pixels.height).filter { y ->
            (30 until pixels.width - 10).any { x -> pixels[x, y].blue - pixels[x, y].red > 0.3f }
        }
        assertTrue(rows.isNotEmpty())
        assertTrue(rows.first() > 26, "Preview overlaps the first line")
        assertTrue(rows.last() - rows.first() > 20, "Preview must wrap to the next line")
        editor.assertTextEquals("I\nI")
    }

    @Test
    fun tabRespectsGraphemeLimitWithoutPartialInsertion() = runComposeUiTest {
        var value by mutableStateOf("A")
        var suffix by mutableStateOf("👨‍👩‍👧‍👦B")
        setContent { Input(value, { value = it }, maxLength = 2, supplementaryText = suffix) }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performKeyInput { pressKey(Key.Tab) }
        editor.assertIsFocused().assertTextEquals("A")
        onNodeWithText("最多输入 2 个字符").assertExists()
        runOnIdle { suffix = "👨‍👩‍👧‍👦" }
        editor.performKeyInput { pressKey(Key.Tab) }
        editor.assertTextEquals("A👨‍👩‍👧‍👦")
    }

    @Test
    fun readOnlyAndShiftTabMoveFocusWithoutAccepting() = runComposeUiTest {
        setContent {
            Column {
                Input("first", { error("read-only") }, readOnly = true, supplementaryText = "x")
                InputArea("second", { error("shift tab") }, supplementaryText = "y")
            }
        }
        onNodeWithText("first").performClick().performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("second").assertIsFocused().performKeyInput {
            withKeyDown(Key.ShiftLeft) { pressKey(Key.Tab) }
        }
        onNodeWithText("first").assertIsFocused()
    }
    @Test
    fun rejectedSuggestionLetsSecondTabLeave() = runComposeUiTest {
        setContent {
            androidx.compose.foundation.layout.Column {
                Input("ab", {}, supplementaryText = "123", inputRegex = "[a-z]+")
                Input("next", {})
            }
        }
        val editor = onNodeWithText("ab")
        editor.performClick().performKeyInput { pressKey(Key.Tab) }
        editor.assertIsFocused()
        onNodeWithText("补全内容不符合输入格式").assertExists()
        editor.performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("next").assertIsFocused()
    }
}
