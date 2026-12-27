package com.hamster.destop.component

import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.*
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class InputOTPTest {
    private val gray = gray5Light
    private val blue = controlAccent
    private val red = errorLabel

    private fun SemanticsNodeInteraction.assertBorders(colors: List<Color>) {
        val pixels = captureToImage().toPixelMap()
        colors.forEachIndexed { index, color ->
            assertEquals(color, pixels[20 + 48 * index, 0], "Cell $index")
        }
    }

    @Test
    fun focusAdvancesAndErrorOverridesAllCells() = runComposeUiTest {
        var text by mutableStateOf("")
        var error by mutableStateOf(false)
        setContent {
            InputOTP(text, { text = it }, length = 4, inputType = OTPInputType.Digits, isError = error)
        }
        val editor = onNode(hasSetTextAction())
        editor.assertWidthIsEqualTo(184.dp).assertHeightIsEqualTo(40.dp)
        editor.assertBorders(listOf(gray, gray, gray, gray))
        editor.performMouseInput { click() }
        editor.assertIsFocused().assertBorders(listOf(blue, gray, gray, gray))
        editor.performTextInput("0")
        editor.assertBorders(listOf(gray, blue, gray, gray))
        editor.performTextInput("a")
        editor.performTextInput("3")
        editor.assertBorders(listOf(gray, gray, blue, gray))
        runOnIdle { assertEquals("03", text); error = true }
        editor.assertBorders(listOf(red, red, red, red))
        runOnIdle { error = false }
        editor.performKeyInput { pressKey(Key.Backspace) }
        editor.assertBorders(listOf(gray, blue, gray, gray))
        runOnIdle { assertEquals("0", text) }
    }

    @Test
    fun pasteEditingAndExternalResetPreserveOneCharacterPerCell() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent { InputOTP(text, { text = it }, length = 4, inputType = OTPInputType.Letters) }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextInput("7")
        editor.performTextInput("aBCde")
        runOnIdle { assertEquals("aBCd", text) }
        editor.performMouseInput { click(Offset(68f, centerY)) }
        editor.performTextInput("z")
        runOnIdle { assertEquals("azCd", text) }
        editor.performTextInput("w")
        runOnIdle { assertEquals("azwd", text); text = "" }
        editor.assertBorders(listOf(blue, gray, gray, gray))
        editor.performTextInput("Y")
        runOnIdle { assertEquals("Y", text) }
    }

    @Test
    fun passwordDisplaysOnlyStarsAndReturnsOriginalCode() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent { InputOTP(text, { text = it }, length = 3, isPassword = true) }
        val editor = onNode(hasSetTextAction())
        editor.assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Password))
        editor.performClick().performTextInput("a2B")
        runOnIdle { assertEquals("a2B", text) }
        onAllNodesWithText("*", useUnmergedTree = true).assertCountEquals(3)
        val pixels = editor.captureToImage().toPixelMap()
        for (y in 6..33) for (x in 6..33) {
            assertEquals(pixels[x, y], pixels[x + 48, y])
        }
    }

    @Test
    fun unrestrictedInputCountsGraphemesAndRejectsOverflow() = runComposeUiTest {
        var text by mutableStateOf("")
        setContent { InputOTP(text, { text = it }, length = 3) }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performTextInput("中👨‍👩‍👧‍👦")
        editor.assertBorders(listOf(gray, gray, blue))
        editor.performTextInput("e\u0301")
        editor.performTextInput("!")
        runOnIdle { assertEquals("中👨‍👩‍👧‍👦e\u0301", text) }
    }

    @Test
    fun noBlinkingCaretAndDisabledStateDoesNotAcceptInput() = runComposeUiTest {
        var enabled by mutableStateOf(true)
        setContent {
            InputOTP("", { error("Unexpected input") }, Modifier.testTag("otp"), enabled = enabled)
        }
        val field = onNodeWithTag("otp")
        field.performMouseInput { click() }.assertIsFocused()
        mainClock.autoAdvance = false
        val before = field.captureToImage().toPixelMap()
        mainClock.advanceTimeBy(550)
        val after = field.captureToImage().toPixelMap()
        // 检查每格内部，避免边缘抗锯齿的亚像素舍入差异。
        for (cell in 0 until 6) for (x in 8..31) for (y in 8..31) {
            assertEquals(gray, before[cell * 48 + x, y], "before: $cell ($x,$y)")
            assertEquals(gray, after[cell * 48 + x, y], "after: $cell ($x,$y)")
        }
        mainClock.autoAdvance = true
        runOnIdle { enabled = false }
        field.assertIsNotEnabled().performMouseInput { click() }
        field.assert(!isFocused()).assert(!hasSetTextAction())
    }

    @Test
    fun rejectedEditsAreRestoredEvenWhenTheSameCodeIsTypedAgain() = runComposeUiTest {
        val attempts = mutableListOf<String>()
        setContent { InputOTP("", { attempts.add(it) }) }
        val editor = onNode(hasSetTextAction())
        editor.performClick()
        repeat(2) {
            editor.performTextInput("0")
            editor.assertTextEquals("")
        }
        runOnIdle { assertEquals(listOf("0", "0"), attempts) }
    }
}
