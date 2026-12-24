package com.hamster.destop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.gray4Light
import component.shared.generated.resources.Res
import io.github.alexzhirkevich.compottie.LocalLottieCache
import io.github.alexzhirkevich.compottie.LottieCompositionCache
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SwitchTest {
    @Test
    fun thumbMovesInBothDirectionsWithCustomColors() = runComposeUiTest {
        var checked by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            Switch(
                checked = checked,
                onCheckedChange = {
                    changes.add(it)
                    checked = it
                },
                modifier = Modifier.testTag("switch"),
                size = 92.dp,
                uncheckedBackgroundColor = Color.Red,
                checkedBackgroundColor = Color.Green,
                thumbColor = Color.Blue
            )
        }
        val node = onNodeWithTag("switch")
        node.assertWidthIsEqualTo(92.dp).assertHeightIsEqualTo(53.dp).assertIsOff()
        fun thumbCenter(track: Color? = null): Float {
            val pixels = node.captureToImage().toPixelMap()
            val y = pixels.height / 2
            val blue = (0 until pixels.width).filter { pixels[it, y] == Color.Blue }
            assertTrue(blue.isNotEmpty(), "Missing blue thumb")
            if (track != null) {
                val x = if (checked) pixels.width / 4 else pixels.width * 3 / 4
                assertEquals(track, pixels[x, y])
            }
            return blue.average().toFloat() / pixels.width
        }
        // 等待后台解析完成，再暂停虚拟时钟采样动画帧。
        val spec = LottieCompositionSpec.JsonString(
            Res.readBytes("files/animations/switch.json").decodeToString()
        )
        waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        assertEquals(0.29f, thumbCenter(Color.Red), 0.03f)
        mainClock.autoAdvance = false
        node.performMouseInput { click() }
        mainClock.advanceTimeBy(112)
        val opening = thumbCenter()
        assertTrue(opening in 0.31f..0.68f, "Opening position: $opening")
        mainClock.advanceTimeBy(300)
        node.assertIsOn()
        assertEquals(0.70f, thumbCenter(Color.Green), 0.03f)
        node.performMouseInput { click() }
        mainClock.advanceTimeBy(112)
        val closing = thumbCenter()
        assertTrue(closing in 0.31f..0.68f, "Closing position: $closing")
        mainClock.advanceTimeBy(80)
        // switch.json 的滑块在回弹前会短暂越过关闭位置。
        val overshoot = thumbCenter()
        assertTrue(overshoot < 0.28f, "Missing rebound: $overshoot")
        mainClock.advanceTimeBy(300)
        node.assertIsOff()
        assertEquals(0.29f, thumbCenter(Color.Red), 0.03f)
        assertEquals(listOf(true, false), changes)
    }

    @Test
    fun secondClickReversesAnUnfinishedToggle() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            Switch(
                checked = checked,
                onCheckedChange = { checked = it },
                modifier = Modifier.testTag("switch")
            )
        }
        val node = onNodeWithTag("switch")
        node.assertIsOff()
        mainClock.autoAdvance = false
        node.performMouseInput { click() }
        mainClock.advanceTimeBy(96)
        node.assertIsOn().performMouseInput { click() }
        mainClock.advanceTimeBy(400)
        node.assertIsOff()
        val pixels = node.captureToImage().toPixelMap()
        val y = pixels.height / 2
        assertTrue(pixels[pixels.width / 4, y].red > 0.9f)
        assertEquals(gray4Light, pixels[pixels.width * 3 / 4, y])
    }

    @Test
    fun readOnlyDimsBothLayersAndIgnoresClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Box(Modifier.background(Color.Red).testTag("backdrop")) {
                Switch(
                    checked = true,
                    onCheckedChange = { clicks++ },
                    modifier = Modifier.testTag("switch"),
                    checkedBackgroundColor = Color.Black,
                    thumbColor = Color.White,
                    readOnly = true
                )
            }
        }
        val node = onNodeWithTag("switch")
        node.assertIsNotEnabled().performMouseInput { click() }
        node.assertIsOn()
        assertEquals(0, clicks)
        val pixels = onNodeWithTag("backdrop").captureToImage().toPixelMap()
        val y = pixels.height / 2
        assertEquals(0.25f, pixels[pixels.width / 4, y].red, 0.01f)
        assertEquals(0.75f, pixels[pixels.width * 3 / 4, y].green, 0.01f)
    }
}
