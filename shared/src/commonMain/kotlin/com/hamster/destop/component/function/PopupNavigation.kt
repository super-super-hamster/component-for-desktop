package com.hamster.destop.component.function

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key

/** 只保存稳定标识。列表重排和回调变化后始终从当前数据解析高亮项。 */
@Composable
internal fun <T : Any> rememberPopupNavigation(
    items: List<T>,
    key: (T) -> Any,
    enabled: (T) -> Boolean = { true },
    resetKey: Any? = Unit
): PopupNavigation<T> {
    val highlight = remember(resetKey) { mutableStateOf<Any?>(null) }
    return PopupNavigation(items, key, enabled, highlight)
}

internal class PopupNavigation<T : Any>(
    private val items: List<T>,
    private val key: (T) -> Any,
    private val enabled: (T) -> Boolean,
    highlight: MutableState<Any?>
) {
    private var highlightedKey by highlight
    val index: Int
        get() {
            val id = highlightedKey ?: return -1
            return items.indexOfFirst { key(it) == id && enabled(it) }
        }
    val current: T? get() = items.getOrNull(index)

    fun highlight(item: T?) {
        highlightedKey = item?.let(key)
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
                highlight(item)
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
