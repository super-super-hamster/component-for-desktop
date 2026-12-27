package com.hamster.destop.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import component.shared.generated.resources.Res
import io.github.alexzhirkevich.compottie.LocalLottieCache
import io.github.alexzhirkevich.compottie.LottieCompositionCache
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class InputTest {
    private fun SemanticsNodeInteraction.assertDisplayedText(expected: String) {
        val layouts = mutableListOf<TextLayoutResult>()
        performSemanticsAction(SemanticsActions.GetTextLayoutResult) { assertTrue(it(layouts)) }
        assertEquals(expected, layouts.single().layoutInput.text.text)
    }

    @Test
    fun passwordEyeOpensClosesAndReversesInPlace() = runComposeUiTest {
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            Input("hello", { error("Unexpected edit") }, isPassword = true)
        }
        val spec = LottieCompositionSpec.JsonString(
            Res.readBytes("files/animations/eye_close_line.json").decodeToString()
        )
        waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        mainClock.advanceTimeBy(80)
        val show = onNodeWithContentDescription("显示密码")
        val hide = onNodeWithContentDescription("隐藏密码")
        val editor = onNode(hasSetTextAction())
        fun eyePixels(node: SemanticsNodeInteraction): Set<Int> {
            val pixels = node.captureToImage().toPixelMap()
            // 只取按钮中央的图标，排除输入框获得焦点后变蓝的外边框。
            return buildSet {
                for (y in 6 until pixels.height - 6) for (x in 6 until pixels.width - 6) {
                    if (pixels[x, y].red < 0.6f) add(y * pixels.width + x)
                }
            }
        }
        val closed = eyePixels(show)
        mainClock.autoAdvance = false
        show.performClick()
        mainClock.advanceTimeBy(160)
        editor.assertDisplayedText("hello")
        val opening = eyePixels(hide)
        mainClock.advanceTimeBy(224)
        val open = eyePixels(hide)
        assertTrue(closed.isNotEmpty() && open.size > closed.size)
        assertTrue(opening.isNotEmpty() && opening != closed && opening != open)
        hide.performClick()
        mainClock.advanceTimeBy(160)
        editor.assertDisplayedText("*****")
        val closing = eyePixels(show)
        assertTrue(closing.isNotEmpty() && closing != open && closing != closed)
        show.performClick()
        mainClock.advanceTimeByFrame()
        val reversed = eyePixels(hide)
        assertTrue(reversed.isNotEmpty() && reversed != closed && reversed != open)
        mainClock.advanceTimeBy(240)
        assertEquals(open, eyePixels(hide))
        hide.performClick()
        mainClock.advanceTimeBy(352)
        // 静态占位图与 Lottie 末帧的路径边缘可能存在少量抗锯齿差异。
        val final = eyePixels(show)
        assertTrue((closed - final).size + (final - closed).size <= 2)
    }

    @Test
    fun passwordToggleTakesPriorityAndPreservesCursorAndValue() = runComposeUiTest {
        var showToggle by mutableStateOf(true)
        var value by mutableStateOf("hello")
        val changes = mutableListOf<String>()
        setContent {
            Input(
                value, { value = it; changes.add(it) }, isPassword = true,
                showPasswordToggle = showToggle, showClearButton = true
            )
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextInputSelection(TextRange(2))
        editor.assertDisplayedText("*****")
        onNodeWithContentDescription("清除内容").assertDoesNotExist()
        onNodeWithContentDescription("显示密码").performMouseInput { click() }
        editor.assertIsFocused().assertDisplayedText("hello")
        editor.assert(SemanticsMatcher.expectValue(SemanticsProperties.TextSelectionRange, TextRange(2)))
        onNodeWithContentDescription("隐藏密码").performClick()
        editor.assertDisplayedText("*****")
        onNodeWithContentDescription("显示密码").performClick()
        runOnIdle { assertTrue(changes.isEmpty()); showToggle = false }
        editor.assertDisplayedText("*****")
        onNodeWithContentDescription("清除内容").performClick()
        runOnIdle { assertEquals(listOf(""), changes) }
        runOnIdle { showToggle = true; value = "new" }
        editor.assertDisplayedText("***")
    }

    @Test
    fun clearButtonFollowsCustomContentAndRestoresEmptyState() = runComposeUiTest {
        var value by mutableStateOf("12")
        val changes = mutableListOf<String>()
        setContent {
            Input(
                value, { value = it; changes.add(it) }, hint = "输入数字", inputRegex = "[0-9]+",
                maxLength = 2, showCounter = true, trailingContent = { Text("kg") }
            )
        }
        val editor = onNode(hasSetTextAction())
        val clear = onNodeWithContentDescription("清除内容")
        onNodeWithContentDescription("显示密码").assertDoesNotExist()
        assertTrue(clear.fetchSemanticsNode().boundsInRoot.left >= onNodeWithText("kg").fetchSemanticsNode().boundsInRoot.right)
        editor.performTextReplacement("123")
        onNodeWithText("最多输入 2 个字符").assertExists()
        clear.performMouseInput { click() }
        editor.assertIsFocused().assert(SemanticsMatcher.expectValue(SemanticsProperties.EditableText, AnnotatedString("")))
        clear.assertIsNotEnabled()
        onNodeWithText("输入数字").assertExists()
        onNodeWithText("0 / 2").assertExists()
        onNodeWithText("最多输入 2 个字符").assertDoesNotExist()
        editor.performTextInput("7")
        runOnIdle { assertEquals(listOf("", "7"), changes) }
    }

    @Test
    fun inputAreaClearsAllLinesAndReplaysEraserOnEveryClick() = runComposeUiTest {
        var value by mutableStateOf("第一行\n第二行")
        val changes = mutableListOf<String>()
        lateinit var cache: LottieCompositionCache
        setContent {
            cache = LocalLottieCache.current
            InputArea(value, { value = it; changes.add(it) }, hint = "备注", maxLength = 30, showCounter = true)
        }
        val spec = LottieCompositionSpec.JsonString(
            Res.readBytes("files/animations/eraser_line.json").decodeToString()
        )
        waitUntil(timeoutMillis = 5000) { cache.get(spec.key) != null }
        mainClock.advanceTimeBy(64)
        val editor = onNode(hasSetTextAction())
        val clear = onNodeWithContentDescription("清除内容")
        val buttonBounds = clear.fetchSemanticsNode().boundsInRoot
        val textBounds = editor.fetchSemanticsNode().boundsInRoot
        assertTrue(buttonBounds.left >= textBounds.right)
        assertTrue(buttonBounds.bottom < textBounds.center.y)

        // 取橡皮擦底部的左边缘，避免把按钮禁用后的透明度变化当成移动。
        fun eraserEdge(): Int {
            val pixels = clear.captureToImage().toPixelMap()
            return (6 until pixels.width - 6).first { x ->
                (pixels.height / 2 until pixels.height - 6).any { y -> pixels[x, y].red < 0.7f }
            }
        }
        val resting = eraserEdge()
        mainClock.autoAdvance = false
        repeat(2) { attempt ->
            if (attempt == 1) {
                editor.performTextInput("再次输入")
                mainClock.advanceTimeBy(64)
            }
            clear.assertIsEnabled().performClick()
            mainClock.advanceTimeBy(64)
            editor.assertIsFocused()
            clear.assertIsNotEnabled()
            onNodeWithText("备注").assertExists()
            onNodeWithText("0 / 30").assertExists()
            runOnIdle { assertEquals("", value) }
            mainClock.advanceTimeBy(224)
            assertTrue(eraserEdge() > resting + 1)
            mainClock.advanceTimeBy(608)
            val empty = clear.captureToImage().toPixelMap()
            for (x in 6 until empty.width - 6) assertTrue(empty[x, empty.height / 2].red > 0.7f)
        }
        runOnIdle { assertEquals(listOf("", "再次输入", ""), changes) }
    }

    @Test
    fun actionsRespectVisibilityAndEditability() = runComposeUiTest {
        var visible by mutableStateOf(false)
        setContent {
            Column {
                Input("text", { error("read-only") }, showClearButton = visible, readOnly = true)
                Input("secret", { error("disabled") }, isPassword = true, enabled = false,
                    showPasswordToggle = visible, showClearButton = false)
                InputArea("area", { error("disabled edit") }, showClearButton = visible, enabled = false)
            }
        }
        val clear = onNodeWithContentDescription("清除内容")
        val toggle = onNodeWithContentDescription("显示密码")
        clear.assertDoesNotExist()
        toggle.assertDoesNotExist()
        runOnIdle { visible = true }
        val clearButtons = onAllNodesWithContentDescription("清除内容").assertCountEquals(2)
        clearButtons[0].assertIsNotEnabled().performMouseInput { click() }
        clearButtons[1].assertIsNotEnabled().performMouseInput { click() }
        toggle.assertIsNotEnabled().performMouseInput { click() }
        onNodeWithContentDescription("隐藏密码").assertDoesNotExist()
        onNodeWithText("text").assertExists()
    }

    @Test
    fun passwordMasksEveryCharacterButSubmitsOriginalText() = runComposeUiTest {
        var text by mutableStateOf("")
        var masked by mutableStateOf(true)
        var submitted: String? = null
        setContent {
            Input(
                text, { text = it }, hint = "密码", isPassword = masked,
                maxLength = 3, maxLines = 2, onSubmit = { submitted = it }
            )
        }
        val editor = onNode(hasSetTextAction())
        onNodeWithText("密码").assertExists()
        editor.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        editor.performClick().performTextInput("a")
        editor.assertDisplayedText("*")
        editor.performTextInput("密7")
        editor.assertDisplayedText("***")
        editor.performTextInput("b")
        onNodeWithText("最多输入 3 个字符").assertExists()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle {
            assertEquals("a密7", text)
            assertEquals(text, submitted)
            text = "重置"
        }
        editor.assertDisplayedText("**")
        runOnIdle { masked = false }
        editor.assertDisplayedText("重置")
        runOnIdle { masked = true }
        editor.assertDisplayedText("**")
    }

    @Test
    fun rejectedChangeRestoresControlledValueWithoutExtraCallbacks() = runComposeUiTest {
        val calls = mutableListOf<String>()
        setContent { Input("original", { calls.add(it) }) }
        onNode(hasSetTextAction()).performTextReplacement("rejected")
        onNodeWithText("original").assertExists()
        runOnIdle { assertEquals(listOf("rejected"), calls) }
    }

    @Test
    fun readOnlyAndDisabledFieldsDoNotSubmit() = runComposeUiTest {
        var submits = 0
        setContent {
            Column {
                Input("Readonly", { error("read-only edit") }, readOnly = true, onSubmit = { submits++ })
                InputArea("Disabled", { error("disabled edit") }, enabled = false)
            }
        }
        onNodeWithText("Readonly").performClick().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Disabled").assertIsNotEnabled()
        runOnIdle { assertEquals(0, submits) }
    }

    @Test
    fun limitsApplyAfterSelectionReplacementAndCountGraphemes() = runComposeUiTest {
        var text by mutableStateOf("ab")
        var submits = 0
        setContent {
            Input(text, { text = it }, maxLength = 2, showCounter = true, onSubmit = { submits++ })
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextInputSelection(TextRange(0, 2))
        editor.performTextInput("👨‍👩‍👧‍👦e\u0301")
        onNodeWithText("2 / 2").assertExists()
        editor.performTextInput("x")
        onNodeWithText("最多输入 2 个字符").assertExists()
        runOnIdle { assertEquals("👨‍👩‍👧‍👦e\u0301", text) }
        editor.performTextReplacement("a")
        onNodeWithText("最多输入 2 个字符").assertDoesNotExist()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(1, submits) }
    }

    @Test
    fun counterFollowsNormalizedInputAndParentReplacements() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent {
            InputArea(text, { text = if (it == "改") "改写" else it }, maxLength = 5, showCounter = true)
        }
        val editor = onNode(hasSetTextAction())
        editor.performTextReplacement("中\r\n👨‍👩‍👧‍👦e\u0301")
        onNodeWithText("4 / 5").assertExists()
        editor.performTextReplacement("改")
        onNodeWithText("2 / 5").assertExists()
        runOnIdle { text = "一二三四五六七" }
        onNodeWithText("7 / 5").assertExists()
        editor.performTextReplacement("一二三四五六")
        onNodeWithText("6 / 5").assertExists()
        editor.performTextReplacement("一二三四五六七")
        runOnIdle { assertEquals("一二三四五六", text) }
    }

    @Test
    fun textAreaLimitsLogicalLinesNotWrappedLines() = runComposeUiTest {
        var text by mutableStateOf("")
        var saved = ""
        setContent {
            InputArea(text, { text = it }, size = DpSize(120.dp, 56.dp), maxLines = 50,
                maxVisibleLines = 8, onSubmit = { saved = it })
        }
        val editor = onNode(hasSetTextAction())
        val lines = (1..50).joinToString("\n") { "line $it" }
        editor.performClick().performTextReplacement(lines.replace("\n", "\r\n"))
        runOnIdle { assertEquals(lines, text) }
        editor.performTextReplacement(lines + "\n")
        onNodeWithText("最多输入 50 行").assertExists()
        editor.performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Enter) } }
        runOnIdle { assertEquals(lines, saved) }
    }

    @Test
    fun singleLinePasteAndExternalValueChanges() = runComposeUiTest {
        var text by mutableStateOf("")
        var changes = 0
        setContent { Input(text, { changes++; text = it }, hint = "Hint", maxLength = 5) }
        onNodeWithText("Hint").assertExists()
        val editor = onNode(hasSetTextAction())
        editor.performTextReplacement("a\r\n\nb")
        runOnIdle { assertEquals("a b", text); text = "123456789" }
        editor.performTextReplacement("123456")
        runOnIdle { assertEquals("123456", text); assertEquals(2, changes) }
    }
}
