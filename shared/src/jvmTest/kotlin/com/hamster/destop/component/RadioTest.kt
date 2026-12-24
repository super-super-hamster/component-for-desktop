package com.hamster.destop.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.blueLight
import component.shared.generated.resources.Res
import component.shared.generated.resources.home_4_line
import org.jetbrains.compose.resources.painterResource
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class RadioTest {
    private val radioRole = SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton)

    @Test
    fun standaloneRadioSupportsKeyboardAndDoesNotDeselectItself() = runComposeUiTest {
        var selected by mutableStateOf(false)
        var calls = 0
        setContent {
            Radio(selected, { selected = true; calls++ }, size = 32.dp, selectedColor = Color.Red)
        }
        val radio = onNode(radioRole)
        radio.assertWidthIsEqualTo(32.dp).assertHeightIsEqualTo(32.dp).assertIsNotSelected()
        assertEquals(0f, radio.captureToImage().toPixelMap()[16, 16].alpha)
        radio.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        radio.assertIsSelected()
        assertEquals(Color.Red, radio.captureToImage().toPixelMap()[16, 16])
        radio.performMouseInput { click() }
        radio.assertIsSelected()
        runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun itemHasOneActionAndDisplaysTheRadioAtTheRightEdge() = runComposeUiTest {
        var selected by mutableStateOf("A")
        val clicks = mutableListOf<String>()
        setContent {
            Column(Modifier.width(280.dp).selectableGroup()) {
                RadioItem("A", selected == "A", { selected = "A"; clicks.add("A") })
                RadioItem(
                    "B", selected == "B", { selected = "B"; clicks.add("B") },
                    icon = painterResource(Res.drawable.home_4_line), description = "说明"
                )
            }
        }
        onAllNodes(radioRole, useUnmergedTree = true).assertCountEquals(2)
        val a = onNodeWithText("A")
        val b = onNodeWithText("B")
        b.assertTextEquals("B", "说明").assertIsNotSelected().performMouseInput { click(Offset(62f, centerY)) }
        a.assertIsNotSelected()
        val pixels = b.assertIsSelected().captureToImage().toPixelMap()
        assertEquals(blueLight, pixels[pixels.width - 25, pixels.height / 2])
        a.performMouseInput { click(Offset(width - 25f, centerY)) }
        b.assertIsNotSelected()
        a.assertIsSelected().performClick()
        runOnIdle { assertEquals(listOf("B", "A"), clicks) }
    }

    @Test
    fun readOnlyControlsIgnoreClicks() = runComposeUiTest {
        setContent {
            Column {
                Radio(false, { error("Unexpected selection") }, Modifier.testTag("radio"), readOnly = true)
                RadioItem("只读", false, { error("Unexpected selection") }, readOnly = true)
            }
        }
        onNodeWithTag("radio").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("只读").assertIsNotEnabled().performMouseInput { click() }
    }
}
