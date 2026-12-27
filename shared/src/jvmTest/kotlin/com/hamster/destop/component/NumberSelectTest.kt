package com.hamster.destop.component

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.field.decimalRules
import com.hamster.destop.component.function.field.integerRules
import com.hamster.destop.component.parameter.PopupSize
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class NumberSelectTest {
    @Test
    fun validatesConfigurationAndRejectsLossyOrMalformedInput() {
        assertFailsWith<IllegalArgumentException> { integerRules(4..1, 1) }
        assertFailsWith<IllegalArgumentException> { integerRules(null, 0) }
        assertFailsWith<IllegalArgumentException> { decimalRules(null, 0.001, 2) }
        assertFailsWith<IllegalArgumentException> { decimalRules(0.0..Double.POSITIVE_INFINITY, 1.0, 2) }
        val decimals = decimalRules(null, 0.1, 2)
        for (bad in listOf("", "-", "4.999", "1,000", "1e2", "NaN", "Infinity", "9007199254740993")) {
            assertNotNull(decimals.evaluate(bad).error, bad)
        }
        assertEquals("0.00", decimals.format(-0.0))
        assertEquals(12.0, decimals.evaluate("12.").value)
        val ints = integerRules(null, 20)
        assertEquals(Int.MAX_VALUE, ints.evaluate("2147483646", 1).value)
        assertEquals(Int.MIN_VALUE, ints.evaluate("-2147483646", -1).value)
        assertNotNull(ints.evaluate("2147483648").error)
    }

    @Test
    fun externalReplacementCancelsDraftWithoutCommit() = runComposeUiTest {
        var number by mutableStateOf(5)
        setContent { NumberSelect(number, { error("Unexpected commit") }) }
        onNodeWithText("5").performMouseInput { doubleClick() }
        onNode(hasSetTextAction()).performTextReplacement("6")
        runOnIdle { number = 10 }
        onNodeWithText("10").assertExists()
        onNode(hasSetTextAction()).assertDoesNotExist()
    }

    @Test
    fun exactDecimalStepsAndClampedIntegerBoundary() = runComposeUiTest {
        var amount by mutableStateOf(0.0)
        var quantity by mutableStateOf(9)
        setContent {
            Column {
                NumberSelect(amount, { amount = it }, step = 0.1)
                NumberSelect(quantity, { quantity = it }, range = 0..10, step = 3)
            }
        }
        val buttons = onAllNodesWithContentDescription("增加")
        repeat(10) { buttons[0].performClick() }
        onNodeWithText("1.00").assertExists()
        buttons[1].performClick().assertIsNotEnabled()
        runOnIdle { assertEquals(1.0, amount); assertEquals(10, quantity) }
    }

    @Test
    fun doubleClickValidatesBeforeEnterAndEscapeDiscards() = runComposeUiTest {
        var number by mutableStateOf(1.0)
        val changes = mutableListOf<Double>()
        setContent {
            NumberSelect(number, { changes.add(it); number = it }, range = -2.0..2.0, step = 0.05)
        }
        onNodeWithText("1.00").performMouseInput { doubleClick() }
        val edit = onNode(hasSetTextAction())
        edit.performTextReplacement("2.345")
        edit.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("最多保留 2 位小数").assertExists()
        edit.assertIsFocused().performTextReplacement("3")
        edit.performKeyInput { pressKey(Key.Enter) }
        edit.assertIsFocused().performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("1.00").assertExists()
        runOnIdle { assertTrue(changes.isEmpty()) }
        onNodeWithText("1.00").performKeyInput { pressKey(Key.F2) }
        edit.performTextReplacement("-.5")
        edit.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("-0.50").assertExists()
        runOnIdle { assertEquals(listOf(-0.5), changes) }
    }

    @Test
    fun stepWhileEditingCommitsOnceAndBlurDiscardsInvalidDraft() = runComposeUiTest {
        var number by mutableStateOf(1)
        val changes = mutableListOf<Int>()
        setContent {
            Column {
                NumberSelect(number, { changes.add(it); number = it })
                Input("Other", {})
            }
        }
        onNodeWithText("1").performMouseInput { doubleClick() }
        onNodeWithText("1").performTextReplacement("7")
        onNodeWithContentDescription("增加").performMouseInput { click() }
        onNodeWithText("8").performMouseInput { doubleClick() }
        onNodeWithText("8").performTextReplacement("abc")
        onNodeWithText("Other").performClick()
        onNodeWithText("8").assertExists()
        onNodeWithText("请输入有效整数").assertExists()
        runOnIdle { assertEquals(listOf(8), changes) }
    }
}
