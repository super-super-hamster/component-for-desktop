package com.hamster.destop.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hamster.destop.component.function.interaction.*
import com.hamster.destop.component.function.navigation.FileTreeIndex
import com.hamster.destop.component.function.navigation.TreeEntry
import com.hamster.destop.component.function.navigation.handleTreeKey
import com.hamster.destop.component.function.navigation.scrollToTreeNode
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** [id] 在整棵树中唯一。children 为 null 表示文件，空列表表示空文件夹。 */
data class FileTreeNode(
    val id: String,
    val name: String,
    val children: List<FileTreeNode>? = null,
    val icon: Painter? = null,
    val expandedIcon: Painter? = null,
    val enabled: Boolean = true
)

@Composable
fun rememberFileTreeState(
    initialExpandedIds: Set<String> = emptySet(),
    initialSelectedId: String? = null
): FileTreeState = remember { FileTreeState(initialExpandedIds, initialSelectedId) }

/** 每棵树使用独立的状态。折叠父目录时保留子目录的展开状态。 */
@Stable
class FileTreeState internal constructor(initialExpandedIds: Set<String>, initialSelectedId: String?) {
    var expandedIds by mutableStateOf(initialExpandedIds.toSet())
        private set
    var selectedId by mutableStateOf(initialSelectedId)
        private set
    val listState = LazyListState()
    internal var scrollTarget by mutableStateOf<String?>(null)
    private var index: FileTreeIndex? = null

    internal fun attach(tree: FileTreeIndex) {
        if (index === tree) return
        index = tree
        expandedIds = expandedIds.intersect(tree.folders)
        selectedId = selectedId?.takeIf { tree[it]?.node?.enabled == true }
    }

    fun expand(id: String) {
        if (index?.folders?.contains(id) == true) expandedIds += id
    }

    fun collapse(id: String) {
        expandedIds -= id
    }

    fun toggle(id: String) {
        if (id in expandedIds) collapse(id) else expand(id)
    }

    fun expandAll() {
        index?.let { expandedIds = it.folders.toSet() }
    }

    fun expandSubtree(id: String) {
        index?.let { expandedIds += it.branch(id) }
    }

    fun collapseSubtree(id: String) {
        index?.let { expandedIds -= it.branch(id) }
    }

    fun collapseAll() {
        expandedIds = emptySet()
    }

    fun select(id: String) {
        if (index?.get(id)?.node?.enabled == true) selectedId = id
    }

    fun clearSelection() {
        selectedId = null
    }

    /** 展开祖先目录并滚动到目标，保留原有选中项。 */
    fun reveal(id: String) {
        val target = index?.get(id) ?: return
        val parents = generateSequence(target.parent) { it.parent }.toList()
        if (parents.any { !it.node.enabled }) return
        expandedIds += parents.map { it.node.id }
        scrollTarget = id
    }

    internal fun selectAndScroll(id: String) {
        select(id)
        scrollTarget = id
    }
}

/**
 * 传入不可变的节点树，数据变化时替换 [nodes]。在可滚动容器内使用时请指定高度。
 * 文件双击和 Enter 均触发 [onDoubleClick]。箭头只切换目录，不触发 [onClick]。
 * [onExpandedChange] 仅通知用户操作，程序调用 [FileTreeState] 不触发回调。
 */
