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
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class SelectTest {
    @Test
    fun downOpensAndEnterSelectsFirstAvailableItem() = runComposeUiTest {
        var selected by mutableStateOf<String?>(null)
        setContent {
            Select(listOf("One", "Two"), selected, { selected = it }, optionEnabled = { it != "One" })
        }
        onNodeWithText("请选择").requestFocus().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("Two").performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("One").assertDoesNotExist()
        runOnIdle { assertEquals("Two", selected) }
    }

    @Test
    fun emptySelectionsSkipKeysAndMatchingStopsAfterLastHit() = runComposeUiTest {
        val options = List(10_000) { "item-$it" }
        var emptyCalls = 0
        var lastVisited = -1
        setContent {
            Column {
                Select(options, selectedOption = null, onSelectionChange = {}, optionKey = { emptyCalls++; it })
                Select(options, selectedOptions = emptySet(), onSelectionChange = {}, optionKey = { emptyCalls++; it })
                Select(options, selectedOptions = setOf("item-2", "item-0"), onSelectionChange = {},
                    optionKey = {
                        lastVisited = maxOf(lastVisited, it.substringAfter('-').toInt())
                        it
                    })
            }
        }
        onNodeWithText("item-0、item-2").assertExists()
        runOnIdle {
            assertEquals(0, emptyCalls)
            assertEquals(2, lastVisited)
        }
    }

    private data class City(val id: Int, val name: String)

    @Test
    fun keyboardSkipsDisabledRowsAndRefreshesByKey() = runComposeUiTest {
        var selected by mutableStateOf<City?>(null)
        var rows by mutableStateOf(listOf(City(1, "A"), City(2, "B"), City(3, "C")))
        var calls = 0
        setContent {
            Select(rows, selected, { selected = it; calls++ }, optionKey = { it.id },
                optionLabel = { it.name }, optionEnabled = { it.id != 2 }, hint = "Choose")
        }
        onNodeWithText("Choose").performClick()
        onNodeWithText("B").assertIsNotEnabled()
        onNodeWithText("A").performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
        onNodeWithText("Choose").assertDoesNotExist()
        runOnIdle {
            assertEquals(3, selected?.id)
            rows = listOf(City(3, "Updated"))
        }
        onNodeWithText("Updated").assertExists()
        runOnIdle { assertEquals(1, calls) }
    }

    @Test
    fun removedHighlightDoesNotSelectADifferentOptionOnEnter() = runComposeUiTest {
        var rows by mutableStateOf(listOf("A", "B", "C"))
        var picked: String? = null
        setContent {
            Select(rows, selectedOption = null, onSelectionChange = { picked = it })
        }
        onNodeWithText("请选择").performClick()
        onNodeWithText("A").performKeyInput { pressKey(Key.DirectionDown) }
        runOnIdle { rows = listOf("A", "C") }
        onNodeWithText("A").performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertNull(picked) }
        onNodeWithText("A").performKeyInput { pressKey(Key.DirectionUp); pressKey(Key.Enter) }
        runOnIdle { assertEquals("C", picked) }
    }

    @Test
    fun multiSelectRetainsMissingOptionsAndClosesOnEscape() = runComposeUiTest {
        var selected by mutableStateOf(setOf("missing"))
        setContent { Select(listOf("a", "b"), selectedOptions = selected, onSelectionChange = { selected = it }) }
        onNodeWithText("missing").performClick()
        onNodeWithText("b").performClick()
        onNodeWithText("a").performClick()
        onNodeWithText("a").assertIsOn().performKeyInput { pressKey(Key.Escape) }
        runOnIdle { assertEquals(setOf("a", "b", "missing"), selected) }
        onNodeWithText("a、b、missing").assertExists()
    }
}
