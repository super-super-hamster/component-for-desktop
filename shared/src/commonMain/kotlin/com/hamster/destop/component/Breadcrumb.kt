package com.hamster.destop.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hamster.destop.component.function.interaction.controlOpacity
import com.hamster.destop.component.function.interaction.hoverBackground
import com.hamster.destop.component.function.interaction.mirrorForRtl
import com.hamster.destop.component.function.interaction.noRippleClickable
import com.hamster.destop.component.function.navigation.BreadcrumbLayout
import com.hamster.destop.component.function.navigation.breadcrumbLimit
import com.hamster.destop.component.function.navigation.rememberPopupNavigation
import com.hamster.destop.component.function.popup.AnchoredPanel
import com.hamster.destop.component.function.popup.PopupList
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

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
    textColor: Color = componentStyle.secondary,
    currentTextColor: Color = if (textColor == componentStyle.secondary) componentStyle.text else textColor,
    backgroundColor: Color = Color.Transparent,
    hoverColor: Color = componentStyle.hover,
    fontSize: TextUnit = 14.sp,
    iconSize: Dp = 16.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
    maxItemWidth: Dp = Dp.Unspecified,
    popupConfig: PopupConfig = PopupConfig(),
    fitWidth: Boolean = false,
    tooltipOnlyWhenTruncated: Boolean = false,
) {
    require(maxVisibleItems >= 0)
    if (paths.isEmpty()) return

    val style = BreadcrumbStyle(textColor, backgroundColor, hoverColor, fontSize, contentPadding)
    val arrow = painterResource(Res.drawable.right_line)
    BoxWithConstraints(modifier.controlOpacity(enabled), propagateMinConstraints = true) {
        val limit = if (fitWidth && constraints.hasBoundedWidth) {
            val density = LocalDensity.current
            val direction = LocalLayoutDirection.current
            val measure = rememberTextMeasurer()
            val label = LocalTextStyle.current.copy(fontSize = fontSize)
            with(density) {
                val padding = contentPadding.calculateLeftPadding(direction).roundToPx() +
                    contentPadding.calculateRightPadding(direction).roundToPx()
                fun width(text: String, current: Boolean = false): Int {
                    val font = if (current) label.copy(fontWeight = FontWeight.SemiBold) else label
                    val natural = measure.measure(text, style = font, maxLines = 1).size.width + padding
                    return if (maxItemWidth.isSpecified) minOf(natural, maxItemWidth.roundToPx()) else natural
                }
                breadcrumbLimit(paths.size, maxVisibleItems, constraints.maxWidth, iconSize.roundToPx(), width("…")) {
                    width(paths[it], it == paths.lastIndex)
                }
            }
        } else maxVisibleItems
        val layout = remember(paths.size, limit) { BreadcrumbLayout(paths.size, limit) }
        val scroll = rememberScrollState()
        LaunchedEffect(fitWidth, scroll.maxValue, paths) {
            if (fitWidth && scroll.maxValue != Int.MAX_VALUE) scroll.scrollTo(scroll.maxValue)
        }
        Row(
            modifier = Modifier
                .horizontalScroll(scroll, enabled = enabled),
            verticalAlignment = Alignment.CenterVertically
        ) {
            layout.visible.forEachIndexed { slot, index ->
                if (slot > 0) Image(arrow, contentDescription = null, modifier = Modifier.size(iconSize).mirrorForRtl(), colorFilter = componentStyle.iconFilter)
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
                        current = index == paths.lastIndex,
                    onlyTruncated = tooltipOnlyWhenTruncated,
                    color = if (index == paths.lastIndex) currentTextColor else textColor,
                        onClick = { onPathClick(layout.positionFromEnd(index)) }
                    )
                }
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
    current: Boolean = false,
    onlyTruncated: Boolean = false,
    onClick: () -> Unit
) {
    val interactions = remember { MutableInteractionSource() }
    val focused by interactions.collectIsFocusedAsState()
    var truncated by remember(label) { mutableStateOf(false) }
    Tooltip(text = label, enabled = enabled && showTooltip && (!onlyTruncated || truncated)) {
        Text(
            text = label,
            modifier = modifier.clip(squircleShapeSmall)
                .hoverBackground(interactions, enabled, focused || highlighted, style.background, style.hover)
                .noRippleClickable(enabled, interactions, onClick = onClick)
                .padding(style.padding),
            color = color,
            fontSize = style.fontSize,
            fontWeight = if (current) FontWeight.SemiBold else null,
            onTextLayout = { truncated = it.hasVisualOverflow },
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
    val description = stringResource(Res.string.hidden_paths)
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
            modifier = Modifier.semantics { contentDescription = description }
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
