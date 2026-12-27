package com.hamster.destop.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.interaction.platformShortcutLabel
import com.hamster.destop.component.function.navigation.FileTreeIndex
import com.hamster.destop.component.parameter.*
import kotlin.test.*

@OptIn(ExperimentalTestApi::class)
class DesktopInteractionTest {
    @Test
    fun selectedCheckboxKeepsFocusOutsideItsFill() = runComposeUiTest {
        val style = ComponentStyle(highContrast = true, reduceMotion = true)
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides style) {
                Box(Modifier.testTag("outer").padding(8.dp)) {
                    CheckBox(true, {}, Modifier.testTag("check"))
                }
            }
        }
        onNodeWithTag("check").requestFocus().assertIsFocused()
        val pixels = onNodeWithTag("outer").captureToImage().toPixelMap()
        assertEquals(style.accent, pixels[pixels.width / 2, 5])
    }

    @Test
    fun defaultSliderIndicatorContrastsWithTheTrackAtZero() = runComposeUiTest {
        var value by mutableFloatStateOf(0f)
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(reduceMotion = true)) {
                Slider(value, { value = it }, Modifier.testTag("slider"),
                    trackColor = Color.White, fillColor = Color.Black)
            }
        }
        val slider = onNodeWithTag("slider").requestFocus()
        val start = slider.captureToImage().toPixelMap()
        assertEquals(Color.Black, start[7, start.height / 2])
        slider.performKeyInput { pressKey(Key.MoveEnd) }
        val end = slider.captureToImage().toPixelMap()
        assertEquals(Color.White, end[end.width - 8, end.height / 2])
    }

    @Test
    fun manualTabsMoveFocusBeforeChangingTheSelection() = runComposeUiTest {
        var selected by mutableIntStateOf(0)
        setContent {
            Tabs(selected, { selected = it }, selectOnFocus = false) {
                tab { Text("first") }
                tab(enabled = false) { Text("skip") }
                tab { Text("last") }
            }
        }
        onNodeWithText("first").requestFocus().performKeyInput { pressKey(Key.DirectionRight) }
        onNodeWithText("first").assertIsSelected()
        onNodeWithText("last").assertIsFocused().assertIsNotSelected().performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("last").assertIsSelected()
    }

    @Test
    fun keyboardTooltipDismissesWithoutMovingFocus() = runComposeUiTest {
        setContent {
            Tooltip("Help", delayMillis = 10) {
                Button(onClick = {}) { Text("target") }
            }
        }
        val target = onNodeWithText("target")
        target.requestFocus()
        mainClock.advanceTimeBy(500)
        onNodeWithText("Help").assertIsDisplayed()
        target.performKeyInput { pressKey(Key.Escape) }
        mainClock.advanceTimeBy(500)
        onNodeWithText("Help").assertDoesNotExist()
        target.assertIsFocused()
    }

    @Test
    fun lightDarkAndIncreasedContrast() {
        fun contrast(a: Color, b: Color): Float {
            val x = a.luminance()
            val y = b.luminance()
            return (maxOf(x, y) + 0.05f) / (minOf(x, y) + 0.05f)
        }
        for (dark in listOf(false, true)) for (high in listOf(false, true)) {
            val style = ComponentStyle(dark, high)
            for (background in listOf(style.surface, style.panel, style.hover)) {
                for (text in listOf(style.text, style.secondary, style.danger)) {
                    assertTrue(contrast(text, background) >= 4.5f, "$style $background $text")
                }
            }
            assertTrue(contrast(style.outline, style.surface) >= 3f)
            assertTrue(contrast(style.accent, style.track) >= 3f)
        }
        assertEquals(Color.Magenta, FieldDefaults.colors(errorBorderColor = Color.Magenta).errorTextColor)
        assertEquals("⌘", platformShortcutLabel("Meta", true))
        assertEquals("⌃", platformShortcutLabel("Ctrl", true))
        assertEquals("Ctrl", platformShortcutLabel("Ctrl", false))
    }

    @Test
    fun hiddenFileUsesNearestVisibleParentForKeyboardAndMenu() = runComposeUiTest {
        val rows = listOf(FileTreeNode("first", "first"),
            FileTreeNode("a", "a", listOf(FileTreeNode("b", "b", listOf(FileTreeNode("f", "file"))))),
            FileTreeNode("last", "last"))
        lateinit var state: FileTreeState
        setContent {
            state = rememberFileTreeState(setOf("a", "b"), "f")
            FileTree(rows, Modifier.testTag("tree"), state, menuItems = { listOf(MenuItem("Open ${it.name}") {}) })
        }
        onNodeWithContentDescription("折叠 a").performClick()
        assertEquals("f", state.selectedId)
        val tree = onNodeWithTag("tree")
        tree.performKeyInput { keyDown(Key.ShiftLeft); pressKey(Key.F10); keyUp(Key.ShiftLeft) }
        onNodeWithText("Open a").assertIsDisplayed().performKeyInput { pressKey(Key.Escape) }
        tree.assertIsFocused()
        onNodeWithContentDescription("展开 a").performClick()
        onNodeWithText("file").assertIsSelected()
        runOnIdle { state.collapseSubtree("a") }
        tree.performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("last").assertIsSelected()
        runOnIdle { state.expandSubtree("a") }
        onNodeWithText("file").assertIsDisplayed().assertIsNotSelected()
    }

    @Test
    fun branchSelectionAndNavigationOnLargeTree() {
        val roots = List(100) { i ->
            FileTreeNode("p$i", "dir", List(99) { FileTreeNode("$i-$it", "file") })
        }
        val index = FileTreeIndex(roots)
        assertEquals(10000, index.visible(index.folders).size)
        assertEquals(setOf("p42"), index.branch("p42"))
        assertEquals("p42", index.visibleId("42-98", emptySet()))
        assertEquals("42-98", index.visibleId("42-98", setOf("p42")))
    }

    @Test
    fun mixedStateHasOneActionAndOneAccessibleRow() = runComposeUiTest {
        var state by mutableStateOf(ToggleableState.Indeterminate)
        var changes = 0
        setContent {
            CheckItem("All", state, { state = ToggleableState(it); changes++ })
        }
        val row = onNodeWithText("All")
        row.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Indeterminate))
        onAllNodes(isToggleable(), useUnmergedTree = true).assertCountEquals(1)
        row.performClick().assertIsOn()
        row.performClick().assertIsOff()
        assertEquals(2, changes)
    }

    @Test
    fun confirmAndEnterShareValidationAndPendingGuard() = runComposeUiTest {
        var submitting by mutableStateOf(false)
        val values = mutableListOf<String>()
        setContent {
            InputDialog(
                onDismissRequest = {}, submitting = submitting,
                validate = { if (it.isBlank()) "Required" else null },
                onConfirm = { values.add(it); submitting = true }
            )
        }
        val editor = onNode(hasSetTextAction())
        editor.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("Required").assertExists()
        onNodeWithText("确认").performClick()
        editor.assertIsFocused().performTextInput("valid")
        onNodeWithText("Required").assertDoesNotExist()
        assertTrue(values.isEmpty())
        editor.performKeyInput { pressKey(Key.Enter) }
        onNodeWithText("确认").assertIsNotEnabled().performMouseInput { click() }
        onNodeWithText("valid").performKeyInput { pressKey(Key.Enter) }
        assertEquals(listOf("valid"), values)
    }

    @Test
    fun selectStartsAtActiveChoiceAndNumberRespondsToArrows() = runComposeUiTest {
        var value by mutableStateOf(5)
        var selected by mutableStateOf("B")
        setContent {
            Column {
                SelectButton(listOf("A", "B", "C"), selectedOption = selected,
                    onSelectionChange = { selected = it }) { Text("open") }
                NumberSelect(value, { value = it }, step = 2)
            }
        }
        onNodeWithText("open").performClick()
        onNodeWithText("B").performKeyInput { pressKey(Key.DirectionDown); pressKey(Key.Enter) }
        onNodeWithText("C").assertDoesNotExist()
        assertEquals("C", selected)
        onNodeWithText("5").performMouseInput { click() }
        mainClock.advanceTimeBy(600)
        onNodeWithText("5").performKeyInput { pressKey(Key.DirectionUp) }
        onNodeWithText("7").performKeyInput { pressKey(Key.DirectionDown) }
        onNodeWithText("5").assertExists()
    }

    @Test
    fun autoBreadcrumbPreservesPositionsForDuplicateLabels() = runComposeUiTest {
        var clicked = 0
        setContent {
            Breadcrumb(listOf("Root", "Same", "Same", "Long directory", "Last"), { clicked = it },
                Modifier.width(168.dp), fitWidth = true)
        }
        onNodeWithText("Last").assertIsDisplayed()
        onNodeWithText("…").performClick()
        onAllNodesWithText("Same")[1].performClick()
        assertEquals(3, clicked)
    }

    @Test
    fun passwordIgnoresCompletionAndHidesOnFocusExit() = runComposeUiTest {
        setContent {
            Column {
                Input("secret", { error("unexpected edit") }, isPassword = true, supplementaryText = "123")
                Input("next", {})
            }
        }
        onNodeWithContentDescription("显示密码").performClick()
        onNodeWithContentDescription("隐藏密码").assertExists()
        onAllNodes(hasSetTextAction())[0].performKeyInput { pressKey(Key.Tab) }
        onNodeWithText("next").performClick()
        onNodeWithContentDescription("显示密码").assertExists()
    }

    @Test
    fun reducedMotionKeepsLoadingSemanticsWithoutSkeletonClock() = runComposeUiTest {
        lateinit var state: SkeletonState
        setContent {
            CompositionLocalProvider(LocalComponentStyle provides ComponentStyle(dark = true, reduceMotion = true)) {
                state = rememberSkeletonState()
                Column {
                    ImageSkeleton(state = state, announceLoading = false)
                    TextSkeleton(state = state)
                    LinearProgress()
                }
            }
        }
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo)).assertCountEquals(2)
        runOnIdle { assertFalse(state.isPlaying) }
    }
}