@Composable
fun FileTree(
    nodes: List<FileTreeNode>,
    modifier: Modifier = Modifier,
    state: FileTreeState = rememberFileTreeState(),
    indent: Dp = 16.dp,
    rowHeight: Dp = 36.dp,
    iconSize: Dp = 20.dp,
    shape: Shape = squircleShapeSmall,
    expandOnClick: Boolean = true,
    showTooltip: Boolean = true,
    onClick: (FileTreeNode) -> Unit = {},
    onDoubleClick: (FileTreeNode) -> Unit = {},
    onExpandedChange: (FileTreeNode, Boolean) -> Unit = { _, _ -> },
    menuItems: ((FileTreeNode) -> List<MenuItem>)? = null,
    iconContent: (@Composable (FileTreeNode, Boolean) -> Unit)? = null,
    trailingContent: (@Composable (FileTreeNode) -> Unit)? = null
) {
    val index = remember(nodes) { FileTreeIndex(nodes) }
    SideEffect { state.attach(index) }
    val expanded = state.expandedIds
    val rows = remember(index, expanded) { index.visible(expanded) }
    val focus = remember { FocusRequester() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val palette = componentStyle
    var focused by remember { mutableStateOf(false) }
    val current = index.visibleId(state.selectedId, expanded)
    var openMenu by remember(current, state) { mutableStateOf<String?>(null) }
    val style = FileTreeStyle(indent, rowHeight, iconSize, shape, showTooltip)
    val target = state.scrollTarget
    if (target != null) {
        LaunchedEffect(state, rows, target) {
            index[target]?.let { state.listState.scrollToTreeNode(rows, it) }
            state.scrollTarget = null
        }
    }

    fun toggle(node: FileTreeNode) {
        state.toggle(node.id)
        onExpandedChange(node, node.id in state.expandedIds)
    }

    fun select(node: FileTreeNode) {
        focus.requestFocus()
        state.select(node.id)
    }

    LazyColumn(
        modifier = modifier.focusRequester(focus)
            .onFocusChanged { focused = it.isFocused }
            .then(if (focused && current == null) Modifier.border(2.dp, palette.accent, shape) else Modifier)
            .onKeyEvent { event ->
                if (event.type == KeyEventType.KeyDown && event.isShiftPressed && event.key == Key.F10 &&
                    current != null && menuItems != null
                ) {
                    state.scrollTarget = current
                    openMenu = current
                    true
                } else state.handleTreeKey(event, rows, current?.let { index[it] }, rtl, ::toggle, onDoubleClick)
            }
            .focusable(),
        state = state.listState
    ) {
        items(rows, key = { it.node.id }) { entry ->
            val node = entry.node
            val isExpanded = node.id in expanded
            val menu = if (node.enabled) menuItems?.invoke(node) else null
            val animation = if (palette.reduceMotion) Modifier else Modifier.animateItem(
                fadeInSpec = tween(150), placementSpec = tween(180), fadeOutSpec = tween(120)
            )
            @Composable
            fun ItemContent(modifier: Modifier) {
                FileTreeRow(
                    entry, isExpanded, state.selectedId == node.id, focused && node.id == current,
                    modifier, style,
                    iconContent, trailingContent,
                    onToggle = {
                        focus.requestFocus()
                        toggle(node)
                    },
                    onSubtree = {
                        focus.requestFocus()
                        val before = state.expandedIds
                        if (isExpanded) state.collapseSubtree(node.id) else state.expandSubtree(node.id)
                        val changed = if (isExpanded) before - state.expandedIds else state.expandedIds - before
                        changed.forEach { id -> index[id]?.let { onExpandedChange(it.node, !isExpanded) } }
                    },
                    onSelect = { select(node) },
                    onClick = {
                        if (entry.expandable && expandOnClick) toggle(node)
                        onClick(node)
                    },
                    onOpen = { onDoubleClick(node) }
                )
            }
            if (menu.isNullOrEmpty()) {
                if (openMenu == node.id) SideEffect { openMenu = null }
                ItemContent(animation)
            } else ContextMenu(
                menu, animation.focusProperties { canFocus = false },
                keyboardOpen = openMenu == node.id && target == null, onOpened = { openMenu = null }
            ) { ItemContent(Modifier) }
        }
    }
}

private data class FileTreeStyle(
    val indent: Dp,
    val rowHeight: Dp,
    val iconSize: Dp,
    val shape: Shape,
    val showTooltip: Boolean
)

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
private fun FileTreeRow(
    entry: TreeEntry,
    expanded: Boolean,
    selected: Boolean,
    current: Boolean,
    modifier: Modifier,
    style: FileTreeStyle,
    iconContent: (@Composable (FileTreeNode, Boolean) -> Unit)?,
    trailingContent: (@Composable (FileTreeNode) -> Unit)?,
    onToggle: () -> Unit,
    onSubtree: () -> Unit,
    onSelect: () -> Unit,
    onClick: () -> Unit,
    onOpen: () -> Unit
) {
    val node = entry.node
    val interactions = remember { MutableInteractionSource() }
    val file = node.children == null
    val expansion = stringResource(if (expanded) Res.string.expanded else Res.string.collapsed)
    // 文件的单击回调要等待双击判定，先在抬起时选中，避免等待和快速换行引起的选中回跳。
    if (file && node.enabled) {
        val select by rememberUpdatedState(onSelect)
        LaunchedEffect(interactions) {
            interactions.interactions.collect { if (it is PressInteraction.Release) select() }
        }
    }
    val palette = componentStyle
    val hovered = interactions.isHighlighted(node.enabled)
    val background by animateColorAsState(
        when {
            current -> palette.accent.copy(alpha = 0.22f)
            selected -> palette.accent.copy(alpha = if (hovered) 0.21f else 0.15f)
            hovered -> palette.hover.copy(alpha = 0.6f)
            else -> palette.hover.copy(alpha = 0f)
        }, tween(palette.duration(150)), label = "FileTreeRow"
    )
    Row(
        modifier.fillMaxWidth().heightIn(min = style.rowHeight).clip(style.shape).drawBehind { drawRect(background) }
            .then(if (current) Modifier.border(2.dp, palette.accent, style.shape) else Modifier)
            .controlOpacity(node.enabled)
            .semantics {
                this.selected = selected
                if (file && node.enabled) {
                    this.onClick { onSelect(); onClick(); true }
                }
                if (node.enabled && entry.expandable) {
                    stateDescription = expansion
                    if (expanded) collapse { onToggle(); true } else expand { onToggle(); true }
                }
            }
            .focusProperties { canFocus = false }
            .combinedClickable(
                interactionSource = interactions, indication = null, enabled = node.enabled,
                onDoubleClick = if (file) onOpen else null,
                onClick = {
                    if (!file) onSelect()
                    onClick()
                }
            )
            .padding(end = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 为名称、箭头和文件图标保留空间，深目录先压缩缩进。
        BoxWithConstraints(Modifier.weight(1f)) {
            val indent = minOf(style.indent * entry.depth, (maxWidth - style.iconSize - 112.dp).coerceAtLeast(0.dp))
            Row(Modifier.fillMaxWidth().padding(start = indent), verticalAlignment = Alignment.CenterVertically) {
                val arrow = Modifier.width(24.dp).height(style.rowHeight)
                val progress = if (entry.expandable) rememberFoldProgress(expanded, ComponentMotion.open) else null
                if (progress != null) {
                    val label = stringResource(if (expanded) Res.string.collapse_node else Res.string.expand_node, node.name)
                    var subtree by remember { mutableStateOf(false) }
                    Box(
                        arrow.onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) {
                            subtree = it.keyboardModifiers.isAltPressed
                        }.focusProperties { canFocus = false }
                            .semantics { contentDescription = label }
                            .noRippleClickable(node.enabled) {
                                if (subtree) onSubtree() else onToggle()
                                subtree = false
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        FoldArrow(progress, Modifier.size(16.dp).mirrorForRtl(), palette.secondary)
                    }
                } else Spacer(arrow)
                Box(Modifier.size(style.iconSize), contentAlignment = Alignment.Center) {
                    if (iconContent != null) iconContent(node, expanded)
                    else FileTreeIcon(node, expanded, progress)
                }
                Spacer(Modifier.width(6.dp))
                var truncated by remember(node.name) { mutableStateOf(false) }
                Tooltip(node.name, modifier = Modifier.weight(1f), enabled = style.showTooltip && truncated && node.enabled) {
                    Text(
                        node.name, color = palette.text, fontSize = 14.sp,
                        maxLines = 1, overflow = if (file) TextOverflow.MiddleEllipsis else TextOverflow.Ellipsis,
                        onTextLayout = { truncated = it.hasVisualOverflow }
                    )
                }
            }
        }
        trailingContent?.invoke(node)
    }
}

@Composable
private fun FileTreeIcon(node: FileTreeNode, expanded: Boolean, progress: State<Float>?) {
    if (progress != null && node.icon == null && node.expandedIcon == null && !componentStyle.reduceMotion) {
        val folder = rememberIconComposition("folder_line.json")
        if (folder != null) {
            LottieImage(folder, { progress.value * (33f / 36f) }, Modifier.fillMaxSize(), componentStyle.secondary)
            return
        }
    }
    val custom = if (expanded) node.expandedIcon ?: node.icon else node.icon
    val resource = when {
        node.children == null -> Res.drawable.file_line
        expanded -> Res.drawable.folder_open_line
        else -> Res.drawable.folder_line
    }
    Image(
        custom ?: painterResource(resource), null, Modifier.fillMaxSize(),
        colorFilter = if (custom == null) ColorFilter.tint(componentStyle.secondary) else null
    )
}
