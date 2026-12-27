package com.hamster.destop.component.function.navigation

/** 保留原下标，路径同名时也能准确定位。省略号本身不计入显示上限。 */
internal class BreadcrumbLayout(private val pathCount: Int, maxVisibleItems: Int) {
    init {
        require(maxVisibleItems >= 0) { "maxVisibleItems 不能为负数" }
    }

    val hidden: IntRange = if (maxVisibleItems == 0 || pathCount <= maxVisibleItems) {
        IntRange.EMPTY
    } else {
        val start = if (maxVisibleItems == 1) 0 else 1
        start until (start + pathCount - maxVisibleItems)
    }

    // null 表示展开折叠路径的按钮。
    val visible: List<Int?> = buildList {
        if (hidden.isEmpty()) {
            addAll(0 until pathCount)
        } else {
            if (hidden.first == 1) add(0)
            add(null)
            addAll(hidden.last + 1 until pathCount)
        }
    }

    fun positionFromEnd(index: Int): Int = pathCount - index
}

/** 先尝试完整路径。容纳不下时保留末项，再依次尝试根与最近的父级。 */
internal fun breadcrumbLimit(
    count: Int, limit: Int, available: Int, arrow: Int, overflow: Int, width: (Int) -> Int
): Int {
    if (count <= 1) return count
    val max = if (limit == 0) count else minOf(limit, count)
    var used = width(count - 1)
    if (max == count) {
        var full = used
        for (i in 0 until count - 1) {
            full += arrow + width(i)
            if (full > available) break
        }
        if (full <= available) return count
    }
    used += arrow + overflow
    var visible = 1
    while (visible < max && visible < count - 1) {
        used += arrow + width(if (visible == 1) 0 else count - visible)
        if (used > available) break
        visible++
    }
    return visible
}
