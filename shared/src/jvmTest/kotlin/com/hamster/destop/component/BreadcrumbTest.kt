package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.function.navigation.BreadcrumbLayout
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class BreadcrumbTest {
    private val paths = listOf("a", "b", "c", "d", "e", "f")

    @Test
    fun visibleLimitCountsOnlyRealPaths() {
        assertFailsWith<IllegalArgumentException> { BreadcrumbLayout(0, -1) }
        assertTrue(BreadcrumbLayout(0, 0).visible.isEmpty())
        assertEquals(listOf(0), BreadcrumbLayout(1, 1).visible)
        for (limit in listOf(0, 6, 7)) {
            val layout = BreadcrumbLayout(6, limit)
            assertEquals(paths.indices.toList(), layout.visible)
            assertTrue(layout.hidden.isEmpty())
        }
        val lastOnly = BreadcrumbLayout(6, 1)
        assertEquals(listOf(null, 5), lastOnly.visible)
        assertEquals(0..4, lastOnly.hidden)
        assertEquals(listOf(0, null, 5), BreadcrumbLayout(6, 2).visible)
        assertEquals(listOf(0, null, 4, 5), BreadcrumbLayout(6, 3).visible)
        assertEquals(1..3, BreadcrumbLayout(6, 3).hidden)
        assertEquals(1..1, BreadcrumbLayout(6, 5).hidden)
    }

    @Test
    fun onlyHoveredPathHighlightsAndOverflowStaysHighlightedWhileOpen() = runComposeUiTest {
        setContent {
            Breadcrumb(
                paths, {}, maxVisibleItems = 3,
                backgroundColor = Color.Red, hoverColor = Color.Blue
            )
        }
        fun background(label: String): Color {
            val pixels = onNodeWithText(label).captureToImage().toPixelMap()
            return pixels[pixels.width / 2, 2]
        }
        val first = onNodeWithText("a")
        assertEquals(Color.Red, background("a"))
        first.performMouseInput { enter(center) }
        assertEquals(Color.Blue, background("a"))
        assertEquals(Color.Red, background("e"))
        first.performMouseInput { exit() }
        assertEquals(Color.Red, background("a"))
        onNodeWithText("…").performClick()
        onNodeWithText("b").assertExists()
        assertEquals(Color.Blue, background("…"))
    }

    @Test
    fun repeatedNamesReportTheirOriginalPosition() = runComposeUiTest {
        val clicks = mutableListOf<Int>()
        setContent {
            Breadcrumb(
                paths = listOf("root", "same", "same", "d", "e", "f"),
                maxVisibleItems = 3,
                onPathClick = { clicks.add(it) }
            )
        }
        onNodeWithText("root").performClick()
        onNodeWithText("e").performClick()
        onNodeWithText("f").performClick()
        onNodeWithText("same").assertDoesNotExist()
        onNodeWithText("…").performClick()
        onAllNodesWithText("same")[1].performClick()
        onNodeWithText("d").assertDoesNotExist()
        runOnIdle { assertEquals(listOf(6, 2, 1, 4), clicks) }
    }

    @Test
    fun keyboardSelectionScrollsAndUsesTheFullPath() = runComposeUiTest {
        val clicks = mutableListOf<Int>()
        setContent {
            Breadcrumb(
                paths, { clicks.add(it) }, maxVisibleItems = 1,
                popupConfig = PopupConfig(size = PopupSize(160.dp, 80.dp))
            )
        }
        onNodeWithText("…").requestFocus().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("a").assertIsDisplayed()
        onNodeWithText("a").performKeyInput { repeat(4) { pressKey(Key.DirectionDown) } }
        onNodeWithText("e").assertIsDisplayed().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("e").assertDoesNotExist()
        runOnIdle { assertEquals(listOf(2), clicks) }
    }

    @Test
    fun dismissAndPathChangesNeverSelectAnItem() = runComposeUiTest {
        var current by mutableStateOf(paths)
        var enabled by mutableStateOf(true)
        setContent {
            Box(Modifier.fillMaxSize().testTag("page")) {
                Breadcrumb(current, { error("Unexpected selection") }, maxVisibleItems = 3, enabled = enabled)
            }
        }
        val more = onNodeWithContentDescription("折叠路径")
        more.performMouseInput { click() }
        onNodeWithText("b").assertExists()
        more.performMouseInput { click() }
        onNodeWithText("b").assertDoesNotExist()
        more.performClick()
        onNodeWithText("b").performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("b").assertDoesNotExist()
        more.performClick()
        onNodeWithTag("page").performMouseInput { click(bottomRight) }
        onNodeWithText("b").assertDoesNotExist()
        more.performClick()
        runOnIdle { current = paths.reversed() }
        onNodeWithText("d").assertDoesNotExist()
        more.performClick()
        onNodeWithText("d").assertExists()
        runOnIdle { enabled = false }
        onNodeWithText("d").assertDoesNotExist()
        more.assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("a").assertIsNotEnabled()
        runOnIdle { current = emptyList() }
        more.assertDoesNotExist()
    }

    @Test
    fun longPathsScrollAndTooltipsShowFullLabels() = runComposeUiTest {
        val long = "A very long folder name"
        var limit by mutableIntStateOf(0)
        setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Breadcrumb(
                    listOf("start", long, "end"), {}, Modifier.width(100.dp),
                    maxVisibleItems = limit, maxItemWidth = 64.dp,
                    popupConfig = PopupConfig(direction = PopupDirection.Top, size = PopupSize(120.dp))
                )
            }
        }
        onNodeWithText("…").assertDoesNotExist()
        onNodeWithText(long).performScrollTo().assertWidthIsEqualTo(64.dp).performMouseInput { enter(center) }
        mainClock.advanceTimeBy(600)
        onAllNodesWithText(long).assertCountEquals(2)
        onNode(hasText(long) and hasClickAction()).performMouseInput { exit() }
        onAllNodesWithText(long).assertCountEquals(1)
        runOnIdle { limit = 2 }
        onNodeWithText("…").performScrollTo().performClick()
        onNodeWithText(long).performMouseInput { enter(center) }
        mainClock.advanceTimeBy(600)
        onAllNodesWithText(long).assertCountEquals(2)
    }
}
