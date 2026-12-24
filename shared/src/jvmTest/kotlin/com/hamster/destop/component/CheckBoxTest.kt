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
import com.hamster.destop.component.parameter.blueLight
import com.hamster.destop.component.parameter.uncheckedControlColor
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class CheckBoxTest {
    @Test
    fun defaultsUsePaletteAndKeepBlueOpaque() = runComposeUiTest {
        var checked by mutableStateOf(false)
        setContent {
            CheckBox(
                checked = checked,
                onCheckedChange = { checked = it },
                modifier = Modifier.testTag("check")
            )
        }
        val box = onNodeWithTag("check")
        val off = box.captureToImage().toPixelMap()
        assertEquals(uncheckedControlColor, off[off.width / 2, off.height / 8])
        box.performMouseInput { click() }
        val on = box.captureToImage().toPixelMap()
        assertEquals(blueLight, on[on.width / 2, on.height / 8])
    }

    @Test
    fun clickTogglesStateAndUsesConfiguredSizeAndColors() = runComposeUiTest {
        var checked by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        setContent {
            CheckBox(
                checked = checked,
                onCheckedChange = {
                    changes.add(it)
                    checked = it
                },
                modifier = Modifier.testTag("check"),
                size = 40.dp,
                uncheckedBackgroundColor = Color.Red,
                checkedBackgroundColor = Color.Black
            )
        }
        val box = onNodeWithTag("check")
        box.assertWidthIsEqualTo(40.dp).assertHeightIsEqualTo(40.dp).assertIsOff()
        fun backgroundColor(): Color {
            val pixels = box.captureToImage().toPixelMap()
            return pixels[pixels.width / 2, pixels.height / 8]
        }
        assertEquals(Color.Red, backgroundColor())
        box.performMouseInput { click() }
        box.assertIsOn()
        assertEquals(Color.Black, backgroundColor())
        box.performMouseInput { click() }
        box.assertIsOff()
        assertEquals(listOf(true, false), changes)
    }

    @Test
    fun readOnlyDimsBackgroundAndCheckAndIgnoresClicks() = runComposeUiTest {
        var clicks = 0
        setContent {
            Box(Modifier.background(Color.Red).testTag("backdrop")) {
                CheckBox(
                    checked = true,
                    onCheckedChange = { clicks++ },
                    modifier = Modifier.testTag("check"),
                    readOnly = true,
                    checkedBackgroundColor = Color.Black
                )
            }
        }
        val box = onNodeWithTag("check")
        box.assertIsNotEnabled().performMouseInput { click() }
        box.assertIsOn()
        assertEquals(0, clicks)
        val pixels = onNodeWithTag("backdrop").captureToImage().toPixelMap()
        // 黑色背景与白色勾均以 75% 不透明度叠在红底上。
        assertEquals(0.25f, pixels[pixels.width / 2, pixels.height / 8].red, 0.01f)
        val brightestGreen = (0 until pixels.width).maxOf { x ->
            (0 until pixels.height).maxOf { y -> pixels[x, y].green }
        }
        assertTrue(brightestGreen in 0.70f..0.76f, "Check intensity: $brightestGreen")
    }
}
