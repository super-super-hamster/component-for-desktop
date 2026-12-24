package com.hamster.destop.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class ShortcutInputTest {
    @Test
    fun recordsOnlyOnMainKeyAndSupportsEditingAnExistingShortcut() = runComposeUiTest {
        val changes = mutableListOf<String>()
        setContent {
            var value by remember { mutableStateOf("Ctrl+N") }
            ShortcutInput(value, { changes.add(it); value = it })
        }
        onNodeWithText("Ctrl+N").performMouseInput { click() }
        val editor = onNode(isFocused())
        editor.performKeyInput { keyDown(Key.CtrlLeft); keyDown(Key.ShiftLeft) }
        onNodeWithText("Ctrl+Shift").assertIsDisplayed()
        runOnIdle { assertEquals(emptyList(), changes) }
        editor.performKeyInput { pressKey(Key.S); keyUp(Key.ShiftLeft); keyUp(Key.CtrlLeft) }
        onNodeWithText("Ctrl+Shift+S").performClick()
        editor.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.NumPadAdd) } }
        onNodeWithText("Ctrl++").performClick()
        editor.performKeyInput { pressKey(Key.F2) }
        onNodeWithText("F2").assertIsDisplayed()
        runOnIdle { assertEquals(listOf("Ctrl+Shift+S", "Ctrl++", "F2"), changes) }
    }

    @Test
    fun escapeFocusLossAndModifierOnlyPreserveValue() = runComposeUiTest {
        setContent {
            Column {
                ShortcutInput("Alt+X", { error("Unexpected edit") })
                Button(onClick = {}) { Text("Other") }
            }
        }
        val target = onNodeWithText("Alt+X")
        target.performClick()
        onNode(isFocused()).performKeyInput { pressKey(Key.AltLeft); pressKey(Key.Escape) }
        target.assertIsDisplayed().performClick()
        onNodeWithText("Other").requestFocus()
        target.assertIsDisplayed()
    }

    @Test
    fun conflictCanBeRetriedClearedAndRestored() = runComposeUiTest {
        val changes = mutableListOf<String>()
        setContent {
            var value by remember { mutableStateOf("F2") }
            ShortcutInput(
                value, { value = it; changes.add(it) }, defaultValue = "F2",
                isConflict = { it == "Ctrl+C" }, conflictText = "Already used"
            )
        }
        onNodeWithText("恢复默认").assertIsNotEnabled()
        onNodeWithText("F2").performClick()
        onNode(isFocused()).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.C) } }
        onNodeWithText("Already used").assertIsDisplayed()
        onNode(isFocused()).performKeyInput { pressKey(Key.F3) }
        onNodeWithText("Already used").assertDoesNotExist()
        onNodeWithText("F3").assertIsDisplayed()
        onNodeWithContentDescription("清除内容").performClick()
        onNodeWithText("点击录制快捷键").assertIsDisplayed()
        onNodeWithText("恢复默认").performClick()
        onNodeWithText("F2").assertIsDisplayed()
        runOnIdle { assertEquals(listOf("F3", "", "F2"), changes) }
    }

    @Test
    fun readOnlyAndDisabledInputsCannotRecordOrClear() = runComposeUiTest {
        setContent {
            Column {
                ShortcutInput("F1", { error("read only") }, readOnly = true)
                ShortcutInput("F2", { error("disabled") }, enabled = false, showClearButton = false)
            }
        }
        onNodeWithText("F1").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("F2").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithContentDescription("清除内容").assertIsNotEnabled()
        onNodeWithText("请按下快捷键").assertDoesNotExist()
    }
}
