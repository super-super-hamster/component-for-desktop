package com.hamster.destop.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.popup.AnchoredPanel
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize

class PopoverScope internal constructor(val dismiss: () -> Unit)

/**
 * 自动管理展开状态。把 [anchor] 收到的打开操作传给触发组件的 onClick。
 * 点击外部、按 Esc 或在内容中调用 [PopoverScope.dismiss] 时收起。
 */
@Composable
fun Popover(
    anchor: @Composable (open: () -> Unit) -> Unit,
    modifier: Modifier = Modifier,
    popupConfig: PopupConfig = PopupConfig(),
    showArrow: Boolean = false,
    content: @Composable PopoverScope.() -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Popover(
        expanded = expanded,
        onDismissRequest = { expanded = false },
        modifier = modifier,
        popupConfig = popupConfig,
        showArrow = showArrow,
        anchor = { anchor { expanded = true } },
        content = content
    )
}

/** 外部控制展开状态。在 [onDismissRequest] 中将 [expanded] 设为 false。 */
@Composable
fun Popover(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    popupConfig: PopupConfig = PopupConfig(),
    showArrow: Boolean = false,
    anchor: @Composable () -> Unit,
    content: @Composable PopoverScope.() -> Unit
) {
    val scope = PopoverScope { if (expanded) onDismissRequest() }
    Box(modifier, propagateMinConstraints = true) {
        anchor()
        AnchoredPanel(
            expanded = expanded,
            config = if (showArrow) popupConfig.copy(spacing = popupConfig.spacing + 8.dp) else popupConfig,
            showArrow = showArrow,
            defaultSize = PopupSize(280.dp),
            onDismiss = scope.dismiss
        ) {
            Column(Modifier.padding(12.dp)) { scope.content() }
        }
    }
}
