package com.hamster.destop.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.ComponentStyle
import com.hamster.destop.component.parameter.LocalComponentStyle
import com.hamster.destop.component.parameter.gray4Light
import component.shared.generated.resources.Res
import component.shared.generated.resources.home_4_line
import io.github.alexzhirkevich.compottie.LocalLottieCache
import io.github.alexzhirkevich.compottie.LottieCompositionCache
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.jetbrains.compose.resources.painterResource

@OptIn(ExperimentalTestApi::class)
class ItemTest {
    @Test
    fun pressScalesTheDrawingWithoutChangingTheHitArea() = runComposeUiTest {
        var clicks = 0
        setContent {
            Column(Modifier.width(280.dp).background(Color.White)) {
                ClickItem("open", { clicks++ })
                FoldItem("fold", false, {}) {}
                CheckItem("check", false, {})
                RadioItem("radio", false, {})
                SwitchItem("switch", false, {})
                ClickItem("static", {}, animatePress = false)
                CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = true)) {
                    SwitchItem("reduced", false, {})
                }
            }
        }
        for (label in listOf("open", "fold", "check", "radio", "switch", "static", "reduced")) {
            val row = onNodeWithText(label)
            val bounds = row.fetchSemanticsNode().boundsInRoot
            row.performMouseInput { moveTo(center); press() }
            mainClock.advanceTimeBy(160)
            val pixels = row.captureToImage().toPixelMap()
            val y = pixels.height / 2
            assertEquals(bounds, row.fetchSemanticsNode().boundsInRoot)
            assertTrue(pixels[8, y] != Color.White, label)
            assertEquals(label !in listOf("static", "reduced"), pixels[1, y] == Color.White, label)
            row.performMouseInput { moveTo(Offset(1f, centerY)); release() }
            mainClock.advanceTimeBy(480)
        }
        runOnIdle { assertEquals(1, clicks) }
    }

    @Test
    fun cancellingAndClickingAgainRestoresTheRow() = runComposeUiTest {
        var clicks = 0
        setContent {
            ClickItem("open", { clicks++ }, Modifier.width(280.dp).background(Color.White))
        }
        val row = onNodeWithText("open")
        row.performMouseInput { moveTo(center); press() }
        mainClock.advanceTimeBy(160)
        row.performMouseInput { moveTo(Offset(width + 40f, centerY)); release() }
        mainClock.advanceTimeBy(160)
        runOnIdle { assertEquals(0, clicks) }
        row.performMouseInput { moveTo(center); click(); click() }
        mainClock.advanceTimeBy(480)
        runOnIdle { assertEquals(2, clicks) }
        val pixels = row.captureToImage().toPixelMap()
        assertEquals(pixels[8, pixels.height / 2], pixels[1, pixels.height / 2])
    }

    @Test
    fun foldWaitsForExternalStateAndSupportsKeyboardAndAccessibility() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        val requests = mutableListOf<Boolean>()
        setContent {
            FoldItem(
                title = "设置", expanded = expanded, onExpandedChange = { requests.add(it) },
                icon = painterResource(Res.drawable.home_4_line), description = "说明",
                modifier = Modifier.width(280.dp)
            ) { Text("内容") }
        }
        val header = onNodeWithText("设置")
        header.assertTextEquals("设置", "说明").performMouseInput { click(Offset(width - 22f, centerY)) }
        onNodeWithText("内容").assertDoesNotExist()
        runOnIdle { assertEquals(listOf(true), requests); expanded = true }
        onNodeWithText("内容").assertIsDisplayed()
        header.requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        onNodeWithText("内容").assertIsDisplayed()
        runOnIdle { assertEquals(listOf(true, false), requests); expanded = false }
        onNodeWithText("内容").assertDoesNotExist()
        header.performSemanticsAction(SemanticsActions.Expand)
        runOnIdle { expanded = true }
        header.performSemanticsAction(SemanticsActions.Collapse)
        runOnIdle { assertEquals(listOf(true, false, true, false), requests) }
    }

    @Test
    fun foldRotatesArrowAndPushesNextRowBelowDividerAndContent() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            Column(Modifier.width(280.dp).background(Color.White)) {
                FoldItem("标题", expanded, { expanded = it }, Modifier.testTag("fold")) {
                    ClickItem("子项", {})
                }
                ClickItem("下一项", {})
            }
        }
        val spec = LottieCompositionSpec.JsonString(
            Res.readBytes("files/animations/right_to_down.json").decodeToString()
        )
        waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        mainClock.advanceTimeBy(64)
        val header = onNodeWithText("标题")
        val next = onNodeWithText("下一项")
        fun nextTop() = next.fetchSemanticsNode().boundsInRoot.top
        fun arrowPixels(): List<Pair<Int, Int>> {
            val pixels = header.captureToImage().toPixelMap()
            return (pixels.width - 32 until pixels.width - 12).flatMap { x ->
                (0 until pixels.height).filter { y -> pixels[x, y].red < 0.5f }.map { y -> x to y }
            }
        }
        fun pointsRight(ink: List<Pair<Int, Int>>): Boolean {
            // 向右的箭头高于宽，向下的箭头宽于高。
            val width = ink.maxOf { it.first } - ink.minOf { it.first }
            val height = ink.maxOf { it.second } - ink.minOf { it.second }
            return height > width
        }
        val collapsedTop = nextTop()
        val right = arrowPixels()
        assertTrue(pointsRight(right))
        mainClock.autoAdvance = false
        header.performClick()
        mainClock.advanceTimeBy(96)
        val movingTop = nextTop()
        val opening = arrowPixels()
        mainClock.advanceTimeBy(240)
        val child = onNodeWithText("子项").fetchSemanticsNode().boundsInRoot
        assertTrue(movingTop > collapsedTop && movingTop < nextTop())
        assertEquals(child.bottom, nextTop())
        assertEquals(collapsedTop + 1f, child.top)
        val pixels = onNodeWithTag("fold").captureToImage().toPixelMap()
        assertEquals(gray4Light, pixels[pixels.width / 2, collapsedTop.toInt()])
        val down = arrowPixels()
        assertTrue(!pointsRight(down))
        assertTrue(opening.isNotEmpty() && opening != right && opening != down)
        header.performClick()
        mainClock.advanceTimeBy(144)
        val closing = arrowPixels()
        assertTrue(closing.isNotEmpty() && closing != right && closing != down)
        mainClock.advanceTimeBy(192)
        assertEquals(collapsedTop, nextTop())
        assertTrue(pointsRight(arrowPixels()))
    }

    @Test
    fun iconAndDescriptionAreOptionalAndWholeItemIsClickable() = runComposeUiTest {
        var clicks = 0
        setContent {
            Column(Modifier.width(280.dp)) {
                ClickItem("标题", { clicks++ }, description = "  ")
                ClickItem(
                    title = "首页",
                    description = "返回首页",
                    icon = painterResource(Res.drawable.home_4_line),
                    onClick = { clicks++ }
                )
            }
        }
        onNodeWithText("  ").assertDoesNotExist()
        onNodeWithText("标题").assertHeightIsEqualTo(48.dp).performClick()
        onNodeWithText("首页").assertTextEquals("首页", "返回首页").performMouseInput {
            click(Offset(24f, centerY))
            click(Offset(width - 22f, centerY))
        }
        runOnIdle { assertEquals(3, clicks) }
    }

    @Test
    fun textAndSwitchShareOneToggleAction() = runComposeUiTest {
        var checked by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        setContent {
            SwitchItem(
                title = "通知",
                checked = checked,
                onCheckedChange = { changes.add(it); checked = it },
                modifier = Modifier.width(280.dp),
                description = "接收提醒"
            )
        }
        onAllNodes(isToggleable(), useUnmergedTree = true).assertCountEquals(1)
        val item = onNodeWithText("通知")
        item.assertIsOff().performMouseInput { click(Offset(28f, centerY)) }
        item.assertIsOn().performMouseInput { click(Offset(width - 34f, centerY)) }
        item.assertIsOff().requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        item.assertIsOn()
        runOnIdle { assertEquals(listOf(true, false, true), changes) }
    }

    @Test
    fun checkItemTogglesOnceAndRespectsReadOnly() = runComposeUiTest {
        var checked by mutableStateOf(false)
        var readOnly by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        setContent {
            CheckItem(
                title = "记住选择",
                description = "下次使用相同的选项",
                icon = painterResource(Res.drawable.home_4_line),
                checked = checked,
                onCheckedChange = { changes.add(it); checked = it },
                modifier = Modifier.width(280.dp),
                readOnly = readOnly
            )
        }
        onAllNodes(isToggleable(), useUnmergedTree = true).assertCountEquals(1)
        val item = onNodeWithText("记住选择")
        item.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Checkbox))
        item.assertIsOff().performMouseInput { click(Offset(64f, centerY)) }
        item.assertIsOn().performMouseInput { click(Offset(width - 25f, centerY)) }
        item.assertIsOff().requestFocus().performKeyInput { pressKey(Key.Spacebar) }
        runOnIdle { readOnly = true }
        item.assertIsNotEnabled().assertIsOn().performMouseInput {
            click()
            click(Offset(width - 25f, centerY))
        }
        runOnIdle { assertEquals(listOf(true, false, true), changes) }
    }

    @Test
    fun readOnlyItemDoesNotToggle() = runComposeUiTest {
        setContent {
            SwitchItem(
                title = "已锁定",
                checked = true,
                onCheckedChange = { error("只读开关不能切换") },
                modifier = Modifier.testTag("locked").width(280.dp),
                icon = painterResource(Res.drawable.home_4_line),
                readOnly = true
            )
        }
        onNodeWithTag("locked").assertIsNotEnabled().assertIsOn().performMouseInput {
            click()
            click(Offset(width - 34f, centerY))
        }
    }
}
