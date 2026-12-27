package com.hamster.destop.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.*
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.function.interaction.FoldContent
import com.hamster.destop.component.function.interaction.rememberFoldProgress
import com.hamster.destop.component.function.picker.wheelLanding
import com.hamster.destop.component.function.popup.AnchoredPopupPositionProvider
import com.hamster.destop.component.function.popup.panelOrigin
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.Res
import io.github.alexzhirkevich.compottie.LocalLottieCache
import io.github.alexzhirkevich.compottie.LottieCompositionCache
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import kotlinx.datetime.LocalTime
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class ComponentMotionTest {
    private fun SemanticsNodeInteraction.frame(): List<Long> {
        val pixels = captureToImage().toPixelMap()
        return List(pixels.width * pixels.height) { i -> pixels[i % pixels.width, i / pixels.width].value.toLong() }
    }

    @Test
    fun mixedCheckCanReverseAndReducedMotionSkipsTheMorph() = runComposeUiTest {
        var value by mutableStateOf(ToggleableState.Indeterminate)
        var reduced by mutableStateOf(false)
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = reduced)) {
                CheckBox(value, null, Modifier.testTag("mixed"), size = 48.dp)
            }
        }
        for (file in listOf("check_line.json", "minus_to_check.json")) {
            val spec = LottieCompositionSpec.JsonString(Res.readBytes("files/animations/$file").decodeToString())
            waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        }
        mainClock.advanceTimeBy(80)
        val node = onNodeWithTag("mixed")
        val line = node.frame()
        mainClock.autoAdvance = false
        value = ToggleableState.On
        mainClock.advanceTimeBy(112)
        val middle = node.frame()
        assertTrue(line != middle)
        value = ToggleableState.Indeterminate
        mainClock.advanceTimeBy(256)
        assertTrue(line == node.frame())
        reduced = true
        value = ToggleableState.On
        mainClock.advanceTimeBy(80)
        val check = node.frame()
        assertTrue(middle != check)
        assertTrue(line != check)
        mainClock.advanceTimeBy(300)
        assertTrue(check == node.frame())
    }

    @Test
    fun rollingNumberCommitsImmediatelyAndRetainsOnlyTheLatestValue() = runComposeUiTest {
        var number by mutableIntStateOf(123)
        var reduced by mutableStateOf(false)
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = reduced)) {
                NumberSelect(number, { number = it })
            }
        }
        val before = onNodeWithText("123").frame()
        mainClock.autoAdvance = false
        number = 124
        mainClock.advanceTimeBy(80)
        val moving = onNodeWithText("124").frame()
        assertTrue(before != moving)
        number = 125
        mainClock.advanceTimeBy(48)
        number = 123
        mainClock.advanceTimeBy(288)
        assertTrue(before == onNodeWithText("123").frame())
        reduced = true
        number = 124
        mainClock.advanceTimeBy(48)
        val final = onNodeWithText("124").frame()
        assertTrue(final != moving)
        mainClock.advanceTimeBy(240)
        assertTrue(final == onNodeWithText("124").frame())
    }

    @Test
    fun dropdownArrowTurnsHalfACircleAndCanReverse() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            Box(Modifier.testTag("arrow").size(36.dp)) {
                DropdownArrow(expanded, Modifier.fillMaxSize(), componentStyle.text)
            }
        }
        val spec = LottieCompositionSpec.JsonString(Res.readBytes("files/animations/right_to_down.json").decodeToString())
        waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        mainClock.advanceTimeBy(96)
        val arrow = onNodeWithTag("arrow")
        val down = arrow.frame()
        mainClock.autoAdvance = false
        expanded = true
        mainClock.advanceTimeBy(96)
        val middle = arrow.frame()
        expanded = false
        mainClock.advanceTimeBy(208)
        assertTrue(down == arrow.frame())
        expanded = true
        mainClock.advanceTimeBy(272)
        val up = arrow.frame()
        assertTrue(down != middle && up != middle && down != up)
    }

    @Test
    fun otpOnlyShakesWhenEnteringError() = runComposeUiTest {
        var invalid by mutableStateOf(false)
        var text by mutableStateOf("123")
        setContent {
            Box(Modifier.testTag("otp-container").padding(8.dp)) {
                InputOTP(text, {}, length = 3, isError = invalid, isPassword = true)
            }
        }
        val box = onNodeWithTag("otp-container")
        mainClock.autoAdvance = false
        invalid = true
        mainClock.advanceTimeBy(80)
        val moving = box.frame()
        mainClock.advanceTimeBy(320)
        val settled = box.frame()
        assertTrue(moving != settled)
        text = "456"
        mainClock.advanceTimeBy(96)
        assertTrue(settled == box.frame())
        mainClock.advanceTimeBy(320)
        assertTrue(settled == box.frame())
    }

    @Test
    fun popupPivotTracksTheClampedAnchorOnEachSide() {
        fun pivot(side: PopupDirection, anchor: IntRect): androidx.compose.ui.graphics.TransformOrigin {
            val provider = AnchoredPopupPositionProvider(side, 6, true)
            provider.calculatePosition(anchor, IntSize(400, 300), LayoutDirection.Ltr, IntSize(100, 80))
            return provider.panelOrigin(Size(100f, 80f), 22f)
        }
        val flipped = pivot(PopupDirection.Bottom, IntRect(0, 280, 20, 300))
        assertEquals(0.22f, flipped.pivotFractionX, 0.001f)
        assertEquals(1f, flipped.pivotFractionY)
        val right = pivot(PopupDirection.Top, IntRect(380, 140, 400, 160))
        assertEquals(0.78f, right.pivotFractionX, 0.001f)
        val top = pivot(PopupDirection.Left, IntRect(180, 0, 200, 20))
        assertEquals(22f / 80, top.pivotFractionY, 0.001f)
        val bottom = pivot(PopupDirection.Right, IntRect(180, 280, 200, 300))
        assertEquals(58f / 80, bottom.pivotFractionY, 0.001f)
    }

    @Test
    fun wheelGestureAndLargeScrollUseTheSameTargetInBothModes() {
        assertEquals(1, wheelLanding(0.4f, -400f, 36f))
        assertEquals(-1, wheelLanding(-0.4f, 400f, 36f))
        assertEquals(5, wheelLanding(0f, -10000f, 36f))
        for (reduced in listOf(false, true)) runComposeUiTest {
            val values = mutableListOf<LocalTime?>()
            setContent {
                CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = reduced)) {
                    TimePicker(LocalTime(12, 59), { values.add(it) }, commitMode = DateCommitMode.Immediate)
                }
            }
            onNodeWithContentDescription("打开时间选择器").performClick()
            onNodeWithContentDescription("分").performMouseInput { moveTo(center); scroll(6f) }
            runOnIdle { assertEquals(LocalTime(12, 5), values.single()) }
        }
    }

    @Test
    fun preferenceChangePreservesPausedAndPlayingSkeletons() = runComposeUiTest {
        var reduced by mutableStateOf(false)
        lateinit var state: SkeletonState
        mainClock.autoAdvance = false
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = reduced)) {
                state = rememberSkeletonState()
                Column {
                    ImageSkeleton(state = state)
                    TextSkeleton(state = state)
                }
            }
        }
        mainClock.advanceTimeBy(64)
        val original = state
        runOnIdle {
            state.pause()
            state.seekTo(0.65f)
            reduced = true
        }
        mainClock.advanceTimeBy(64)
        runOnIdle { reduced = false }
        mainClock.advanceTimeBy(64)
        assertSame(original, state)
        assertFalse(state.isPlaying)
        assertEquals(0.65f, state.progress)
        runOnIdle { state.play() }
        mainClock.advanceTimeBy(96)
        assertTrue(state.progress > 0.65f)
        runOnIdle { reduced = true }
        mainClock.advanceTimeBy(64)
        val frozen = state.progress
        mainClock.advanceTimeBy(96)
        assertFalse(state.isPlaying)
        assertEquals(frozen, state.progress)
        runOnIdle { reduced = false }
        mainClock.advanceTimeBy(96)
        assertTrue(state.isPlaying)
        assertTrue(state.progress > frozen)
    }

    @Test
    fun dialogBlocksActionsDuringExitAndCanReopen() = runComposeUiTest {
        var visible by mutableStateOf(true)
        var calls = 0
        setContent {
            DialogHost {
                ConfirmDialog(visible, { visible = false }, { calls++; visible = false }) { Text("内容") }
            }
        }
        val confirm = onNodeWithText("确认")
        val at = confirm.fetchSemanticsNode().boundsInRoot.center
        mainClock.autoAdvance = false
        confirm.performClick()
        mainClock.advanceTimeBy(48)
        onNode(isDialog()).performMouseInput { click(at) }
        mainClock.advanceTimeByFrame()
        assertEquals(1, calls)
        runOnIdle { visible = true }
        mainClock.advanceTimeBy(240)
        confirm.assertIsDisplayed().performClick()
        mainClock.advanceTimeBy(200)
        onNode(isDialog()).assertDoesNotExist()
        assertEquals(2, calls)
    }

    @Test
    fun foldCanReverseAndFinishWithoutAnExtraClock() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        var reduced by mutableStateOf(false)
        lateinit var arrow: State<Float>
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = reduced)) {
                arrow = rememberFoldProgress(expanded, 160, 120)
                FoldContent(expanded, arrow) { Box(Modifier.size(100.dp).testTag("fold")) }
            }
        }
        mainClock.autoAdvance = false
        runOnIdle { expanded = true }
        mainClock.advanceTimeBy(96)
        assertTrue(arrow.value in 0.1f..0.9f)
        runOnIdle { expanded = false }
        mainClock.advanceTimeBy(144)
        onNodeWithTag("fold").assertDoesNotExist()
        assertEquals(0f, arrow.value)
        runOnIdle { expanded = true }
        mainClock.advanceTimeBy(64)
        runOnIdle { reduced = true }
        mainClock.advanceTimeByFrame()
        assertEquals(1f, arrow.value)
        onNodeWithTag("fold").assertIsDisplayed()
    }

    @Test
    fun reducedTooltipKeepsDelayButSkipsScaleAndExit() = runComposeUiTest {
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = true)) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Tooltip("提示", delayMillis = 160) { Text("目标") }
                }
            }
        }
        mainClock.autoAdvance = false
        val anchor = onNodeWithText("目标")
        anchor.performMouseInput { enter(center) }
        mainClock.advanceTimeBy(96)
        val hint = onNodeWithText("提示")
        hint.assertDoesNotExist()
        mainClock.advanceTimeBy(112)
        val first = hint.fetchSemanticsNode().boundsInWindow
        mainClock.advanceTimeBy(320)
        assertEquals(first, hint.fetchSemanticsNode().boundsInWindow)
        anchor.performMouseInput { exit() }
        mainClock.advanceTimeBy(48)
        hint.assertDoesNotExist()
    }

    @Test
    fun searchPlaysOnceAndANewQueryCancelsTheEraser() = runComposeUiTest {
        var query by mutableStateOf("first")
        val calls = mutableListOf<String>()
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            SearchInput<String>(query, { query = it }, SearchState.Idle, { calls.add(it) }, {})
        }
        for (file in listOf("search_line.json", "eraser_line.json")) {
            val spec = LottieCompositionSpec.JsonString(Res.readBytes("files/animations/$file").decodeToString())
            waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        }
        mainClock.advanceTimeBy(64)
        mainClock.autoAdvance = false
        // 仅比较图标实心区域，按钮的悬停底色不参与比较。
        fun image(node: SemanticsNodeInteraction): Set<Int> {
            val pixels = node.captureToImage().toPixelMap()
            return buildSet {
                for (x in pixels.width / 2 - 8 until pixels.width / 2 + 8) {
                    for (y in pixels.height / 2 - 8 until pixels.height / 2 + 8) {
                        if (pixels[x, y].red < 0.08f) add(y * pixels.width + x)
                    }
                }
            }
        }
        val search = onNodeWithContentDescription("搜索")
        val clear = onNodeWithContentDescription("清除内容")
        val initial = image(search)
        assertTrue(initial.isNotEmpty())
        search.performClick()
        mainClock.advanceTimeBy(320)
        assertNotEquals(initial, image(search))
        mainClock.advanceTimeBy(1000)
        assertEquals(initial, image(search))
        assertEquals(listOf("first"), calls)
        val resting = image(clear)
        assertTrue(resting.isNotEmpty())
        clear.performClick()
        mainClock.advanceTimeBy(208)
        onNode(hasSetTextAction()).performTextInput("next")
        mainClock.advanceTimeBy(96)
        clear.assertIsEnabled()
        assertEquals(resting, image(clear))
        mainClock.advanceTimeBy(800)
        assertEquals("next", query)
    }
}
