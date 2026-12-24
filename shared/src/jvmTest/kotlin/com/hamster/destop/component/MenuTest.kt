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
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.gray4Light
import com.hamster.destop.component.parameter.gray5Light
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class MenuTest {
    @Test
    fun reservesRoomForBackAndFirstChildNearTheWindowEdge() = runComposeUiTest {
        setContent {
            Menu(
                listOf(MenuItem("More", children = listOf(MenuItem("Action") {}))),
                Modifier.fillMaxSize().testTag("zone")
            ) {}
        }
        val bottomGap = with(density) { 58.dp.toPx() }
        onNodeWithTag("zone").performMouseInput { rightClick(Offset(20f, height - bottomGap)) }
        val list = onNode(hasScrollAction())
        val bottom = list.fetchSemanticsNode().boundsInWindow.bottom
        onNodeWithText("More").performClick()
        onNodeWithText("返回").assertIsDisplayed()
        onNodeWithText("Action").assertIsDisplayed()
        assertEquals(bottom, list.fetchSemanticsNode().boundsInWindow.bottom, 1f)
    }

    @Test
    fun submenuAnimatesInPlaceAndIgnoresOutgoingActions() = runComposeUiTest {
        setContent {
            Menu(listOf(
                MenuItem("More", children = List(4) { MenuItem("Action $it") {} }),
                MenuItem("Old") { error("outgoing item executed") }
            )) { Text("Target") }
        }
        onNodeWithText("Target").performMouseInput { rightClick() }
        val original = onNodeWithText("More").fetchSemanticsNode().boundsInWindow
        mainClock.autoAdvance = false
        onNodeWithText("More").performClick()
        mainClock.advanceTimeBy(80)
        onNodeWithText("Old").performClick()
        val entering = onNodeWithText("返回").fetchSemanticsNode().boundsInWindow
        assertTrue(entering.left > original.left)
        mainClock.advanceTimeBy(300)
        onNodeWithText("Old").assertDoesNotExist()
        val back = onNodeWithText("返回")
        assertEquals(original.left, back.fetchSemanticsNode().boundsInWindow.left, 1f)
        back.performClick()
        mainClock.advanceTimeBy(80)
        assertTrue(back.fetchSemanticsNode().boundsInWindow.left > original.left)
        mainClock.advanceTimeBy(300)
        assertEquals(original, onNodeWithText("More").fetchSemanticsNode().boundsInWindow)
    }

    @Test
    fun submenusReplaceContentUntilAnActionClosesTheWholeMenu() = runComposeUiTest {
        var calls = 0
        setContent {
            Menu(listOf(
                MenuItem("Folder", children = listOf(
                    MenuItem("Nested", children = listOf(
                        MenuItem("Run", shortcut = "Ctrl+R") { calls++ }
                    )),
                    MenuItem("Unavailable", enabled = false) { error("disabled") }
                )),
                MenuItem("Empty", children = emptyList()),
                MenuItem("Blocked", enabled = false, children = listOf(MenuItem("Hidden") {}))
            )) { Text("Open") }
        }
        val open = onNodeWithText("Open")
        val folder = onNodeWithText("Folder")
        open.performMouseInput { rightClick() }
        onNodeWithText("Empty").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("Blocked").assertIsNotEnabled()
        onAllNodesWithContentDescription("子菜单").assertCountEquals(3)
        folder.performMouseInput { moveTo(center) }
        onNodeWithText("Nested").assertDoesNotExist()
        folder.performMouseInput { click() }
        folder.assertDoesNotExist()
        onNodeWithText("Unavailable").assertIsNotEnabled()
        onNodeWithText("Nested").performMouseInput { click() }
        onAllNodes(isPopup()).assertCountEquals(1)
        onNodeWithText("Ctrl+R").assertIsDisplayed()
        onNodeWithText("返回").performMouseInput { click() }
        onNodeWithText("Run").assertDoesNotExist()
        onNodeWithText("Nested").performClick()
        onNodeWithText("Run").performMouseInput { click() }
        onNode(isPopup()).assertDoesNotExist()
        runOnIdle { assertEquals(1, calls) }
        open.performMouseInput { rightClick() }
        folder.assertIsDisplayed()
        onNodeWithText("返回").assertDoesNotExist()
    }

    @Test
    fun keyboardEntersFirstEnabledItemAndReturnsOneLevelAtATime() = runComposeUiTest {
        var calls = 0
        setContent {
            Menu(listOf(
                MenuItem("First") { error("lost highlight") },
                MenuItem("Folder", children = listOf(
                    MenuItem("Disabled", enabled = false) { error("disabled") },
                    MenuItem("Inner", children = listOf(MenuItem("Action") { calls++ }))
                ))
            )) { Text("Target") }
        }
        onNodeWithText("Target").performMouseInput { rightClick() }
        val list = onNode(hasScrollAction())
        list.performKeyInput { pressKey(Key.MoveEnd); pressKey(Key.DirectionRight) }
        onNodeWithText("Inner").assertIsDisplayed()
        list.performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithText("Action").assertIsDisplayed()
        list.performKeyInput { pressKey(Key.DirectionLeft) }
        onNodeWithText("Inner").assertIsDisplayed()
        list.performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("Folder").assertIsDisplayed()
        list.performKeyInput { pressKey(Key.Enter); pressKey(Key.DirectionRight); pressKey(Key.Enter) }
        list.assertDoesNotExist()
        runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun pinnedBackRestoresScrollAndOutsideDismissResetsToRoot() = runComposeUiTest {
        setContent {
            val branch = MenuItem("Branch", children = List(30) { MenuItem("Child $it") {} })
            val root = List(30) { if (it == 18) branch else MenuItem("Root $it") {} }
            Menu(root, Modifier.fillMaxSize().testTag("zone"), popupConfig = PopupConfig(size = PopupSize(200.dp, 165.dp))) {}
        }
        val zone = onNodeWithTag("zone")
        zone.performMouseInput { rightClick(Offset(20f, 20f)) }
        val list = onNode(hasScrollAction())
        list.performScrollToIndex(17)
        val branch = onNodeWithText("Branch")
        val before = branch.fetchSemanticsNode().boundsInWindow
        branch.performMouseInput { click() }
        val back = onNodeWithText("返回")
        val top = back.fetchSemanticsNode().boundsInWindow
        list.performScrollToIndex(29)
        onNodeWithText("Child 29").assertIsDisplayed()
        assertEquals(top, back.fetchSemanticsNode().boundsInWindow)
        back.performClick()
        assertEquals(before, branch.fetchSemanticsNode().boundsInWindow)
        list.performKeyInput { pressKey(Key.DirectionRight) }
        back.assertIsDisplayed()
        zone.performMouseInput { click(bottomRight) }
        list.assertDoesNotExist()
        zone.performMouseInput { rightClick() }
        onNodeWithText("Root 0").assertIsDisplayed()
        back.assertDoesNotExist()
    }

    @Test
    fun menuPositionIsStableWhenSubmenuIsTaller() = runComposeUiTest {
        setContent {
            Menu(
                listOf(MenuItem("More", children = List(30) { MenuItem("Item $it") {} })),
                Modifier.fillMaxSize().testTag("zone")
            ) {}
        }
        onNodeWithTag("zone").performMouseInput { rightClick(Offset(100f, height - 180f)) }
        val list = onNode(hasScrollAction())
        val root = list.fetchSemanticsNode().boundsInWindow
        onNodeWithText("More").performClick()
        val body = list.fetchSemanticsNode().boundsInWindow
        val back = onNodeWithText("返回").fetchSemanticsNode().boundsInWindow
        assertEquals(root.top + with(density) { 6.dp.toPx() }, back.top, 1f)
        assertEquals(root.left, body.left, 1f)
        list.performScrollToIndex(29)
        onNodeWithText("Item 29").assertIsDisplayed()
    }

    @Test
    fun shortcutStaysRightAlignedAndDarkensOnHoverWhileTitleEllipsizes() = runComposeUiTest {
        val title = "Save a copy of the current document under another name"
        var picked = false
        setContent {
            Menu(listOf(
                MenuItem(title, ColorPainter(Color.Black), "Ctrl+Shift+S") { picked = true },
                MenuItem("Remove", shortcut = "Delete", destructive = true) {}
            )) { Text("Target") }
        }
        onNodeWithText("Target").performMouseInput { rightClick() }
        onNode(hasScrollAction()).assertWidthIsEqualTo(220.dp)
        val shortcut = onNodeWithText("Ctrl+Shift+S", useUnmergedTree = true)
        val delete = onNode(hasText("Delete") and hasAnySibling(hasText("Remove")), useUnmergedTree = true)
        val bounds = shortcut.fetchSemanticsNode().boundsInWindow
        assertEquals(bounds.right, delete.fetchSemanticsNode().boundsInWindow.right, 1f)
        val layouts = mutableListOf<TextLayoutResult>()
        onNodeWithText(title, useUnmergedTree = true).performSemanticsAction(SemanticsActions.GetTextLayoutResult) {
            assertTrue(it(layouts))
        }
        assertTrue(layouts.single().isLineEllipsized(0))
        fun background(): Color {
            val pixels = shortcut.captureToImage().toPixelMap()
            return pixels[6, 2]
        }
        assertEquals(gray5Light, background())
        shortcut.performMouseInput { moveTo(center) }
        assertEquals(gray4Light, background())
        shortcut.performMouseInput { click() }
        runOnIdle { assertTrue(picked) }
    }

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
