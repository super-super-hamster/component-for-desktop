package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MenuTest {
    @Test
    fun hoverAndKeyboardShareOneCurrentAction() = runComposeUiTest {
        val picked = mutableListOf<String>()
        setContent {
            Menu(listOf(
                MenuItem("First") { picked.add("First") },
                MenuItem("Second") { picked.add("Second") },
                MenuItem("Third") { picked.add("Third") }
            )) { Text("Target") }
        }
        onNodeWithText("Target").performMouseInput { rightClick() }
        onNodeWithText("Second").performMouseInput { moveTo(center) }
        onNode(hasScrollAction()).performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(listOf("Second"), picked) }
        onNodeWithText("Target").performMouseInput { rightClick() }
        onNodeWithText("Second").performMouseInput { moveTo(center) }
        onNode(hasScrollAction()).performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
        runOnIdle { assertEquals(listOf("Second", "Third"), picked) }
    }

    @Test
    fun keyboardScrollDoesNotSelectTheRowUnderAStationaryMouse() = runComposeUiTest {
        var chosen = -1
        setContent {
            Menu(List(20) { index -> MenuItem("Row $index") { chosen = index } }) { Text("Target") }
        }
        onNodeWithText("Target").performMouseInput { rightClick() }
        onNodeWithText("Row 1").performMouseInput { moveTo(center) }
        val panel = onNode(hasScrollAction())
        panel.performKeyInput { pressKey(Key.MoveEnd) }
        onNodeWithText("Row 19").assertIsDisplayed()
        panel.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(19, chosen) }
    }

    @Test
    fun menuAnimatesAndRejectsAdditionalActionsWhileClosing() = runComposeUiTest {
        var calls = 0
        setContent {
            Menu(listOf(MenuItem("Action") { calls++ })) { Text("Target") }
        }
        mainClock.autoAdvance = false
        onNodeWithText("Target").performMouseInput { rightClick() }
        mainClock.advanceTimeBy(96)
        val panel = onNode(hasScrollAction())
        val during = panel.fetchSemanticsNode().boundsInWindow.width
        mainClock.advanceTimeBy(160)
        val opened = panel.fetchSemanticsNode().boundsInWindow.width
        assertTrue(during < opened)
        onNodeWithText("Action").performClick()
        mainClock.advanceTimeBy(64)
        onNodeWithText("Action").assertExists().performClick()
        mainClock.advanceTimeBy(160)
        panel.assertDoesNotExist()
        runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun rightClickPreservesPrimaryClickAndRespectsDisabledActions() = runComposeUiTest {
        var primary = 0
        var picked = 0
        setContent {
            Menu(listOf(
                MenuItem("Open", shortcut = "Ctrl+O") { picked++ },
                MenuItem("Unavailable", enabled = false) { error("disabled") }
            )) {
                Button(onClick = { primary++ }) { Text("Target") }
            }
        }
        val target = onNodeWithText("Target")
        target.performMouseInput { click() }
        onNodeWithText("Open").assertDoesNotExist()
        target.performMouseInput { rightClick() }
        onNodeWithText("Unavailable").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("Ctrl+O").performMouseInput { click() }
        onNodeWithText("Open").assertDoesNotExist()
        runOnIdle {
            assertEquals(1, primary)
            assertEquals(1, picked)
        }
    }

    @Test
    fun repeatedRightClickRepositionsAndOutsideClickDismisses() = runComposeUiTest {
        setContent {
            Menu(listOf(MenuItem("Action") {}), Modifier.fillMaxSize().testTag("target")) {}
        }
        val target = onNodeWithTag("target")
        val list = onNode(hasScrollAction())
        target.performMouseInput { rightClick(Offset(20f, 20f)) }
        val first = list.fetchSemanticsNode().boundsInWindow
        with(density) {
            assertEquals(220.dp.toPx(), first.width, 1f)
            assertEquals(20f + 4.dp.toPx(), first.left, 1f)
            assertEquals(20f + 4.dp.toPx(), first.top, 1f)
        }
        val anchor = target.fetchSemanticsNode().boundsInWindow
        target.performMouseInput { rightClick(Offset(width - 20f, height - 20f)) }
        val last = list.fetchSemanticsNode().boundsInWindow
        with(density) {
            assertEquals(anchor.right - 20f - 4.dp.toPx(), last.right, 1f)
            assertEquals(anchor.bottom - 20f - 4.dp.toPx(), last.bottom, 1f)
        }
        target.performMouseInput { click(topLeft) }
        onNodeWithText("Action").assertDoesNotExist()
    }

    @Test
    fun shortcutOpensAndNavigationSkipsDisabledItemsAndScrolls() = runComposeUiTest {
        val clicks = mutableListOf<Int>()
        setContent {
            Menu(
                List(15) { i -> MenuItem("Action $i", enabled = i !in listOf(0, 2, 14)) { clicks.add(i) } },
                modifier = Modifier.testTag("target"),
                popupConfig = PopupConfig(size = PopupSize(200.dp, 96.dp))
            ) { Box(Modifier.size(100.dp)) }
        }
        val target = onNodeWithTag("target")
        target.requestFocus().performKeyInput { withKeyDown(Key.ShiftLeft) { pressKey(Key.F10) } }
        val list = onNode(hasScrollAction())
        list.performKeyInput { pressKey(Key.MoveEnd) }
        onNodeWithText("Action 13").assertIsDisplayed()
        list.performKeyInput { pressKey(Key.MoveHome) }
        onNodeWithText("Action 1").assertIsDisplayed()
        list.performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
        list.assertDoesNotExist()
        runOnIdle { assertEquals(listOf(3), clicks) }
        target.performMouseInput { rightClick() }
        list.performKeyInput { pressKey(Key.Escape) }
        list.assertDoesNotExist()
    }

    @Test
    fun onlyRequestedDividersTakeSpaceAndIconColumnsAlign() = runComposeUiTest {
        setContent {
            Menu(listOf(
                MenuItem("First", icon = ColorPainter(Color.Black), dividerBefore = true) {},
                MenuItem("Second") {},
                MenuItem("Third", destructive = true, dividerBefore = true) {}
            )) { Text("Target") }
        }
        onNodeWithText("Target").performMouseInput { rightClick() }
        fun row(text: String) = onNodeWithText(text).fetchSemanticsNode().boundsInWindow
        fun label(text: String) = onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInWindow
        val panel = onNode(hasScrollAction()).fetchSemanticsNode().boundsInWindow
        with(density) {
            assertEquals(6.dp.toPx(), row("First").top - panel.top, 1f)
            assertEquals(0f, row("Second").top - row("First").bottom, 1f)
            assertEquals(9.dp.toPx(), row("Third").top - row("Second").bottom, 1f)
            assertEquals(label("First").left, label("Second").left, 1f)
        }
    }

    @Test
    fun emptyOrDisabledMenuDoesNotOpen() = runComposeUiTest {
        var enabled by mutableStateOf(false)
        var empty by mutableStateOf(false)
        setContent {
            Menu(if (empty) emptyList() else listOf(MenuItem("A") {}), enabled = enabled) { Text("Target") }
        }
        val target = onNodeWithText("Target")
        target.performMouseInput { rightClick() }
        onNode(hasScrollAction()).assertDoesNotExist()
        runOnIdle { enabled = true }
        target.performMouseInput { rightClick() }
        onNodeWithText("A").assertIsDisplayed()
        runOnIdle { empty = true }
        onNode(hasScrollAction()).assertDoesNotExist()
        target.performMouseInput { rightClick() }
        onNode(hasScrollAction()).assertDoesNotExist()
    }
}
