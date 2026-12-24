package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ProgressTest {
    @Test
    fun linearClampsBothValuesAndHidesBufferBehindProgress() = runComposeUiTest {
        var value by mutableFloatStateOf(-10f)
        var buffer by mutableStateOf<Float?>(25f)
        setContent {
            LinearProgress(
                value, Modifier.testTag("bar"), size = DpSize(200.dp, 12.dp),
                valueRange = -50f..50f, shape = RectangleShape, animated = false,
                bufferProgress = buffer, bufferColor = Color.Red,
                trackColor = Color.White, fillColor = Color.Blue
            )
        }
        val bar = onNodeWithTag("bar")
        bar.assertRangeInfoEquals(ProgressBarRangeInfo(-10f, -50f..50f))
        var pixels = bar.captureToImage().toPixelMap()
        assertEquals(Color.Blue, pixels[79, 6])
        assertEquals(Color.Red, pixels[80, 6])
        assertEquals(Color.Red, pixels[149, 6])
        assertEquals(Color.White, pixels[150, 6])
        runOnIdle { buffer = -25f }
        pixels = bar.captureToImage().toPixelMap()
        assertEquals(Color.Blue, pixels[40, 6])
        assertEquals(Color.White, pixels[80, 6])
        runOnIdle { value = -100f; buffer = 100f }
        bar.assertRangeInfoEquals(ProgressBarRangeInfo(-50f, -50f..50f))
        pixels = bar.captureToImage().toPixelMap()
        assertEquals(Color.Red, pixels[0, 6])
        assertEquals(Color.Red, pixels[199, 6])
        runOnIdle { buffer = null }
        assertEquals(Color.White, bar.captureToImage().toPixelMap()[0, 6])
        runOnIdle { value = 100f }
        bar.assertRangeInfoEquals(ProgressBarRangeInfo(50f, -50f..50f))
        assertEquals(Color.Blue, bar.captureToImage().toPixelMap()[199, 6])
    }

    @Test
    fun circleRespectsDirectionStartAngleBufferAndCenterSlot() = runComposeUiTest {
        var clockwise by mutableStateOf(true)
        var start by mutableFloatStateOf(-90f)
        var value by mutableFloatStateOf(0.25f)
        setContent {
            CircularProgress(
                value, Modifier.testTag("ring"), size = 100.dp, strokeWidth = 10.dp,
                strokeCap = StrokeCap.Butt, startAngle = start, clockwise = clockwise,
                bufferProgress = 0.5f, bufferColor = Color.Red,
                trackColor = Color.White, fillColor = Color.Blue
            ) { Box(Modifier.size(8.dp).testTag("center")) }
        }
        val ring = onNodeWithTag("ring")
        val center = onNodeWithTag("center").fetchSemanticsNode().boundsInRoot.center
        assertEquals(ring.fetchSemanticsNode().boundsInRoot.center, center)
        var pixels = ring.captureToImage().toPixelMap()
        assertEquals(Color.Blue, pixels[82, 18])
        assertEquals(Color.Red, pixels[82, 82])
        assertEquals(Color.White, pixels[18, 18])
        runOnIdle { clockwise = false }
        pixels = ring.captureToImage().toPixelMap()
        assertEquals(Color.Blue, pixels[18, 18])
        assertEquals(Color.Red, pixels[18, 82])
        assertEquals(Color.White, pixels[82, 18])
        runOnIdle { start = 0f }
        assertEquals(Color.Blue, ring.captureToImage().toPixelMap()[82, 18])
        runOnIdle { value = 1f }
        pixels = ring.captureToImage().toPixelMap()
        for (y in 48..52) assertEquals(Color.Blue, pixels[95, y])
        runOnIdle { value = 0f }
        assertEquals(Color.Red, ring.captureToImage().toPixelMap()[82, 18])
    }

    @Test
    fun indeterminateKeepsMovingWithoutBufferAndSwitchesToProgress() = runComposeUiTest {
        mainClock.autoAdvance = false
        var progress by mutableStateOf<Float?>(null)
        setContent {
            Column {
                LinearProgress(
                    progress, Modifier.testTag("bar"), bufferProgress = 0.9f, animated = false,
                    fillColor = Color.Blue, bufferColor = Color.Red, trackColor = Color.White
                )
                CircularProgress(
                    progress, Modifier.testTag("ring"), bufferProgress = 0.9f,
                    fillColor = Color.Blue, bufferColor = Color.Red, trackColor = Color.White
                )
            }
        }
        val bar = onNodeWithTag("bar")
        val ring = onNodeWithTag("ring")
        bar.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        ring.assertRangeInfoEquals(ProgressBarRangeInfo.Indeterminate)
        fun coloredPixels(node: SemanticsNodeInteraction, color: Color): Int {
            val pixels = node.captureToImage().toPixelMap()
            return (0 until pixels.height).sumOf { y ->
                (0 until pixels.width).count { x -> pixels[x, y] == color }
            }
        }
        mainClock.advanceTimeBy(160)
        val shortBar = coloredPixels(bar, Color.Blue)
        val shortArc = coloredPixels(ring, Color.Blue)
        assertTrue(shortBar > 0 && shortArc > 0)
        mainClock.advanceTimeBy(576)
        assertTrue(coloredPixels(bar, Color.Blue) > shortBar)
        assertTrue(coloredPixels(ring, Color.Blue) > shortArc)
        assertEquals(0, coloredPixels(bar, Color.Red))
        assertEquals(0, coloredPixels(ring, Color.Red))
        runOnIdle { progress = 0.5f }
        mainClock.advanceTimeBy(320)
        for (node in listOf(bar, ring)) {
            node.assertRangeInfoEquals(ProgressBarRangeInfo(0.5f, 0f..1f))
            assertTrue(coloredPixels(node, Color.Red) > 0)
        }
        assertEquals(Color.Blue, bar.captureToImage().toPixelMap()[100, 6])
        assertEquals(Color.Red, ring.captureToImage().toPixelMap()[3, 32])
    }

    @Test
    fun determinateAnimatesFromCurrentPositionAndCanUpdateInstantly() = runComposeUiTest {
        mainClock.autoAdvance = false
        var value by mutableFloatStateOf(0.2f)
        var animated by mutableStateOf(true)
        setContent {
            LinearProgress(
                value, Modifier.testTag("bar"), size = DpSize(100.dp, 12.dp),
                shape = RectangleShape, fillColor = Color.Blue, trackColor = Color.White,
                animated = animated
            )
        }
        fun width(): Int {
            val pixels = onNodeWithTag("bar").captureToImage().toPixelMap()
            return (0 until pixels.width).count { pixels[it, 6] == Color.Blue }
        }
        assertEquals(20, width())
        runOnIdle { value = 1f }
        mainClock.advanceTimeBy(96)
        val mid = width()
        assertTrue(mid in 21..99)
        runOnIdle { value = 0f }
        mainClock.advanceTimeBy(96)
        assertTrue(width() in 1 until mid)
        mainClock.advanceTimeBy(240)
        assertEquals(0, width())
        runOnIdle { animated = false; value = 0.7f }
        mainClock.advanceTimeByFrame()
        assertEquals(70, width())
    }
}
