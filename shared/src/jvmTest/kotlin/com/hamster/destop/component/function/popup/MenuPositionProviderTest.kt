package com.hamster.destop.component.function.popup

import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.hamster.destop.component.function.PopupDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class MenuPositionProviderTest {
    private val anchor = IntRect(20, 10, 380, 290)
    private fun MenuPositionProvider.position() = calculatePosition(
        anchor, IntSize(400, 300), LayoutDirection.Ltr, IntSize(100, 80)
    )

    @Test
    fun flipsEachAxisAndUsesTheCorrespondingCorner() {
        fun check(point: IntOffset, expected: IntOffset, origin: TransformOrigin) {
            val provider = MenuPositionProvider(point, PopupDirection.Bottom, 4, true, IntOffset.Zero)
            assertEquals(expected, provider.position())
            assertEquals(origin, provider.transformOrigin)
        }
        check(IntOffset(10, 10), IntOffset(34, 24), TransformOrigin(0f, 0f))
        check(IntOffset(350, 10), IntOffset(266, 24), TransformOrigin(1f, 0f))
        check(IntOffset(10, 270), IntOffset(34, 196), TransformOrigin(0f, 1f))
        check(IntOffset(350, 270), IntOffset(266, 196), TransformOrigin(1f, 1f))
    }

    @Test
    fun respectsOffsetKeyboardAnchorAndExplicitDirection() {
        val keyboard = MenuPositionProvider(null, PopupDirection.Top, 4, true, IntOffset(10, -6))
        assertEquals(IntOffset(214, 60), keyboard.position())
        val fixed = MenuPositionProvider(IntOffset(5, 10), PopupDirection.Left, 4, false, IntOffset.Zero)
        assertEquals(IntOffset(0, 24), fixed.position())
        val nearRight = MenuPositionProvider(IntOffset(260, 20), PopupDirection.Right, 4, true, IntOffset(30, 0))
        assertEquals(IntOffset(206, 34), nearRight.position())
    }
}
