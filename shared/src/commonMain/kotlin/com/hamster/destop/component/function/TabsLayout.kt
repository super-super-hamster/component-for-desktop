package com.hamster.destop.component.function

import androidx.compose.foundation.ScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.unit.LayoutDirection

/** 相对布局起始边的位置，和 horizontalScroll 的滚动方向一致。 */
internal data class TabBounds(val start: Int, val width: Int)

internal fun tabBounds(widths: List<Int>, minimumWidth: Int, equalWidth: Boolean): List<TabBounds> {
    if (widths.isEmpty()) return emptyList()
    val widest = widths.max()
    val distribute = equalWidth && widest * widths.size < minimumWidth
    var start = 0
    return widths.mapIndexed { index, natural ->
        val width = when {
            !equalWidth -> natural
            distribute -> minimumWidth / widths.size + if (index < minimumWidth % widths.size) 1 else 0
            else -> widest
        }
        TabBounds(start, width).also { start += width }
    }
}

@Composable
internal fun RevealSelectedTab(bounds: TabBounds?, scroll: ScrollState) {
    val viewport = scroll.viewportSize
    LaunchedEffect(bounds, viewport, scroll.maxValue) {
        if (bounds == null || viewport <= 0 || scroll.maxValue == Int.MAX_VALUE) return@LaunchedEffect
        val end = bounds.start + bounds.width
        val target = when {
            bounds.start < scroll.value || bounds.width > viewport -> bounds.start
            end > scroll.value + viewport -> end - viewport
            else -> return@LaunchedEffect
        }
        scroll.animateScrollTo(target.coerceIn(0, scroll.maxValue))
    }
}

internal fun tabKeyTarget(
    key: Key,
    index: Int,
    count: Int,
    direction: LayoutDirection,
    enabled: (Int) -> Boolean
): Int? {
    val forward = direction == LayoutDirection.Ltr
    val candidates = when (key) {
        Key.MoveHome -> 0 until count
        Key.MoveEnd -> count - 1 downTo 0
        Key.DirectionLeft, Key.DirectionRight ->
            if ((key == Key.DirectionRight) == forward) index + 1 until count else index - 1 downTo 0
        else -> return null
    }
    return candidates.firstOrNull(enabled) ?: index
}
