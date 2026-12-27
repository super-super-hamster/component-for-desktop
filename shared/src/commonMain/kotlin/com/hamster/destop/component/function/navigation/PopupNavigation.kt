package com.hamster.destop.component.function.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import com.hamster.destop.component.function.interaction.isEnter

/** 以稳定标识为准，下标仅用于加速查找，重排或替换数据后必须重新核对。 */
internal class PopupHighlight {
    var key by mutableStateOf<Any?>(null)
    var indexHint = -1
}

@Composable
internal fun <T : Any> rememberPopupNavigation(
    items: List<T>,
    key: (T) -> Any,
    enabled: (T) -> Boolean = { true },
    resetKey: Any? = Unit
): PopupNavigation<T> {
    val highlight = remember(resetKey) { PopupHighlight() }
    return PopupNavigation(items, key, enabled, highlight)
}

internal class PopupNavigation<T : Any>(
    private val items: List<T>,
    private val key: (T) -> Any,
    private val enabled: (T) -> Boolean,
    private val highlight: PopupHighlight
) {
    val index: Int
        get() {
            val id = highlight.key ?: return -1
            val hint = highlight.indexHint
            val item = items.getOrNull(hint)
            if (item != null && key(item) == id) return if (enabled(item)) hint else -1
            return items.indexOfFirst { key(it) == id && enabled(it) }.also { highlight.indexHint = it }
        }
    val current: T? get() = items.getOrNull(index)

    fun highlight(item: T?) {
        highlight.key = item?.let(key)
    }

    fun highlightAt(index: Int) {
        highlight.indexHint = index
        highlight(items.getOrNull(index))
    }

    fun clear() = highlight(null)

    /** 未高亮时从首项或末项开始，抵达边界后保持原位置。 */
    fun move(direction: Key): Boolean {
        val step = when (direction) {
            Key.DirectionDown -> 1
            Key.DirectionUp -> -1
            else -> return false
        }
        if (items.isEmpty()) return false
        val start = index
        var next = if (start < 0 && step < 0) items.size else start
        while (next + step in items.indices) {
            next += step
            val item = items[next]
            if (enabled(item)) {
                highlightAt(next)
                break
            }
        }
        return true
    }

    fun onKey(event: KeyEvent, fallback: T? = null, choose: (T) -> Unit): Boolean {
        if (move(event.key)) return true
        if (!event.isEnter && event.key != Key.Spacebar) return false
        val item = current ?: fallback ?: return false
        choose(item)
        return true
    }
}
