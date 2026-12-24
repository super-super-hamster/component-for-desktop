package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import com.hamster.destop.component.parameter.FieldDefaults
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class FieldDismissTest {
    private val colors = FieldDefaults.colors(borderColor = Color.Red, focusedBorderColor = Color.Blue)
    private val field = Modifier.testTag("field")

    private fun ComposeUiTest.assertBorder(expected: Color) {
        val pixels = onNodeWithTag("field").captureToImage().toPixelMap()
        assertEquals(expected, pixels[pixels.width / 2, 0])
    }

    @Test
    fun searchDismissKeepsKeyboardButResetsBorder() = runComposeUiTest {
        var query by mutableStateOf("q")
        setContent {
            SearchInput(query, { query = it }, SearchState.Results("q", listOf("result")), {}, {}, field, colors = colors)
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performKeyInput { pressKey(Key.DirectionDown) }
        assertBorder(Color.Blue)
        editor.performKeyInput { pressKey(Key.Escape) }
        editor.assertIsFocused()
        assertBorder(Color.Red)
        editor.performClick()
        assertBorder(Color.Blue)
        editor.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("result").performMouseInput { click() }
        assertBorder(Color.Red)
        editor.performTextReplacement("typed")
        assertBorder(Color.Blue)
    }

    @Test
    fun outsideClickDismissesSearchResultsAndBorder() = runComposeUiTest {
        setContent {
            Box(Modifier.fillMaxSize().testTag("outside")) {
                SearchInput("q", {}, SearchState.Results("q", listOf("result")), {}, {}, field, colors = colors)
            }
        }
        onNodeWithContentDescription("搜索").performMouseInput { click() }
        onNodeWithText("result").assertExists()
        assertBorder(Color.Blue)
        onNodeWithTag("outside").performMouseInput { click(bottomRight) }
        onNodeWithText("result").assertDoesNotExist()
        assertBorder(Color.Red)
    }

    @Test
    fun selectDismissResetsBorder() = runComposeUiTest {
        setContent {
            Select(listOf("item"), selectedOption = null, onSelectionChange = {}, modifier = field, colors = colors)
        }
        onNodeWithText("请选择").requestFocus().performKeyInput { pressKey(Key.DirectionDown) }
        assertBorder(Color.Blue)
        onNodeWithText("item").performKeyInput { pressKey(Key.Escape) }
        onNodeWithText("item").assertDoesNotExist()
        assertBorder(Color.Red)
        onNodeWithText("请选择").performMouseInput { click() }
        onNodeWithText("item").performMouseInput { click() }
        assertBorder(Color.Red)
    }

    @Test
    fun finishingNumberEditResetsBorder() = runComposeUiTest {
        setContent { NumberSelect(123, {}, modifier = field, colors = colors) }
        onNodeWithText("123").performMouseInput { doubleClick() }
        assertBorder(Color.Blue)
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Enter) }
        assertBorder(Color.Red)
        onNodeWithText("123").performKeyInput { pressKey(Key.F2) }
        assertBorder(Color.Blue)
        onNode(hasSetTextAction()).performKeyInput { pressKey(Key.Escape) }
        assertBorder(Color.Red)
    }
}
