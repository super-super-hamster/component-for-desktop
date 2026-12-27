package com.hamster.destop.component.function.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.unit.IntOffset
import com.hamster.destop.component.MenuItem

/** 每层保存独立的滚动位置和高亮项。固定的返回行不占用列表索引。 */
internal class MenuLevel(
    val parent: MenuLevel? = null,
    private val entryIndex: Int = -1,
    private val entryText: String = ""
) {
    val depth: Int = (parent?.depth ?: -1) + 1
    val list = LazyListState()
    private val highlight = PopupHighlight()

    // 只记录入口路径，渲染和执行时使用最新的选项、禁用状态和回调。
    fun items(root: List<MenuItem>): List<MenuItem> {
        if (parent == null) return root
        val entry = parent.items(root).getOrNull(entryIndex)
        return if (entry != null && entry.enabled && entry.text == entryText) entry.children.orEmpty()
        else emptyList()
    }

    fun navigation(items: List<MenuItem>): PopupNavigation<Int> {
        val first = if (parent == null) 0 else Back
        return PopupNavigation(
            items = (first until items.size).toList(),
            key = { it },
            enabled = { it == Back || items[it].enabled },
            highlight = highlight
        )
    }

    companion object {
        const val Back = -1
    }
}

internal class MenuNavigation(val point: IntOffset?, root: List<MenuItem>) {
    var expanded by mutableStateOf(true)
        private set
    var level by mutableStateOf(MenuLevel())
        private set
    var usingMouse by mutableStateOf(false)
    // 仅在键盘移动时滚动。返回父级时保留原始偏移，包括只露出一部分的入口。
    var revealIndex by mutableIntStateOf(-1)
        private set

    init {
        if (point == null) highlightFirst(root)
    }

    private fun highlightFirst(items: List<MenuItem>) {
        revealIndex = items.indexOfFirst { it.enabled }
        level.navigation(items).highlight(revealIndex.takeIf { it >= 0 || level.parent != null })
    }

    fun dismiss() {
        expanded = false
    }

    private fun back(): Boolean {
        val parent = level.parent ?: return false
        usingMouse = false
        revealIndex = -1
        level = parent
        return true
    }

    fun choose(from: MenuLevel, index: Int, root: List<MenuItem>, keyboard: Boolean) {
        // 切换动画期间，离场的行仍在组合中，不再响应操作。
        if (!expanded || from !== level) return
        if (index == MenuLevel.Back) {
            back()
            return
        }
        val items = from.items(root)
        val item = items.getOrNull(index) ?: return
        if (!item.enabled) return
        val children = item.children
        if (children == null) {
            dismiss()
            item.onClick()
        } else {
            from.navigation(items).highlight(index)
            usingMouse = false
            revealIndex = -1
            level = MenuLevel(from, index, item.text)
            if (keyboard) highlightFirst(children)
        }
    }

    fun onKey(event: KeyEvent, root: List<MenuItem>, rtl: Boolean = false): Boolean {
        if (!expanded) return false
        usingMouse = false
        val page = level
        val items = page.items(root)
        val navigation = page.navigation(items)
        val key = when {
            rtl && event.key == Key.DirectionLeft -> Key.DirectionRight
            rtl && event.key == Key.DirectionRight -> Key.DirectionLeft
            else -> event.key
        }
        return when (key) {
            Key.Escape, Key.DirectionLeft -> back()
            Key.DirectionRight -> {
                val index = navigation.current
                if (index != null && items.getOrNull(index)?.children != null) {
                    choose(page, index, root, keyboard = true)
                }
                true
            }
            Key.MoveHome, Key.MoveEnd, Key.DirectionDown, Key.DirectionUp -> {
                val direction = when (event.key) {
                    Key.MoveHome -> Key.DirectionDown
                    Key.MoveEnd -> Key.DirectionUp
                    else -> event.key
                }
                if (event.key != direction) navigation.clear()
                navigation.move(direction)
                revealIndex = navigation.current ?: -1
                true
            }
            else -> navigation.onKey(event) { choose(page, it, root, keyboard = true) }
        }
    }
}
