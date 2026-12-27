package com.hamster.destop.component.function.popup

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall

private val panelElevation = 8.dp
private val panelOutsets = LayerOutsets(panelElevation * 3)

@OptIn(ExperimentalComposeUiApi::class)
@Composable
internal fun BoxScope.AnchoredPanel(
    expanded: Boolean,
    config: PopupConfig,
    onDismiss: () -> Unit,
    defaultShape: Shape = squircleShapeSmall,
    defaultSize: PopupSize = PopupSize(),
    focusable: Boolean = true,
    consumePointerInputOutside: Boolean = focusable,
    positionProvider: PanelPositionProvider? = null,
    showArrow: Boolean = false,
    onKey: (KeyEvent) -> Boolean = { false },
    content: @Composable () -> Unit
) {
    val style = componentStyle
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    val transition = rememberTransition(visible, label = "Panel")
    val progress by transition.animateFloat(
        transitionSpec = { tween(style.duration(if (targetState) ComponentMotion.open else ComponentMotion.close)) },
        label = "PanelProgress"
    ) { if (it) 1f else 0f }
    if (visible.isIdle && !visible.currentState) return
    val provider = positionProvider ?: rememberAnchoredPopupPositionProvider(
        config.direction, config.spacing, config.autoFlip, config.offset
    )
    val size = config.size ?: defaultSize
    BoxWithConstraints(Modifier.matchParentSize()) {
        val width = size.width ?: maxWidth
        Popup(
            popupPositionProvider = provider,
            onDismissRequest = onDismiss,
            properties = PopupProperties(
                focusable = focusable,
                consumePointerInputOutside = consumePointerInputOutside
            ),
            onPreviewKeyEvent = { event ->
                expanded && event.type == KeyEventType.KeyDown && event.key != Key.Escape && onKey(event)
            },
            // 让录制快捷键等内部交互先处理 Esc，未消费时才关闭面板。
            onKeyEvent = { event ->
                if (expanded && event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                    if (!onKey(event)) onDismiss()
                    true
                } else false
            }
        ) {
            val available = provider.availableSize
            val density = LocalDensity.current
            val maxWidth = with(density) { available?.width?.toDp() ?: Dp.Infinity }
            val maxHeight = with(density) { available?.height?.toDp() ?: Dp.Infinity }
            Surface(
                modifier = Modifier.width(minOf(width, maxWidth))
                    .heightIn(max = minOf(size.maxHeight, maxHeight))
                    .graphicsLayer {
                        // 离屏图层保留阴影，透明度动画期间也不会裁掉。
                        outsets = panelOutsets
                        alpha = progress
                        scaleX = 0.92f + 0.08f * progress
                        scaleY = scaleX
                        transformOrigin = if (provider is AnchoredPopupPositionProvider) {
                            provider.panelOrigin(this.size, 22.dp.toPx())
                        } else provider.transformOrigin
                    }.then(if (showArrow && provider is AnchoredPopupPositionProvider) {
                        Modifier.anchorArrow(provider, style.panel)
                    } else Modifier),
                shape = config.shape ?: defaultShape,
                color = style.panel,
                contentColor = style.text,
                border = if (style.highContrast) BorderStroke(1.dp, style.outline) else null,
                shadowElevation = panelElevation,
                content = content
            )
        }
    }
}

/** 缩放轴与尖角共用贴边后的坐标，避免窗口边缘的面板向中央漂移。 */
internal fun AnchoredPopupPositionProvider.panelOrigin(size: Size, inset: Float): TransformOrigin {
    val vertical = actualDirection == PopupDirection.Top || actualDirection == PopupDirection.Bottom
    val length = if (vertical) size.width else size.height
    if (length <= 0f) return transformOrigin
    val margin = minOf(length / 2, inset)
    val center = if (vertical) anchorCenter.x else anchorCenter.y
    val fraction = center.toFloat().coerceIn(margin, length - margin) / length
    return if (vertical) TransformOrigin(fraction, transformOrigin.pivotFractionY)
    else TransformOrigin(transformOrigin.pivotFractionX, fraction)
}
private fun Modifier.anchorArrow(provider: AnchoredPopupPositionProvider, color: Color) = drawWithCache {
    val side = provider.actualDirection
    val origin = provider.panelOrigin(size, 22.dp.toPx())
    val vertical = side == PopupDirection.Top || side == PopupDirection.Bottom
    val offset = if (vertical) origin.pivotFractionX * size.width else origin.pivotFractionY * size.height
    val radius = minOf(8.dp.toPx(), (if (vertical) size.width else size.height) / 2)
    fun point(along: Float, out: Float): Offset = when (side) {
        PopupDirection.Bottom -> Offset(offset + along, -out)
        PopupDirection.Top -> Offset(offset + along, size.height + out)
        PopupDirection.Right -> Offset(-out, offset + along)
        PopupDirection.Left -> Offset(size.width + out, offset + along)
    }
    val triangle = Path().apply {
        val start = point(-radius, -1f)
        val tip = point(0f, radius)
        val end = point(radius, -1f)
        moveTo(start.x, start.y)
        lineTo(tip.x, tip.y)
        lineTo(end.x, end.y)
        close()
    }
    onDrawWithContent {
        drawContent()
        drawPath(triangle, color)
    }
}
