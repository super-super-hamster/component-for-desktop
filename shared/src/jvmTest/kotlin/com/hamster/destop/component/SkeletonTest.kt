package com.hamster.destop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class SkeletonTest {
    @Test
    fun manyParticipantsShareOneClockAndResumeAfterLastOneReturns() = runComposeUiTest {
        mainClock.autoAdvance = false
        lateinit var state: SkeletonState
        var count by mutableIntStateOf(20)
        var compositions = 0
        setContent {
            state = rememberSkeletonState(durationMillis = 1000)
            SideEffect { compositions++ }
            Column {
                repeat(count) {
                    TextSkeleton(state = state)
                }
            }
        }
        mainClock.advanceTimeBy(80)
        val start = state.progress
        val initialCompositions = compositions
        mainClock.advanceTimeBy(160)
        assertTrue(state.isPlaying)
        assertEquals(start + 0.16f, state.progress, 0.001f)
        assertEquals(initialCompositions, compositions)
        runOnIdle { count = 1 }
        mainClock.advanceTimeBy(160)
        assertEquals(start + 0.32f, state.progress, 0.001f)
        runOnIdle { count = 0 }
        mainClock.advanceTimeBy(64)
        assertFalse(state.isPlaying)
        val stopped = state.progress
        mainClock.advanceTimeBy(320)
        assertEquals(stopped, state.progress)
        runOnIdle { count = 2 }
        mainClock.advanceTimeBy(128)
        assertTrue(state.progress > stopped)
        assertTrue(state.progress <= stopped + 0.129f)
        runOnIdle { state.pause(); count = 0 }
        mainClock.advanceTimeBy(64)
        runOnIdle { count = 1 }
        mainClock.advanceTimeBy(64)
        assertFalse(state.isPlaying)
    }

    @Test
    fun sharedHighlightCrossesImageAndTextWhileLocalRepeats() = runComposeUiTest {
        lateinit var state: SkeletonState
        var mode by mutableStateOf(SkeletonSyncMode.Shared)
        var imageVisible by mutableStateOf(true)
        setContent {
            state = rememberSkeletonState(autoPlay = false, initialProgress = 0.5f, syncMode = mode)
            Row {
                if (imageVisible) ImageSkeleton(
                    modifier = Modifier.testTag("image"), state = state, size = DpSize(100.dp, 20.dp),
                    shape = RectangleShape, color = Color.Black, highlightColor = Color.White
                )
                Column {
                    TextSkeleton(
                        modifier = Modifier.testTag("text"), state = state, width = 100.dp, lineHeight = 20.dp,
                        shape = RectangleShape, color = Color.Black, highlightColor = Color.White
                    )
                }
            }
        }
        fun brightness(tag: String, x: Int) = onNodeWithTag(tag).captureToImage().toPixelMap()[x, 10].red
        assertTrue(brightness("image", 99) > 0.95f)
        assertTrue(brightness("text", 0) > 0.95f)
        assertTrue(brightness("image", 50) < 0.05f)
        assertTrue(brightness("text", 50) < 0.05f)
        runOnIdle { state.seekTo(0.33f) }
        assertTrue(brightness("image", 50) > 0.9f)
        assertTrue(brightness("text", 0) < 0.05f)
        runOnIdle { state.reset(); imageVisible = false }
        assertTrue(brightness("text", 50) > 0.95f)
        runOnIdle { mode = SkeletonSyncMode.Local; imageVisible = true }
        assertTrue(brightness("image", 50) > 0.95f)
        assertTrue(brightness("text", 50) > 0.95f)
    }

    @Test
    fun manualPulseCanPlayPauseSeekStopAndReset() = runComposeUiTest {
        mainClock.autoAdvance = false
        lateinit var state: SkeletonState
        setContent {
            state = rememberSkeletonState(SkeletonAnimation.Pulse, 1000, autoPlay = false, initialProgress = 0.5f)
            ImageSkeleton(state = state, modifier = Modifier.testTag("pulse"),
                color = Color.Black, highlightColor = Color.White)
        }
        fun center() = onNodeWithTag("pulse").captureToImage().toPixelMap()[80, 50]
        assertFalse(state.isPlaying)
        assertEquals(Color.White, center())
        runOnIdle { state.play() }
        mainClock.advanceTimeBy(192)
        assertTrue(state.progress in 0.6f..0.7f)
        runOnIdle { state.pause() }
        val paused = state.progress
        mainClock.advanceTimeBy(192)
        assertEquals(paused, state.progress)
        runOnIdle { state.seekTo(1.4f) }
        mainClock.advanceTimeByFrame()
        assertEquals(1f, state.progress)
        assertEquals(Color.Black, center())
        runOnIdle { state.stop() }
        assertEquals(0f, state.progress)
        runOnIdle { state.reset() }
        assertFalse(state.isPlaying)
        assertEquals(0.5f, state.progress)
    }

    @Test
    fun staticLinesRespectFractionsSpacingAndLastLineRule() = runComposeUiTest {
        var fractions by mutableStateOf<List<Float>?>(listOf(0.25f, 0.7f))
        var lines by mutableIntStateOf(3)
        lateinit var state: SkeletonState
        setContent {
            state = rememberSkeletonState(SkeletonAnimation.None)
            TextSkeleton(
                modifier = Modifier.testTag("paragraph").background(Color.White),
                state = state, color = Color.Blue, shape = RectangleShape,
                lineFractions = fractions, width = 100.dp, lines = lines,
                lineHeight = 10.dp, lineSpacing = 5.dp, lastLineFraction = 0.4f
            )
        }
        assertFalse(state.isPlaying)
        val node = onNodeWithTag("paragraph")
        node.assertHeightIsEqualTo(25.dp)
        val pixels = node.captureToImage().toPixelMap()
        assertEquals(Color.Blue, pixels[24, 5])
        assertEquals(Color.White, pixels[25, 5])
        assertEquals(Color.White, pixels[20, 12])
        assertEquals(Color.Blue, pixels[69, 20])
        assertEquals(Color.White, pixels[70, 20])
        runOnIdle { fractions = null }
        node.assertHeightIsEqualTo(40.dp)
        val regular = node.captureToImage().toPixelMap()
        assertEquals(Color.Blue, regular[95, 20])
        assertEquals(Color.Blue, regular[39, 35])
        assertEquals(Color.White, regular[40, 35])
        runOnIdle { lines = 1 }
        assertEquals(Color.Blue, node.captureToImage().toPixelMap()[95, 5])
    }

    @Test
    fun contentAppearsOnlyAfterLoadingAndTextUsesNaturalHeight() = runComposeUiTest {
        var loading by mutableStateOf(true)
        lateinit var state: SkeletonState
        setContent {
            state = rememberSkeletonState()
            Column {
                ImageSkeleton(loading, Modifier.testTag("image"), state) { Text("图片") }
                TextSkeleton(loading, Modifier.testTag("text"), state, lines = 3, transitionDurationMillis = 0) {
                    Box(Modifier.height(32.dp)) { Text("正文") }
                }
            }
        }
        onNodeWithText("图片").assertDoesNotExist()
        onNodeWithText("正文").assertDoesNotExist()
        onNodeWithTag("text").assertHeightIsEqualTo(58.dp)
        runOnIdle { loading = false }
        onNodeWithTag("image").assertWidthIsEqualTo(160.dp).assertHeightIsEqualTo(100.dp)
        onNodeWithText("图片").assertIsDisplayed()
        onNodeWithTag("text").assertHeightIsEqualTo(32.dp)
        onNodeWithText("正文").assertIsDisplayed()
        runOnIdle { assertFalse(state.isPlaying); loading = true }
        onNodeWithText("图片").assertDoesNotExist()
        onNodeWithText("正文").assertDoesNotExist()
        runOnIdle { assertTrue(state.isPlaying) }
    }
}
