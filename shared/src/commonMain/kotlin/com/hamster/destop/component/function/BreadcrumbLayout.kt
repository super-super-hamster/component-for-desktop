package com.hamster.destop.component.function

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
