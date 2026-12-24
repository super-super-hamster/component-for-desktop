package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class PopoverTest {
    @Test
    fun arbitraryContentStaysOpenAndCanDismissOrClickOutside() = runComposeUiTest {
        setContent {
            Box(Modifier.fillMaxSize().testTag("page"), contentAlignment = Alignment.Center) {
                Popover(anchor = { open -> Button(onClick = open) { Text("Open") } }) {
                    var count by remember { mutableIntStateOf(0) }
                    Button(onClick = { count++ }) { Text("Count $count") }
                    Button(onClick = dismiss) { Text("Close") }
                }
            }
        }
        val open = onNodeWithText("Open")
        val close = onNodeWithText("Close")
        close.assertDoesNotExist()
        open.performMouseInput { click() }
        onNodeWithText("Count 0").performMouseInput { click() }
        onNodeWithText("Count 1").assertIsDisplayed()
        close.performClick()
        close.assertDoesNotExist()
        open.performClick()
        onNodeWithTag("page").performMouseInput { click(topLeft) }
        close.assertDoesNotExist()
        open.performClick()
        close.performKeyInput { pressKey(Key.Escape) }
        close.assertDoesNotExist()
    }

    @Test
    fun externalStateAndPopupConfigAreRespected() = runComposeUiTest {
        var expanded by mutableStateOf(false)
        var dismissed = 0
        setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Popover(
                    expanded, { expanded = false; dismissed++ },
                    popupConfig = PopupConfig(direction = PopupDirection.Top, size = PopupSize(180.dp)),
                    anchor = { Button(onClick = { expanded = true }) { Text("Anchor") } }
                ) { Text("Inside", Modifier.fillMaxWidth()) }
            }
        }
        val anchor = onNodeWithText("Anchor")
        anchor.performClick()
        val content = onNodeWithText("Inside")
        val box = content.fetchSemanticsNode().boundsInWindow
        val target = anchor.fetchSemanticsNode().boundsInWindow
        with(density) {
            // 面板宽度 180.dp，内边距 12.dp，锚点与面板间距 6.dp。
            assertEquals(156.dp.toPx(), box.width, 1f)
            assertEquals(target.top - 18.dp.toPx(), box.bottom, 1f)
        }
        content.performKeyInput { pressKey(Key.Escape) }
        content.assertDoesNotExist()
        runOnIdle { assertEquals(1, dismissed) }
    }

    @Test
    fun escapeCancelsRecordingBeforeDismissingPopover() = runComposeUiTest {
        setContent {
            Popover(anchor = { open -> Button(onClick = open) { Text("Open") } }) {
                ShortcutInput("F1", { error("Unexpected change") })
            }
        }
        onNodeWithText("Open").performClick()
        val field = onNodeWithText("F1")
        field.performClick()
        onNodeWithText("请按下快捷键").performKeyInput { pressKey(Key.Escape) }
        field.assertIsDisplayed().performKeyInput { pressKey(Key.Escape) }
        field.assertDoesNotExist()
    }
}
