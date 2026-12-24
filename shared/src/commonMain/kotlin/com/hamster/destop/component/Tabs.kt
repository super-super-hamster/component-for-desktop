package com.hamster.destop.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntOffsetAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.*
import com.hamster.destop.component.parameter.ComponentOpacity
import com.hamster.destop.component.parameter.gray5Light
import com.hamster.destop.component.parameter.squircleShapeSmall

class TabsScope internal constructor() {
    internal class Entry(val enabled: Boolean, val content: @Composable () -> Unit)
    internal val entries = mutableListOf<Entry>()

    fun tab(enabled: Boolean = true, content: @Composable () -> Unit) {
        entries.add(Entry(enabled, content))
    }
}

/**
 * 由调用方维护从 0 开始的 [selectedIndex]，越界时不显示选中背景。
 * 等宽模式下按最宽内容和指定宽度分配空间，空间不足时可横向滚动。
 */
@Composable
fun Tabs(
    selectedIndex: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    indicatorShape: Shape = shape,
    height: Dp = 40.dp,
    backgroundColor: Color = gray5Light,
    indicatorColor: Color = Color.White,
    unselectedAlpha: Float = ComponentOpacity.UnselectedTab,
    equalWidth: Boolean = true,
    enabled: Boolean = true,
    content: TabsScope.() -> Unit
) {
    require(unselectedAlpha in 0f..1f) { "unselectedAlpha 必须在 0 到 1 之间" }
    val entries = TabsScope().apply(content).entries
    if (entries.isEmpty()) return

    val scroll = rememberScrollState()
    val focus = remember(entries.size) { List(entries.size) { FocusRequester() } }
    val direction = LocalLayoutDirection.current
    val density = LocalDensity.current
    val widths = remember(entries.size) { List(entries.size) { mutableIntStateOf(0) } }

    BoxWithConstraints(
        modifier.height(height).controlOpacity(enabled).clip(shape).background(backgroundColor)
            .padding(4.dp).horizontalScroll(scroll, enabled = enabled).selectableGroup()
    ) {
        val natural = widths.map { it.intValue }
        val bounds = tabBounds(natural, constraints.minWidth, equalWidth)
        val selected = bounds.getOrNull(selectedIndex)?.takeIf { natural.all { it > 0 } }
        RevealSelectedTab(selected, scroll)
        if (selected != null) {
            TabIndicator(selected, indicatorShape, indicatorColor, Modifier.matchParentSize())
        }
        Row {
            entries.forEachIndexed { index, entry ->
                val available = enabled && entry.enabled
                val isSelected = index == selectedIndex
                val interactions = remember { MutableInteractionSource() }
                val hovered = interactions.isHighlighted(available)
                val contentAlpha by animateFloatAsState(
                    targetValue = when {
                        !entry.enabled -> ComponentOpacity.DisabledTab
                        isSelected -> 1f
                        hovered -> maxOf(unselectedAlpha, ComponentOpacity.HoveredTab)
                        else -> unselectedAlpha
                    },
                    animationSpec = tween(180),
                    label = "TabContentAlpha"
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .widthIn(min = with(density) { bounds[index].width.toDp() })
                        .focusRequester(focus[index])
                        .onPreviewKeyEvent { event ->
                            if (!available || event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                            val next = tabKeyTarget(event.key, index, entries.size, direction) { entries[it].enabled }
                                ?: return@onPreviewKeyEvent false
                            if (next != index) {
                                focus[next].requestFocus()
                                if (next != selectedIndex) onTabSelected(next)
                            }
                            true
                        }
                        .selectable(
                            selected = isSelected,
                            enabled = available,
                            role = Role.Tab,
                            interactionSource = interactions,
                            indication = null,
                            onClick = { if (available && !isSelected) onTabSelected(index) }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // 只测量自然宽度，外层等宽分配不会影响下次测量，内容缩短时也能收窄。
                    Box(
                        Modifier.onSizeChanged { widths[index].intValue = it.width }
                            .padding(horizontal = 16.dp)
                            .graphicsLayer { alpha = contentAlpha },
                        contentAlignment = Alignment.Center
                    ) { entry.content() }
                }
            }
        }
    }
}

@Composable
private fun TabIndicator(bounds: TabBounds, shape: Shape, color: Color, modifier: Modifier) {
    // 用同一弹簧同时驱动起点和宽度，连续切换时保留当前速度。
    val frame by animateIntOffsetAsState(
        targetValue = IntOffset(bounds.start, bounds.width),
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 450f),
        label = "TabIndicator"
    )
    Box(
        modifier.layout { measurable, constraints ->
            val width = frame.y.coerceAtLeast(1)
            val indicator = measurable.measure(Constraints.fixed(width, constraints.maxHeight))
            layout(constraints.maxWidth, constraints.maxHeight) {
                indicator.placeRelative(frame.x, 0)
            }
        }.shadow(2.dp, shape).background(color, shape)
    )
}
