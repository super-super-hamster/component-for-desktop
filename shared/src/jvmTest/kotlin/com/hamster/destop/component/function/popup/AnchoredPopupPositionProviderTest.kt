package com.hamster.destop.component.function.popup

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import com.hamster.destop.component.function.PopupDirection
import kotlin.test.Test
import kotlin.test.assertEquals

class AnchoredPopupPositionProviderTest {
    private fun position(
        direction: PopupDirection,
        anchor: IntRect = IntRect(180, 140, 220, 160),
        autoFlip: Boolean = true,
        offset: IntOffset = IntOffset.Zero,
        expectedDirection: PopupDirection = direction
    ): IntOffset {
        val provider = AnchoredPopupPositionProvider(direction, 6, autoFlip, offset)
        val result = provider.calculatePosition(anchor, IntSize(400, 300), LayoutDirection.Ltr, IntSize(100, 80))
        assertEquals(expectedDirection, provider.actualDirection)
        return result
    }

    @Test
    fun centersOnAnchorWithGap() {
        assertEquals(IntOffset(150, 54), position(PopupDirection.Top))
        assertEquals(IntOffset(150, 166), position(PopupDirection.Bottom))
        assertEquals(IntOffset(74, 110), position(PopupDirection.Left))
        assertEquals(IntOffset(226, 110), position(PopupDirection.Right))
    }

    @Test
    fun offsetsUseWindowAxesInEveryDirection() {
        val offset = IntOffset(12, -8)
        for (direction in PopupDirection.entries) {
            assertEquals(position(direction) + offset, position(direction, offset = offset))
        }
    }

    @Test
    fun offsetAffectsFlipAndIsClampedToWindow() {
        val offset = IntOffset(-200, 60)
        assertEquals(
            IntOffset(0, 114),
            position(PopupDirection.Bottom, offset = offset, expectedDirection = PopupDirection.Top)
        )
        assertEquals(
            IntOffset(0, 220),
            position(PopupDirection.Bottom, autoFlip = false, offset = offset)
        )
    }

    @Test
    fun panelCanShrinkIntoTheLargerSideWithoutFlippingBack() {
        val provider = AnchoredPopupPositionProvider(PopupDirection.Bottom, 6, true)
        val anchor = IntRect(80, 140, 180, 180)
        val window = IntSize(340, 260)
        provider.calculatePosition(anchor, window, LayoutDirection.Ltr, IntSize(200, 240))
        assertEquals(PopupDirection.Top, provider.actualDirection)
        assertEquals(IntSize(340, 134), provider.availableSize)
        val point = provider.calculatePosition(anchor, window, LayoutDirection.Ltr, IntSize(200, 134))
        assertEquals(0, point.y)
        assertEquals(PopupDirection.Top, provider.actualDirection)
    }

    @Test
    fun flipsNearEdgesAndRemainsInWindow() {
        val anchor = IntRect(350, 260, 390, 280)
        assertEquals(
            IntOffset(300, 174),
            position(PopupDirection.Bottom, anchor, expectedDirection = PopupDirection.Top)
        )
        assertEquals(
            IntOffset(244, 220),
            position(PopupDirection.Right, anchor, expectedDirection = PopupDirection.Left)
        )
        assertEquals(IntOffset(300, 220), position(PopupDirection.Bottom, anchor, autoFlip = false))
    }
}
