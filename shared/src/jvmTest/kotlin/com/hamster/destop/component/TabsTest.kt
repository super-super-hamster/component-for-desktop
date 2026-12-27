package com.hamster.destop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class TabsTest {
    private val tabRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab)

    @Test
    fun equalTabsFillTheRequestedWidthAndOnlyReportChanges() = runComposeUiTest {
        val changes = mutableListOf<Int>()
        var selected by mutableIntStateOf(0)
        var enabled by mutableStateOf(true)
        setContent {
            Tabs(selected, { selected = it; changes.add(it) }, Modifier.width(308.dp), enabled = enabled) {
                tab { Text("One") }
                tab(enabled = false) { Text("Two") }
                tab { Text("Three") }
            }
        }
        onAllNodes(tabRole).assertCountEquals(3)
        val first = onNodeWithText("One")
        first.assertWidthIsEqualTo(100.dp).assertIsSelected().performClick()
        onNodeWithText("Two").assertIsNotEnabled().performMouseInput { click() }
        val third = onNodeWithText("Three")
        third.assertWidthIsEqualTo(100.dp).performMouseInput { click() }
        third.assertIsSelected()
        runOnIdle { enabled = false }
        first.assertIsNotEnabled().performMouseInput { click() }
        runOnIdle { assertEquals(listOf(2), changes) }
    }

    @Test
    fun wrappingAndAdaptiveWidthsFollowChangingSlotContent() = runComposeUiTest {
        var wide by mutableStateOf(true)
        var equal by mutableStateOf(true)
        setContent {
            Tabs(0, {}, Modifier.testTag("tabs"), height = 48.dp, equalWidth = equal) {
                tab { Box(Modifier.size(20.dp)) }
                tab { Box(Modifier.size(if (wide) 80.dp else 30.dp, 20.dp)) }
            }
        }
        val bar = onNodeWithTag("tabs")
        bar.assertWidthIsEqualTo(232.dp).assertHeightIsEqualTo(48.dp)
        onAllNodes(tabRole)[0].assertWidthIsEqualTo(112.dp)
        runOnIdle { wide = false }
        bar.assertWidthIsEqualTo(132.dp)
        runOnIdle { equal = false }
        bar.assertWidthIsEqualTo(122.dp)
        onAllNodes(tabRole)[0].assertWidthIsEqualTo(52.dp)
        onAllNodes(tabRole)[1].assertWidthIsEqualTo(62.dp)
    }

    @Test
    fun keyboardSkipsDisabledTabsAndScrollsToExternalSelection() = runComposeUiTest {
        var selected by mutableIntStateOf(0)
        setContent {
            Tabs(selected, { selected = it }, Modifier.width(150.dp)) {
                repeat(8) { index -> tab(enabled = index != 1) { Text("Tab $index") } }
            }
        }
        onNodeWithText("Tab 0").requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
        onNodeWithText("Tab 2").assertIsSelected().assertIsFocused().performKeyInput { pressKey(Key.MoveEnd) }
        onNodeWithText("Tab 7").assertIsSelected().assertIsDisplayed().performKeyInput { pressKey(Key.MoveHome) }
        onNodeWithText("Tab 0").assertIsSelected().assertIsDisplayed()
        runOnIdle { selected = 6 }
        onNodeWithText("Tab 6").assertIsSelected().assertIsDisplayed()
    }

    @Test
    fun rightToLeftKeyboardUsesVisualDirection() = runComposeUiTest {
        var selected by mutableIntStateOf(0)
        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Tabs(selected, { selected = it }) {
                    tab { Text("First") }
                    tab { Text("Second") }
                }
            }
        }
        onNodeWithText("First").requestFocus().performKeyInput { pressKey(Key.DirectionLeft) }
        onNodeWithText("Second").assertIsSelected()
    }

    @Test
    fun slotOpacityFollowsSelectionHoverAndDisabledState() = runComposeUiTest {
        setContent {
            Tabs(0, {}, backgroundColor = Color.White, indicatorColor = Color.White, unselectedAlpha = 0.5f) {
                repeat(3) { index ->
                    tab(enabled = index != 2) { Box(Modifier.size(18.dp).background(Color.Black)) }
                }
            }
        }
        val nodes = onAllNodes(tabRole)
        fun brightness(index: Int): Float {
            val pixels = nodes[index].captureToImage().toPixelMap()
            return pixels[pixels.width / 2, pixels.height / 2].red
        }
        assertEquals(0f, brightness(0), 0.02f)
        assertEquals(0.5f, brightness(1), 0.02f)
        assertEquals(0.7f, brightness(2), 0.02f)
        nodes[1].performMouseInput { moveTo(center) }
        assertEquals(0.25f, brightness(1), 0.02f)
        nodes[2].performMouseInput { moveTo(center) }
        assertEquals(0.5f, brightness(1), 0.02f)
    }

    @Test
    fun indicatorSpringsInPositionAndWidthAndCanReverseMidFlight() = runComposeUiTest {
        var selected by mutableIntStateOf(0)
        setContent {
            Tabs(selected, { selected = it }, Modifier.testTag("bar"), shape = RectangleShape,
                backgroundColor = Color.White, indicatorColor = Color.Red, equalWidth = false) {
                tab { Spacer(Modifier.width(20.dp)) }
                tab { Spacer(Modifier.width(60.dp)) }
                tab { Spacer(Modifier.width(40.dp)) }
            }
        }
        val bar = onNodeWithTag("bar")
        fun indicator(): IntRange {
            val pixels = bar.captureToImage().toPixelMap()
            val red = (0 until pixels.width).filter { pixels[it, pixels.height / 2] == Color.Red }
            return red.first()..red.last()
        }
        val start = indicator()
        mainClock.autoAdvance = false
        selected = 1
        mainClock.advanceTimeBy(80)
        val moving = indicator()
        mainClock.advanceTimeBy(144)
        val beyond = indicator()
        mainClock.advanceTimeBy(800)
        val middle = indicator()
        assertTrue(moving.first in (start.first + 1) until middle.first)
        assertTrue(moving.count() in (start.count() + 1) until middle.count())
        assertTrue(beyond.first > middle.first)
        selected = 2
        mainClock.advanceTimeBy(80)
        val forward = indicator()
        selected = 0
        mainClock.advanceTimeByFrame()
        assertTrue(indicator().first >= forward.first)
        mainClock.advanceTimeBy(1000)
        assertEquals(start, indicator())
    }
}
