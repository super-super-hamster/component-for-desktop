package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.sp
import com.hamster.destop.component.function.*
import com.hamster.destop.component.parameter.*

/** [shortcut] 仅用于展示。首项的 [dividerBefore] 会被忽略。 */
data class MenuItem(
    val text: String,
    val icon: Painter? = null,
    val shortcut: String? = null,
    val enabled: Boolean = true,
    val destructive: Boolean = false,
    val dividerBefore: Boolean = false,
    val onClick: () -> Unit
)

/**
 * 在 [content] 上右键打开菜单，或聚焦后按 Shift + F10。
 * 默认向右下展开，Top 优先向上，Left 优先向左。空间不足时按轴独立翻转。
 */
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun Menu(
    items: List<MenuItem>,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    popupConfig: PopupConfig = PopupConfig(spacing = 4.dp),
    content: @Composable () -> Unit
) {
    val active = enabled && items.isNotEmpty()
    var expanded by remember(active) { mutableStateOf(false) }
    // 收起动画期间保留上一次的坐标。
    var point by remember { mutableStateOf<IntOffset?>(null) }
    val indices = remember(items.size) { items.indices.toList() }
    val navigation = rememberPopupNavigation(indices, key = { it }, enabled = { items[it].enabled })
    var mouseHighlight by remember { mutableStateOf(false) }

    fun open(position: IntOffset?) {
        point = position
        mouseHighlight = false
        navigation.clear()
        if (position == null) navigation.move(Key.DirectionDown)
        expanded = true
    }

    val choose: (Int) -> Unit = { index ->
        val item = items[index]
        if (expanded && item.enabled) {
            expanded = false
            item.onClick()
        }
    }
    Box(
        modifier
            .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { event ->
                if (active && event.button == PointerButton.Secondary) {
                    val change = event.changes.first()
                    if (!change.isConsumed) {
                        change.consume()
                        open(change.position.round())
                    }
                }
            }
            .onPreviewKeyEvent { event ->
                if (active && event.type == KeyEventType.KeyDown && event.isShiftPressed && event.key == Key.F10) {
                    open(null)
                    true
                } else false
            }
            .focusable(enabled = active),
        propagateMinConstraints = true
    ) {
        content()
        AnchoredPanel(
            expanded = expanded,
            config = popupConfig,
            defaultSize = PopupSize(220.dp, 320.dp),
            onDismiss = { expanded = false },
            // 外部再次右键时，让同一按下事件传到新的触发区域。
            consumePointerInputOutside = false,
            positionProvider = rememberMenuPositionProvider(point, popupConfig),
            onKey = { event ->
                mouseHighlight = false
                when (event.key) {
                    Key.MoveHome, Key.MoveEnd -> {
                        navigation.clear()
                        navigation.move(if (event.key == Key.MoveHome) Key.DirectionDown else Key.DirectionUp)
                    }
                    else -> navigation.onKey(event, choose = choose)
                }
            }
        ) {
            val reserveIcon = items.any { it.icon != null }
            val highlighted = navigation.index
            // 在列表上判断鼠标是否真的移动，避免键盘滚动让新出现的行抢走高亮。
            PopupList(
                highlightedIndex = if (mouseHighlight) -1 else highlighted,
                modifier = Modifier
                    .onPointerEvent(PointerEventType.Enter, PointerEventPass.Initial) { mouseHighlight = true }
                    .onPointerEvent(PointerEventType.Move, PointerEventPass.Initial) { event ->
                        if (event.changes.any { it.position != it.previousPosition }) mouseHighlight = true
                    }
                    .onPointerEvent(PointerEventType.Scroll, PointerEventPass.Initial) { mouseHighlight = true }
            ) {
                itemsIndexed(items) { index, item ->
                    if (index > 0 && item.dividerBefore) {
                        HorizontalDivider(
                            Modifier.padding(vertical = 4.dp),
                            thickness = 1.dp,
                            color = gray4Light
                        )
                    }
                    val hover = {
                        if (mouseHighlight) navigation.highlight(index.takeIf { item.enabled })
                    }
                    MenuRow(
                        item = item,
                        reserveIcon = reserveIcon,
                        highlighted = index == highlighted,
                        modifier = Modifier
                            .onPointerEvent(PointerEventType.Enter) { hover() }
                            .onPointerEvent(PointerEventType.Move) { hover() }
                            .onPointerEvent(PointerEventType.Exit) {
                                if (mouseHighlight && navigation.current == index) navigation.clear()
                            },
                        onClick = { choose(index) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MenuRow(
    item: MenuItem,
    reserveIcon: Boolean,
    highlighted: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val color = if (item.destructive) redLight else shadowColor
    Row(
        modifier.popupItem(item.enabled, highlighted)
            .focusProperties { canFocus = false }
            .noRippleClickable(enabled = item.enabled, onClick = onClick)
            .heightIn(min = popupItemMinHeight)
            .padding(popupItemPadding),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (reserveIcon) {
            Box(Modifier.size(18.dp)) {
                item.icon?.let {
                    Image(it, null, Modifier.fillMaxSize(), colorFilter = ColorFilter.tint(color))
                }
            }
        }
        Text(
            item.text, Modifier.weight(1f), color = color, fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
        item.shortcut?.takeIf { it.isNotBlank() }?.let {
            Text(it, color = grayLight, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
