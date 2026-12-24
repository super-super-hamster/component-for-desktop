package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hamster.destop.component.function.*
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.hoverBackgroundColor
import com.hamster.destop.component.parameter.shadowColor
import com.hamster.destop.component.parameter.squircleShapeSmall
import component.shared.generated.resources.Res
import component.shared.generated.resources.right_line
import org.jetbrains.compose.resources.painterResource

/**
 * [onPathClick] 返回在完整路径中从末尾开始计数的位置，当前项为 1。路径由调用方更新。
 * [maxVisibleItems] 为 0 时不折叠，为 1 时只保留末项，其余情况优先保留根路径和末尾路径。
 */
@Composable
fun Breadcrumb(
    paths: List<String>,
    onPathClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    maxVisibleItems: Int = 0,
    enabled: Boolean = true,
    textColor: Color = shadowColor,
    currentTextColor: Color = textColor,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = hoverBackgroundColor,
    fontSize: TextUnit = 14.sp,
    iconSize: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    maxItemWidth: Dp = Dp.Unspecified,
    popupConfig: PopupConfig = PopupConfig(),
) {
    val layout = remember(paths.size, maxVisibleItems) { BreadcrumbLayout(paths.size, maxVisibleItems) }
    if (paths.isEmpty()) return

    val style = BreadcrumbStyle(textColor, backgroundColor, hoverColor, fontSize, contentPadding)
    val arrow = painterResource(Res.drawable.right_line)
    Row(
        modifier = modifier.controlOpacity(enabled)
            .horizontalScroll(rememberScrollState(), enabled = enabled),
        verticalAlignment = Alignment.CenterVertically
    ) {
        layout.visible.forEachIndexed { slot, index ->
            if (slot > 0) Image(arrow, contentDescription = null, modifier = Modifier.size(iconSize))
            if (index == null) {
                BreadcrumbOverflow(paths.toList(), layout.hidden, enabled, style, popupConfig) {
                    onPathClick(layout.positionFromEnd(it))
                }
            } else {
                BreadcrumbEntry(
                    label = paths[index],
                    style = style,
                    enabled = enabled,
                    modifier = Modifier.widthIn(max = maxItemWidth),
                    color = if (index == paths.lastIndex) currentTextColor else textColor,
                    onClick = { onPathClick(layout.positionFromEnd(index)) }
                )
            }
        }
    }
}

private data class BreadcrumbStyle(
    val textColor: Color,
    val background: Color,
    val hover: Color,
    val fontSize: TextUnit,
    val padding: PaddingValues
)

@Composable
private fun BreadcrumbEntry(
    label: String,
    style: BreadcrumbStyle,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    color: Color = style.textColor,
    highlighted: Boolean = false,
    showTooltip: Boolean = true,
    onClick: () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    Tooltip(text = label, enabled = enabled && showTooltip) {
        Text(
            text = label,
            modifier = modifier.clip(squircleShapeSmall)
                .hoverBackground(interactions, enabled, focused || highlighted, style.background, style.hover)
                .noRippleClickable(enabled, interactions, onClick = onClick)
                .padding(style.padding),
            color = color,
            fontSize = style.fontSize,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BreadcrumbOverflow(
    paths: List<String>,
    hidden: IntRange,
    enabled: Boolean,
    style: BreadcrumbStyle,
    panel: PopupConfig,
    onChoose: (Int) -> Unit
) {
    var expanded by remember(paths, hidden, enabled) { mutableStateOf(false) }
    val indices = remember(hidden) { hidden.toList() }
    val navigation = rememberPopupNavigation(indices, key = { it }, resetKey = paths)

    fun choose(index: Int) {
        if (!expanded || index !in hidden) return
        expanded = false
        onChoose(index)
    }

    Box {
        BreadcrumbEntry(
            label = "…",
            style = style,
            enabled = enabled,
            highlighted = expanded,
            showTooltip = false,
            modifier = Modifier.semantics { contentDescription = "折叠路径" }
                .onPreviewKeyEvent { event ->
                    if (!enabled || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    if (event.key != Key.DirectionDown && event.key != Key.DirectionUp) return@onPreviewKeyEvent false
                    if (!expanded) navigation.clear()
                    navigation.move(event.key)
                    expanded = true
                    true
                },
            onClick = {
                navigation.clear()
                expanded = !expanded
            }
        )
        AnchoredPanel(
            expanded = expanded,
            config = panel,
            defaultSize = PopupSize(200.dp),
            onDismiss = { expanded = false },
            onKey = { navigation.onKey(it, hidden.first, ::choose) }
        ) {
            val highlight = navigation.index
            PopupList(highlight) {
                items(indices.size) { row ->
                    BreadcrumbEntry(
                        label = paths[indices[row]],
                        style = style,
                        enabled = expanded,
                        modifier = Modifier.fillMaxWidth(),
                        highlighted = highlight == row,
                        onClick = { choose(indices[row]) }
                    )
                }
            }
        }
    }
}
