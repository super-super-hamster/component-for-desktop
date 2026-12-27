package com.hamster.destop.component

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.navigation.FileTreeIndex
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class FileTreeTest {
    private val file = FileTreeNode("f", "index.ts")
    private val sub = FileTreeNode("sub", "src", listOf(file))
    private val blocked = FileTreeNode("disabled", "locked", enabled = false)
    private val root = FileTreeNode("root", "apps", listOf(blocked, sub))
    private val empty = FileTreeNode("empty", "docs", emptyList())

    @Test
    fun idsMustBeUniqueEvenInCollapsedBranches() {
        assertFailsWith<IllegalArgumentException> { FileTreeIndex(listOf(root, file)) }
        val index = FileTreeIndex(listOf(root, file.copy(id = "second")))
        assertEquals(listOf("root", "second"), index.visible(emptySet()).map { it.node.id })
        assertEquals(listOf(0, 1, 1, 2, 0), index.visible(index.folders).map { it.depth })
    }

    @Test
    fun rowHintsAreCheckedAgainstTheRequestedExpansionSnapshot() {
        val index = FileTreeIndex(listOf(root, empty))
        val expanded = index.visible(index.folders)
        val last = expanded.last()
        val child = expanded[3]
        val collapsed = index.visible(emptySet())
        assertEquals(1, last.positionIn(collapsed))
        assertEquals(-1, child.positionIn(collapsed))
        assertEquals(4, last.positionIn(expanded))
        assertEquals(3, child.positionIn(expanded))
    }

    @Test
    fun arrowOnlyExpandsAndRestoresNestedBranches() = runComposeUiTest {
        lateinit var state: FileTreeState
        val events = mutableListOf<String>()
        setContent {
            state = rememberFileTreeState(initialSelectedId = "empty")
            FileTree(
                listOf(root, empty), state = state,
                onClick = { events.add(it.id) },
                onExpandedChange = { node, open -> events.add("${node.id}:$open") }
            )
        }
        onNodeWithContentDescription("展开 apps").performMouseInput { click() }
        onNodeWithText("docs").assertIsSelected()
        onNodeWithContentDescription("展开 docs").assertDoesNotExist()
        onNodeWithText("locked").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("src").performMouseInput { click() }.assertIsSelected()
        onNodeWithText("index.ts").assertIsDisplayed()
        onNodeWithContentDescription("折叠 apps").performClick()
        onNodeWithText("index.ts").assertDoesNotExist()
        onNodeWithContentDescription("展开 apps").performClick()
        onNodeWithText("index.ts").assertIsDisplayed()
        assertEquals("sub", state.selectedId)
        assertEquals(listOf("root:true", "sub:true", "sub", "root:false", "root:true"), events)
    }

    @Test
    fun keyboardSkipsDisabledNodesAndOpensFiles() = runComposeUiTest {
        val opened = mutableListOf<String>()
        setContent {
            FileTree(listOf(root, empty), expandOnClick = false, onDoubleClick = { opened.add(it.id) })
        }
        val apps = onNodeWithText("apps").performMouseInput { click() }
        apps.assertIsSelected()
        onNodeWithText("src").assertDoesNotExist()
        apps.performKeyInput { pressKey(Key.DirectionRight) }
        apps.performKeyInput { pressKey(Key.DirectionRight) }
        val src = onNodeWithText("src").assertIsSelected()
        src.performKeyInput { pressKey(Key.Enter) }
        src.performKeyInput { pressKey(Key.DirectionDown) }
        val leaf = onNodeWithText("index.ts").assertIsSelected()
        leaf.performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("f"), opened)
        leaf.performKeyInput { pressKey(Key.DirectionLeft) }
        src.assertIsSelected().performKeyInput { pressKey(Key.DirectionLeft) }
        leaf.assertDoesNotExist()
        src.performKeyInput { pressKey(Key.DirectionUp) }
        apps.assertIsSelected()
    }

    @Test
    fun fileClickDoubleClickAndContextMenuUseTheRightNode() = runComposeUiTest {
        val events = mutableListOf<String>()
        setContent {
            FileTree(
                listOf(file, blocked, empty), onClick = { events.add(it.id) },
                onDoubleClick = { events.add("open ${it.id}") },
                menuItems = { node ->
                    listOf(MenuItem("More", listOf(MenuItem("Copy") { events.add("copy ${node.id}") })))
                }
            )
        }
        val leaf = onNodeWithText("index.ts")
        leaf.performMouseInput { click() }
        leaf.assertIsSelected()
        mainClock.advanceTimeBy(550)
        leaf.performMouseInput { doubleClick() }
        onNodeWithText("locked").performMouseInput { rightClick() }
        onNodeWithText("More").assertDoesNotExist()
        onNodeWithText("docs").performMouseInput { rightClick() }
        onNodeWithText("More").performClick()
        onNodeWithText("Copy").performClick()
        assertEquals(listOf("f", "open f", "copy empty"), events)
    }

    @Test
    fun revealScrollsToHiddenDescendantAndDataChangesKeepValidIdsOnly() = runComposeUiTest {
        lateinit var state: FileTreeState
        val files = List(100) { FileTreeNode("id$it", "file$it") }
        var nodes by mutableStateOf(listOf(root, FileTreeNode("folder", "many", files)))
        setContent {
            state = rememberFileTreeState()
            FileTree(nodes, Modifier.height(108.dp), state)
        }
        runOnIdle { state.reveal("id95") }
        onNodeWithText("file95").assertIsDisplayed()
        assertNull(state.selectedId)
        runOnIdle {
            state.expandAll()
            state.select("f")
            state.reveal("f")
        }
        onNodeWithText("index.ts").assertIsSelected().assertIsDisplayed()
        runOnIdle { nodes = listOf(sub.copy(name = "renamed")) }
        onNodeWithText("index.ts").assertIsSelected()
        assertEquals(setOf("sub"), state.expandedIds)
        runOnIdle { nodes = listOf(empty) }
        onNodeWithText("docs").assertIsDisplayed()
        assertNull(state.selectedId)
        assertTrue(state.expandedIds.isEmpty())
    }

    @Test
    fun movingPastViewportScrollsOneRowAndSelectionCanBeCleared() = runComposeUiTest {
        val files = List(20) { FileTreeNode("id$it", "file$it") }
        lateinit var state: FileTreeState
        setContent {
            state = rememberFileTreeState()
            FileTree(files, Modifier.height(108.dp).testTag("tree"), state)
        }
        onNodeWithText("file2").performClick().assertIsSelected()
        onNodeWithTag("tree").performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("file3").assertIsSelected().assertIsDisplayed()
        assertEquals(1, state.listState.firstVisibleItemIndex)
        runOnIdle { state.clearSelection() }
        onNodeWithText("file3").assertIsNotSelected()
    }

    @Test
    fun slotsFollowExpansionAndOnlyTruncatedNamesShowTooltip() = runComposeUiTest {
        val name = "a-very-long-file-name-that-needs-a-tooltip.kt"
        setContent {
            FileTree(
                listOf(sub.copy(children = listOf(file.copy(name = name)))),
                Modifier.width(190.dp),
                iconContent = { _, expanded -> Text(if (expanded) "+" else "-") },
                trailingContent = { if (it.id == "f") Text("M") }
            )
        }
        onNodeWithText("src").performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(650)
        onAllNodesWithText("src").assertCountEquals(1)
        onNodeWithText("src").performClick()
        onNodeWithText("+").assertIsDisplayed()
        onNodeWithText("M").assertIsDisplayed()
        onNodeWithText(name, useUnmergedTree = true).performMouseInput { moveTo(center) }
        mainClock.advanceTimeBy(650)
        onAllNodesWithText(name).assertCountEquals(2)
    }
}
