package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class BasicComponentTest {
    @Test
    fun shortcutSeparatesKeycapsAndKeepsLiteralPlus() = runComposeUiTest {
        val shortcut = mutableStateOf("Ctrl + C")
        setContent {
            Shortcut(shortcut.value, Modifier.testTag("keys"), backgroundColor = Color.Blue, textColor = Color.White)
        }
        val keys = onNodeWithTag("keys")
        fun check(input: String, label: String, count: Int) {
            runOnIdle { shortcut.value = input }
            keys.assertTextEquals(label).assertHeightIsEqualTo(20.dp)
            // 沿键帽顶部统计独立的背景色区间，连接符不应该有底色。
            val pixels = keys.captureToImage().toPixelMap()
            val y = pixels.height / 10
            val runs = (0 until pixels.width).count { x ->
                pixels[x, y] == Color.Blue && (x == 0 || pixels[x - 1, y] != Color.Blue)
            }
            assertEquals(count, runs, input)
        }
        check("Ctrl + C", "Ctrl+C", 2)
        check("Ctrl+Shift+S", "Ctrl+Shift+S", 3)
        check("Ctrl++", "Ctrl++", 2)
        check("Ctrl + +", "Ctrl++", 2)
        check("Ctrl+-", "Ctrl+-", 2)
        check("Delete", "Delete", 1)
        check("+", "+", 1)
        runOnIdle { shortcut.value = "   " }
        keys.assertDoesNotExist()
    }

    @Test
    fun tooltipFlipsBelowTopEdgeAndAppliesBothOffsets() = runComposeUiTest {
        val verticalOffset = mutableStateOf(0.dp)
        setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                Tooltip(
                    text = "Hint",
                    direction = PopupDirection.Top,
                    horizontalOffset = 20.dp,
                    verticalOffset = verticalOffset.value,
                    delayMillis = 0
                ) {
                    Text("Anchor")
                }
            }
        }
        val anchor = onNodeWithText("Anchor")
        anchor.performMouseInput { enter(center) }
        val bounds = anchor.fetchSemanticsNode().boundsInWindow
        val hint = onNodeWithText("Hint").fetchSemanticsNode().boundsInWindow
        assertTrue(hint.top > bounds.bottom)
        assertEquals(with(density) { 20.dp.toPx() }, hint.center.x - bounds.center.x, 1f)
        runOnIdle { verticalOffset.value = 12.dp }
        val shifted = onNodeWithText("Hint").fetchSemanticsNode().boundsInWindow
        assertEquals(with(density) { 12.dp.toPx() }, shifted.top - hint.top, 1f)
        assertEquals(hint.center.x, shifted.center.x, 1f)
        anchor.performMouseInput { exit() }
        onNodeWithText("Hint").assertDoesNotExist()
    }

    @Test
    fun draggingRightEdgeReportsHorizontalResize() = runComposeUiTest {
        var edge: CardEdge? = null
        var delta = 0.dp
        setContent {
            ContentColumnCard(
                modifier = Modifier.size(200.dp, 100.dp).testTag("card"),
                outerPadding = PaddingValues(12.dp),
                resizeRight = true,
                onResize = { side, amount ->
                    edge = side
                    delta += amount
                }
            ) {}
        }
        onNodeWithTag("card").performMouseInput {
            moveTo(Offset(right - 10.dp.toPx(), centerY))
            press()
            moveBy(Offset(-30f, 0f))
            moveBy(Offset(-10f, 0f))
            release()
        }
        runOnIdle {
            assertEquals(CardEdge.Right, edge)
            assertTrue(delta < 0.dp)
        }
    }
}
