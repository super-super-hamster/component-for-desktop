package com.hamster.destop.component.function.navigation

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.hamster.destop.component.FileTreeNode
import com.hamster.destop.component.FileTreeState
import com.hamster.destop.component.function.interaction.isEnter

internal class TreeEntry(val node: FileTreeNode, val parent: TreeEntry?) {
    val depth: Int = (parent?.depth ?: -1) + 1
    val expandable = !node.children.isNullOrEmpty()

    // 展开状态变化后旧行号可能失效，只有当前列表中仍是同一节点时才可复用。
    var rowHint = -1
    fun positionIn(rows: List<TreeEntry>): Int {
        val hint = rowHint
        return if (rows.getOrNull(hint) === this) hint else rows.indexOf(this)
    }
}

/** 数据变化时建立一次索引。展开时只访问可见分支，定位时沿父指针向上查找。 */
internal class FileTreeIndex(private val roots: List<FileTreeNode>) {
    private val entries = mutableMapOf<String, TreeEntry>()
    val folders = mutableSetOf<String>()

    init {
        val pending = ArrayDeque<TreeEntry>()
        roots.forEach { pending.addLast(TreeEntry(it, null)) }
        while (pending.isNotEmpty()) {
            val entry = pending.removeLast()
            val node = entry.node
            require(entries.put(node.id, entry) == null) { "FileTree 节点 id 重复: ${node.id}" }
            if (node.enabled && entry.expandable) folders.add(node.id)
            node.children?.forEach { pending.addLast(TreeEntry(it, entry)) }
        }
    }

    operator fun get(id: String) = entries[id]

    /** 选中项可以暂时不可见，键盘从最外层折叠的祖先继续。 */
    fun visibleId(id: String?, expanded: Set<String>): String? {
        var entry = entries[id] ?: return null
        var current = id
        while (entry.parent != null) {
            entry = entry.parent
            if (entry.node.id !in expanded) current = entry.node.id
        }
        return current
    }

    fun branch(id: String): Set<String> = buildSet {
        val pending = ArrayDeque<FileTreeNode>()
        pending.addLast(entries[id]?.node ?: return@buildSet)
        while (pending.isNotEmpty()) {
            val node = pending.removeLast()
            if (node.id !in folders) continue
            add(node.id)
            node.children?.let { pending.addAll(it) }
        }
    }

    fun visible(expanded: Set<String>): List<TreeEntry> = buildList {
        val pending = ArrayDeque<Iterator<FileTreeNode>>()
        pending.addLast(roots.iterator())
        while (pending.isNotEmpty()) {
            val siblings = pending.last()
            if (!siblings.hasNext()) {
                pending.removeLast()
                continue
            }
            val node = siblings.next()
            val entry = entries.getValue(node.id)
            entry.rowHint = size
            add(entry)
            if (node.enabled && node.id in expanded && !node.children.isNullOrEmpty()) {
                pending.addLast(node.children.iterator())
            }
        }
    }
}

/** 从下沿移出时贴底滚动，方向键每次只需移动一行。 */
internal suspend fun LazyListState.scrollToTreeNode(rows: List<TreeEntry>, target: TreeEntry) {
    val layout = layoutInfo
    val item = layout.visibleItemsInfo.firstOrNull { it.key == target.node.id }
    if (item != null && item.offset >= 0 && item.offset + item.size <= layout.viewportEndOffset) return
    val position = target.positionIn(rows)
    if (position < 0) return
    val first = layout.visibleItemsInfo.firstOrNull()
    val offset = if (first != null && position > first.index) {
        (first.size - layout.viewportEndOffset).coerceAtMost(0)
    } else 0
    scrollToItem(position, offset)
}

internal fun FileTreeState.handleTreeKey(
    event: KeyEvent,
    rows: List<TreeEntry>,
    current: TreeEntry?,
    rtl: Boolean,
    toggleFolder: (FileTreeNode) -> Unit,
    openFile: (FileTreeNode) -> Unit
): Boolean {
    if (event.type != KeyEventType.KeyDown) return false
    val key = event.key
    fun move(indices: IntProgression) {
        val target = indices.firstOrNull { rows[it].node.enabled } ?: return
        selectAndScroll(rows[target].node.id)
    }
    when (key) {
        Key.DirectionDown -> move((current?.positionIn(rows) ?: -1) + 1..rows.lastIndex)
        Key.MoveHome -> move(rows.indices)
        Key.MoveEnd -> move(rows.lastIndex downTo 0)
        Key.DirectionUp -> {
            val position = current?.positionIn(rows) ?: -1
            move((if (position < 0) rows.lastIndex else position - 1) downTo 0)
        }
        else -> {
            val entry = current ?: return false
            val node = entry.node
            when {
                key == (if (rtl) Key.DirectionLeft else Key.DirectionRight) -> {
                    if (node.id !in expandedIds) {
                        if (entry.expandable) toggleFolder(node)
                    } else {
                        val child = node.children?.firstOrNull { it.enabled }
                        if (child != null) selectAndScroll(child.id)
                    }
                }
                key == (if (rtl) Key.DirectionRight else Key.DirectionLeft) -> {
                    if (node.id in expandedIds) toggleFolder(node)
                    else entry.parent?.let { selectAndScroll(it.node.id) }
                }
                event.isEnter -> {
                    if (entry.expandable) toggleFolder(node)
                    else if (node.children == null) openFile(node)
                }
                else -> return false
            }
        }
    }
    return true
}
