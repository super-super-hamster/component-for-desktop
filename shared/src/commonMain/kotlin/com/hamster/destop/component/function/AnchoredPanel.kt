package com.hamster.destop.component.function

import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.hamster.destop.component.parameter.PopupConfig
import com.hamster.destop.component.parameter.PopupSize
import com.hamster.destop.component.parameter.cardColor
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
    onKey: (KeyEvent) -> Boolean = { false },
    content: @Composable () -> Unit
) {
    val visible = remember { MutableTransitionState(false) }
    visible.targetState = expanded
    val transition = rememberTransition(visible, label = "Panel")
    val progress by transition.animateFloat(
        transitionSpec = { tween(if (targetState) 180 else 120) },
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
                        transformOrigin = provider.transformOrigin
                    },
                shape = config.shape ?: defaultShape,
                color = cardColor,
                shadowElevation = panelElevation,
                content = content
            )
        }
    }
}
