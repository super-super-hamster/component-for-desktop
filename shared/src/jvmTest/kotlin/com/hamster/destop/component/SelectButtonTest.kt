package com.hamster.destop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.parameter.PopupConfig
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SelectButtonTest {
    @Test
    fun keyboardSelectionSkipsDisabledRowsAndUsesLatestSelection() = runComposeUiTest {
        var selected by mutableStateOf(emptySet<String>())
        setContent {
            SelectButton(
                options = listOf("A", "B", "C"),
                selectedOptions = selected,
                onSelectionChange = { selected = it },
                optionEnabled = { it != "B" }
            ) { Text("Open") }
        }
        onNodeWithText("Open").performClick()
        onNodeWithText("A").performKeyInput { pressKey(Key.DirectionUp); pressKey(Key.Enter) }
        onNodeWithText("C").assertIsOn().performKeyInput { pressKey(Key.DirectionUp); pressKey(Key.Spacebar) }
        onNodeWithText("A").assertIsOn()
        runOnIdle { assertEquals(setOf("A", "C"), selected) }
        onNodeWithText("C").performClick()
        runOnIdle { assertEquals(setOf("A"), selected) }
    }

    @Test
    fun positionOnlyConfigKeepsDefaultButtonPanelSize() = runComposeUiTest {
        setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                SelectButton(
                    options = listOf("A", "B"),
                    selectedOption = null,
                    onSelectionChange = {},
                    popupConfig = PopupConfig(
                        direction = PopupDirection.Top,
                        horizontalOffset = 10.dp, verticalOffset = -5.dp
                    )
                ) { Text("Open") }
            }
        }
        onNodeWithText("Open").performClick()
        val button = onNodeWithText("Open").fetchSemanticsNode().boundsInWindow
        val panel = onNode(hasScrollAction()).fetchSemanticsNode().boundsInWindow
        with(density) {
            assertEquals(200.dp.toPx(), panel.width, 1f)
            assertEquals(button.center.x + 10.dp.toPx(), panel.center.x, 1f)
            assertEquals(button.top - 11.dp.toPx(), panel.bottom, 1f)
        }
    }

    @Test
    fun shadowFadesInWithPanel() = runComposeUiTest {
        setContent {
            Box(
                Modifier.fillMaxSize().background(Color.White).testTag("page"),
                contentAlignment = Alignment.Center
            ) {
                SelectButton(
                    options = listOf("A", "B"),
                    selectedOption = null,
                    onSelectionChange = {}
                ) { Text("Open") }
            }
        }
        mainClock.autoAdvance = false
        onNodeWithText("Open").performClick()
        fun shadowAtBottom(): Float {
            val bounds = onNode(hasScrollAction()).fetchSemanticsNode().boundsInWindow
            val pixels = onNodeWithTag("page").captureToImage().toPixelMap()
            return 1f - pixels[bounds.center.x.toInt(), bounds.bottom.toInt() + 2].red
        }
        mainClock.advanceTimeBy(112)
        val during = shadowAtBottom()
        mainClock.advanceTimeBy(160)
        val after = shadowAtBottom()
        assertTrue(during > 0f && during < after, "Shadow during opening: $during, after: $after")
    }

    // 检查文字以外的右侧区域，避免只验证语义状态而漏掉图标绘制失败。
    private fun SemanticsNodeInteraction.hasCheckMark(): Boolean {
        val pixels = captureToImage().toPixelMap()
        return (pixels.width * 3 / 4 until pixels.width).any { x ->
            (0 until pixels.height).any { y -> pixels[x, y].red < 0.5f && pixels[x, y].alpha > 0.5f }
        }
    }

    @Test
    fun singleSelectionClosesAndKeepsTheSelectedOption() = runComposeUiTest {
        setContent {
            var selected by remember { mutableStateOf<String?>(null) }
            SelectButton(
                options = listOf("Kotlin", "Java"),
                selectedOption = selected,
                onSelectionChange = { selected = it }
            ) { Text("Selected: $selected") }
        }
        onNodeWithText("Selected: null").performClick()
        onNodeWithText("Java").performClick()
        onNodeWithText("Kotlin").assertDoesNotExist()
        onNodeWithText("Selected: Java").performClick()
        onNodeWithText("Java").assertIsSelected()
    }

    private data class Entry(val id: Int, val label: String)

    @Test
    fun multipleSelectionMatchesKeysAndStaysOpen() = runComposeUiTest {
        var selected by mutableStateOf(setOf(Entry(1, "old")))
        setContent {
            SelectButton(
                options = listOf(Entry(1, "new"), Entry(2, "other"), Entry(3, "disabled")),
                selectedOptions = selected,
                onSelectionChange = { selected = it },
                optionKey = { it.id },
                optionEnabled = { it.id != 3 },
                optionContent = { Text(it.label) }
            ) { Text("Choose") }
        }
        onNodeWithText("Choose").performClick()
        onNodeWithText("disabled").assertIsNotEnabled()
        onNodeWithText("new").assertIsOn().performClick()
        onNodeWithText("new").assertIsOff()
        onNodeWithText("other").performClick()
        onNodeWithText("other").assertIsOn()
        runOnIdle { assertEquals(setOf(Entry(2, "other")), selected) }
        assertFalse(onNodeWithText("new").hasCheckMark())
        assertTrue(onNodeWithText("other").hasCheckMark())
    }

    @Test
    fun triggerAndEscapeDismissThePanel() = runComposeUiTest {
        setContent {
            SelectButton(
                options = listOf("A", "B"),
                selectedOption = "A",
                onSelectionChange = {}
            ) { Text("Open") }
        }
        onNodeWithText("Open").performMouseInput { click() }
        onNodeWithText("A").assertExists()
        onNodeWithText("Open").performMouseInput { click() }
        onNodeWithText("A").assertDoesNotExist()
        onNodeWithText("Open").performClick()
        onNodeWithText("B").performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("B").assertDoesNotExist()
    }

    @Test
    fun longListScrollsAndOutsideClickDismisses() = runComposeUiTest {
        setContent {
            Box(Modifier.fillMaxSize().testTag("page")) {
                SelectButton(
                    options = (1..50).toList(),
                    selectedOption = 1,
                    onSelectionChange = {},
                    closeOnSelect = false
                ) { Text("Open") }
            }
        }
        onNodeWithText("Open").performClick()
        onNode(hasScrollAction()).performScrollToIndex(49)
        onNodeWithText("50").performClick()
        onNodeWithText("50").assertExists()
        onNodeWithTag("page").performMouseInput { click(bottomRight) }
        onNodeWithText("50").assertDoesNotExist()
    }

    @Test
    fun multipleSelectionCanCloseAfterClick() = runComposeUiTest {
        setContent {
            var selected by remember { mutableStateOf(emptySet<Int>()) }
            SelectButton(
                options = listOf(1, 2),
                selectedOptions = selected,
                onSelectionChange = { selected = it },
                optionLabel = { "Option $it" },
                closeOnSelect = true
            ) { Text("Count: ${selected.size}") }
        }
        onNodeWithText("Count: 0").performClick()
        onNodeWithText("Option 1").performClick()
        onNodeWithText("Option 2").assertDoesNotExist()
        onNodeWithText("Count: 1").assertExists()
    }
}
