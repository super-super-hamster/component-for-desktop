package com.hamster.destop.component

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.interaction.SliderValue
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class SliderTest {
    private val tag = Modifier.testTag("slider")

    @Test
    fun partialLastStepAndDecimalValuesReachBothEndpoints() {
        val scale = SliderValue(0f..10f, 3f)
        assertEquals(3, scale.steps)
        assertEquals(9f, scale.snap(9.4f))
        assertEquals(10f, scale.snap(9.5f))
        assertEquals(10f, scale.move(9f, true))
        assertEquals(9f, scale.move(10f, false))
        val decimals = SliderValue(-0.3f..0.7f, 0.1f)
        assertEquals(9, decimals.steps)
        assertEquals(0f, decimals.snap(0f))
        assertEquals(0.4f, decimals.snap(0.35f))
        var value = -0.3f
        repeat(10) { value = decimals.move(value, true) }
        assertEquals(0.7f, value)
        repeat(10) { value = decimals.move(value, false) }
        assertEquals(-0.3f, value)
        assertEquals(0.75f, SliderValue(0f..1f, 0f).snap(0.75f))
        assertEquals(1f, SliderValue(0f..1f, 2f).snap(0.6f))
        assertFailsWith<IllegalArgumentException> { SliderValue(1f..1f, 1f) }
        assertFailsWith<IllegalArgumentException> { SliderValue(0f..1f, -1f) }
    }

    @Test
    fun dragIsContinuousAndReleaseSnapsOnlyOnce() = runComposeUiTest {
        var value by mutableStateOf(30f)
        val changes = mutableListOf<Float>()
        val finished = mutableListOf<Float>()
        setContent {
            Slider(value, { value = it; changes.add(it) }, tag,
                size = DpSize(200.dp, 32.dp), valueRange = 0f..100f, step = 10f,
                onValueChangeFinished = { finished.add(it) })
        }
        val node = onNodeWithTag("slider")
        node.performMouseInput {
            moveTo(Offset(60f, centerY))
            press()
            moveTo(Offset(93f, centerY))
            moveTo(Offset(134f, centerY))
        }
        runOnIdle {
            assertTrue(changes.any { it == 46.5f })
            assertEquals(67f, value, 0.001f)
            assertTrue(finished.isEmpty())
        }
        node.performMouseInput { release() }
        runOnIdle {
            assertEquals(70f, value)
            assertEquals(70f, changes.last())
            assertEquals(listOf(70f), finished)
            assertEquals(3, changes.size)
        }
        node.performMouseInput { click(Offset(27f, centerY)) }
        runOnIdle {
            assertEquals(listOf(70f, 10f), finished)
            assertEquals(4, changes.size)
        }
    }

    @Test
    fun dotsAppearOnlyInEmptyTrackAndCanBeHidden() = runComposeUiTest {
        var value by mutableStateOf(0.4f)
        var dots by mutableStateOf(true)
        var step by mutableStateOf(0.2f)
        setContent {
            Slider(value, { value = it }, tag, size = DpSize(200.dp, 32.dp),
                shape = RectangleShape, fillColor = Color.Blue, trackColor = Color.White,
                showIndicator = false, step = step, showStepDots = dots, stepDotColor = Color.Red)
        }
        val node = onNodeWithTag("slider")
        node.performMouseInput { enter(center) }
        fun colorAt(x: Int) = node.captureToImage().toPixelMap()[x, 16]
        assertEquals(Color.Blue, colorAt(40))
        assertEquals(Color.Blue, colorAt(72))
        assertEquals(Color.White, colorAt(80))
        assertEquals(Color.Red, colorAt(120))
        runOnIdle { value = 0.595f }
        assertEquals(Color.Blue, colorAt(118))
        assertEquals(Color.White, colorAt(120))
        assertEquals(Color.Red, colorAt(160))
        runOnIdle { value = 0.7f }
        assertEquals(Color.Blue, colorAt(120))
        assertEquals(Color.Red, colorAt(160))
        runOnIdle { dots = false }
        assertEquals(Color.White, colorAt(160))
        runOnIdle { dots = true; step = 0f }
        assertEquals(Color.White, colorAt(160))
        runOnIdle { value = -2f }
        assertEquals(Color.White, colorAt(1))
        runOnIdle { value = 2f }
        assertEquals(Color.Blue, colorAt(199))
        runOnIdle { assertEquals(2f, value) }
    }

    @Test
    fun hoverIndicatorGrowsAndTooltipFollowsWhileDraggingOutside() = runComposeUiTest {
        var value by mutableStateOf(0.5f)
        setContent {
            Slider(value, { value = it }, tag, size = DpSize(200.dp, 32.dp),
                fillColor = Color.Blue, trackColor = Color.Gray, indicatorColor = Color.Red,
                showTooltip = true, valueFormatter = { "value $it" })
        }
        val node = onNodeWithTag("slider")
        fun barHeight(): Int {
            val p = node.captureToImage().toPixelMap()
            return (0 until p.height).count { y -> (0 until p.width).any { x -> p[x, y] == Color.Red } }
        }
        assertEquals(0, barHeight())
        node.performMouseInput { enter(center) }
        val hintX = onNodeWithText("value 0.5").fetchSemanticsNode().boundsInWindow.center.x
        val small = barHeight()
        assertTrue(small in 9..12, "Indicator height: $small")
        node.performMouseInput { press(); moveTo(Offset(150f, centerY)) }
        assertTrue(barHeight() > small)
        runOnIdle { assertEquals(0.75f, value) }
        val movedX = onNodeWithText("value 0.75").fetchSemanticsNode().boundsInWindow.center.x
        assertEquals(50f, movedX - hintX, 2f)
        node.performMouseInput { moveTo(Offset(250f, centerY)) }
        onNodeWithText("value 1.0").assertExists()
        node.performMouseInput { release() }
        runOnIdle { assertEquals(1f, value) }
        onNodeWithText("value 1.0").assertDoesNotExist()
    }

    @Test
    fun releaseAnimatesWithoutExtraValuesAndNewDragInterruptsIt() = runComposeUiTest {
        var value by mutableStateOf(0.25f)
        val changes = mutableListOf<Float>()
        setContent {
            Slider(value, { value = it; changes.add(it) }, tag,
                size = DpSize(200.dp, 32.dp), step = 0.5f, showIndicator = false,
                fillShape = RectangleShape, fillColor = Color.Blue, trackColor = Color.White)
        }
        val node = onNodeWithTag("slider")
        fun filledWidth(): Int {
            val pixels = node.captureToImage().toPixelMap()
            return (0 until pixels.width).count { x -> pixels[x, 16] == Color.Blue }
        }
        assertEquals(50, filledWidth())
        node.performMouseInput {
            moveTo(Offset(50f, centerY))
            press()
            moveTo(Offset(142f, centerY))
        }
        assertEquals(142, filledWidth())
        mainClock.autoAdvance = false
        node.performMouseInput { release() }
        mainClock.advanceTimeBy(96)
        val mid = filledWidth()
        assertTrue(mid in 101..141, "Expected an intermediate width, got $mid")
        runOnIdle { assertEquals(listOf(0.71f, 0.5f), changes) }
        node.performMouseInput {
            moveTo(Offset(mid.toFloat(), centerY))
            press()
            moveTo(Offset(60f, centerY))
        }
        mainClock.advanceTimeBy(240)
        assertEquals(60, filledWidth())
        node.performMouseInput { release() }
        mainClock.advanceTimeBy(240)
        assertEquals(100, filledWidth())
        runOnIdle { assertEquals(listOf(0.71f, 0.5f, 0.3f, 0.5f), changes) }
    }

    @Test
    fun indicatorAtZeroAndVerySmallFillAreClippedToTheTrack() = runComposeUiTest {
        var value by mutableStateOf(0f)
        setContent {
            Slider(value, { value = it }, tag, indicatorColor = Color.Red,
                trackColor = Color.White, fillColor = Color.Blue, showTooltip = true)
        }
        val node = onNodeWithTag("slider")
        node.performMouseInput { enter(center) }
        onNodeWithText("0.0").assertExists()
        val pixels = node.captureToImage().toPixelMap()
        assertEquals(Color.Red, pixels[7, 16])
        assertEquals(Color.White, pixels[1, 16])
        runOnIdle { value = 0.005f }
        onNodeWithText("0.005").assertExists()
        assertEquals(Color.White, node.captureToImage().toPixelMap()[3, 16])
        runOnIdle { value = 1f }
        assertEquals(Color.Blue, node.captureToImage().toPixelMap()[239, 16])
    }

    @Test
    fun keyboardAccessibilityAndReadOnly() = runComposeUiTest {
        var value by mutableStateOf(6f)
        var locked by mutableStateOf(false)
        val finished = mutableListOf<Float>()
        setContent {
            Slider(value, { value = it }, tag, valueRange = 0f..10f, step = 3f,
                readOnly = locked, onValueChangeFinished = { finished.add(it) })
        }
        val node = onNodeWithTag("slider")
        node.requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
        node.performKeyInput { pressKey(Key.MoveEnd) }
        node.performKeyInput { pressKey(Key.DirectionLeft) }
        node.performKeyInput { pressKey(Key.MoveHome) }
        node.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(5f)) }
        runOnIdle {
            assertEquals(listOf(9f, 10f, 9f, 0f, 6f), finished)
            locked = true
        }
        node.assertIsNotEnabled().performMouseInput { click(Offset(1f, centerY)) }
        runOnIdle { assertEquals(6f, value); assertEquals(5, finished.size) }
    }
}
