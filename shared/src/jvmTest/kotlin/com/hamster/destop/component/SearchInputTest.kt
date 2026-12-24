package com.hamster.destop.component

import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class SearchInputTest {
    private data class Match(val id: Int, val name: String)

    @Test
    fun groupsFollowFirstAppearanceAndHeadersAreNotActions() = runComposeUiTest {
        val items = listOf("B1", "blank", "A1", "B2", "missing", "A2")
        val selections = mutableListOf<String>()
        setContent {
            SearchInput(
                "q", {}, SearchState.Results("q", items), {}, { selections.add(it) },
                resultGroup = {
                    when (it) {
                        "blank" -> "  "
                        "missing" -> null
                        else -> it.take(1)
                    }
                },
                popupConfig = PopupConfig(size = PopupSize(maxHeight = 420.dp))
            )
        }
        onNodeWithContentDescription("搜索").performClick()
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertCountEquals(2)
        val order = listOf("B", "B1", "B2", "blank", "missing", "A", "A1", "A2")
        val positions = order.map { onNodeWithText(it).fetchSemanticsNode().boundsInRoot.top }
        assertTrue(positions.zipWithNext().all { (first, second) -> first < second })
        onNodeWithText("A").assertHasNoClickAction().performMouseInput { click() }
        onNodeWithText("A2").performMouseInput { click() }
        runOnIdle { assertEquals(listOf("A2"), selections) }
    }

    @Test
    fun arrowsScrollInGroupedOrderAndSkipDisabledResults() = runComposeUiTest {
        val items = listOf("B1", "A1", "C1", "B2", "A2", "C2")
        val selections = mutableListOf<String>()
        setContent {
            SearchInput(
                "q", {}, SearchState.Results("q", items), { error("Unexpected search") }, { selections.add(it) },
                resultGroup = { it.take(1) }, resultEnabled = { it != "A1" },
                popupConfig = PopupConfig(size = PopupSize(maxHeight = 100.dp))
            )
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick()
        for (label in listOf("B1", "B2", "A2", "C1")) {
            editor.performKeyInput { pressKey(Key.DirectionDown) }
            onNodeWithText(label).assertIsDisplayed().assertIsSelected()
        }
        editor.performKeyInput { pressKey(Key.DirectionUp) }
        onNodeWithText("A2").assertIsDisplayed().assertIsSelected()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(listOf("A2"), selections) }
    }

    @Test
    fun regroupingKeepsHighlightedKeyAndUsesNewDisplayOrder() = runComposeUiTest {
        var grouped by mutableStateOf(false)
        val items = listOf(Match(1, "A1"), Match(2, "B1"), Match(3, "A2"))
        var selected: Match? = null
        setContent {
            SearchInput(
                "q", {}, SearchState.Results("q", items), {}, { selected = it },
                resultGroup = { if (grouped) it.name.take(1) else null },
                resultKey = { it.id }, resultLabel = { it.name },
                resultContent = { item, _ -> Text(item.name) }
            )
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.DirectionDown) }
        onNodeWithText("B1").assertIsSelected()
        runOnIdle { grouped = true }
        onNodeWithText("B").assertIsDisplayed()
        onNodeWithText("B1").assertIsSelected()
        editor.performKeyInput { pressKey(Key.DirectionUp) }
        onNodeWithText("A2").assertIsSelected()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(items[2], selected) }
    }

    @Test
    fun enterSearchesAndRightButtonClearsWithoutSubmitting() = runComposeUiTest {
        var query by mutableStateOf(" test ")
        val searches = mutableListOf<String>()
        val edits = mutableListOf<String>()
        setContent {
            SearchInput(
                query, { query = it; edits.add(it) }, SearchState.Results("test", listOf("Match")),
                onSearch = { searches.add(it) }, onResultSelected = { error("Unexpected selection") }
            )
        }
        val editor = onNode(hasSetTextAction())
        val search = onNodeWithContentDescription("搜索")
        val clear = onNodeWithContentDescription("清除内容")
        val bounds = editor.fetchSemanticsNode().boundsInRoot
        assertTrue(search.fetchSemanticsNode().boundsInRoot.right <= bounds.left)
        assertTrue(clear.fetchSemanticsNode().boundsInRoot.left >= bounds.right)
        editor.performClick().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Match").assertExists()
        editor.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("Match").assertIsSelected()
        clear.performMouseInput { click() }
        onNodeWithText("Match").assertDoesNotExist()
        editor.assertIsFocused()
        clear.assertIsNotEnabled()
        search.assertIsNotEnabled()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle {
            assertEquals(listOf("test"), searches)
            assertEquals(listOf(""), edits)
        }
        editor.performTextInput("新关键词")
        editor.performKeyInput { pressKey(Key.NumPadEnter) }
        runOnIdle { assertEquals(listOf("test", "新关键词"), searches) }
    }

    @Test
    fun clearButtonCanBeHiddenAndRespectsReadOnlyAndDisabledStates() = runComposeUiTest {
        var visible by mutableStateOf(false)
        var readOnly by mutableStateOf(false)
        var enabled by mutableStateOf(true)
        setContent {
            SearchInput<String>(
                "query", { error("Unexpected edit") }, SearchState.Idle, {}, {},
                showClearButton = visible, readOnly = readOnly, enabled = enabled,
                searchButtonContent = { Text("查找") }
            )
        }
        val clear = onNodeWithContentDescription("清除内容")
        clear.assertDoesNotExist()
        val search = onNodeWithText("查找").fetchSemanticsNode().boundsInRoot
        assertTrue(search.right <= onNode(hasSetTextAction()).fetchSemanticsNode().boundsInRoot.left)
        runOnIdle { visible = true; readOnly = true }
        clear.assertIsNotEnabled().performMouseInput { click() }
        runOnIdle { readOnly = false; enabled = false }
        clear.assertIsNotEnabled().performMouseInput { click() }
        runOnIdle { enabled = true }
        clear.assertIsEnabled()
    }

    @Test
    fun highlightFollowsKeyWhenResultsReorder() = runComposeUiTest {
        var results by mutableStateOf(listOf(Match(1, "Old"), Match(2, "Second")))
        var chosen: Match? = null
        setContent {
            SearchInput(
                query = "q", onQueryChange = {}, state = SearchState.Results("q", results),
                onSearch = {}, onResultSelected = { chosen = it },
                resultKey = { it.id }, resultLabel = { it.name }
            )
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("Old").assertIsSelected()
        runOnIdle { results = listOf(Match(2, "Second"), Match(1, "New")) }
        onNodeWithText("New").assertIsSelected()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(Match(1, "New"), chosen) }
    }

    @Test
    fun buttonSearchKeepsFocusAndEnterOnlySelectsHighlightedRow() = runComposeUiTest {
        var query by mutableStateOf(" test ")
        var state by mutableStateOf<SearchState<String>>(SearchState.Idle)
        val searches = mutableListOf<String>()
        val selections = mutableListOf<String>()
        setContent {
            SearchInput(
                query, { query = it }, state,
                onSearch = {
                    searches.add(it)
                    state = SearchState.Results(it, listOf("One", "disabled", "Three"))
                },
                onResultSelected = { selections.add(it) },
                resultEnabled = { it != "disabled" },
                resultContent = { item, _ -> SearchResultItem(item, subtitle = "Description") },
                popupConfig = PopupConfig(size = PopupSize(280.dp, 200.dp))
            )
        }
        onNodeWithContentDescription("搜索").performMouseInput { click() }
        onNodeWithText("disabled").assertIsNotEnabled()
        onNode(hasScrollAction() and !hasSetTextAction()).assertWidthIsEqualTo(280.dp)
        val editor = onNode(hasSetTextAction())
        editor.assertIsFocused().performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("One").assertIsSelected()
        editor.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("Three").assertIsSelected()
        editor.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Three").assertDoesNotExist()
        runOnIdle {
            assertEquals(listOf("test"), searches)
            assertEquals(listOf("Three"), selections)
            assertEquals(" test ", query)
        }
        editor.performKeyInput { pressKey(Key.DirectionUp) }
        onNodeWithText("Three").assertIsSelected()
        onNodeWithText("One").performMouseInput { click() }
        runOnIdle { assertEquals(listOf("Three", "One"), selections) }
    }

    @Test
    fun staleAndDismissedResultsStayHidden() = runComposeUiTest {
        var query by mutableStateOf("A")
        var state by mutableStateOf<SearchState<String>>(SearchState.Idle)
        var searches = 0
        setContent {
            SearchInput(query, { query = it }, state,
                onSearch = { searches++; state = SearchState.Loading(it) },
                onResultSelected = {})
        }
        val editor = onNode(hasSetTextAction())
        editor.performClick().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("搜索中…").assertExists()
        editor.performKeyInput { pressKey(Key.Enter) }
        runOnIdle { assertEquals(1, searches) }
        editor.performTextReplacement("B")
        runOnIdle { state = SearchState.Results("A", listOf("stale")) }
        onNodeWithText("stale").assertDoesNotExist()
        runOnIdle { state = SearchState.Results("B", emptyList()) }
        onNodeWithText("未找到匹配结果").assertExists()
        editor.performKeyInput { pressKey(Key.Escape) }
        runOnIdle { state = SearchState.Results("B", listOf("late")) }
        onNodeWithText("late").assertDoesNotExist()
    }
}
