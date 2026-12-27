package com.hamster.destop.component.function

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.window.PopupPositionProvider
import com.hamster.destop.component.parameter.PopupConfig

/** Left、Right 对应窗口的物理方向，不随文字排版方向改变。 */
enum class PopupDirection(internal val transformOrigin: TransformOrigin) {
    Top(TransformOrigin(0.5f, 1f)),
    Bottom(TransformOrigin(0.5f, 0f)),
    Left(TransformOrigin(1f, 0.5f)),
    Right(TransformOrigin(0f, 0.5f))
}

@Composable
internal fun rememberAnchoredPopupPositionProvider(
    direction: PopupDirection,
    spacing: Dp,
    autoFlip: Boolean = true,
    offset: DpOffset = DpOffset.Zero
): AnchoredPopupPositionProvider {
    val density = LocalDensity.current
    return remember(direction, spacing, autoFlip, offset, density) {
        with(density) {
            AnchoredPopupPositionProvider(
                direction = direction,
                spacing = spacing.roundToPx(),
                autoFlip = autoFlip,
                offset = IntOffset(offset.x.roundToPx(), offset.y.roundToPx())
            )
        }
    }
}

internal interface PanelPositionProvider : PopupPositionProvider {
    val availableSize: IntSize?
    val transformOrigin: TransformOrigin
}

internal class AnchoredPopupPositionProvider(
    private val direction: PopupDirection,
    private val spacing: Int,
    private val autoFlip: Boolean,
    private val offset: IntOffset = IntOffset.Zero
) : PanelPositionProvider {
    override val transformOrigin get() = actualDirection.transformOrigin
    var anchorCenter by mutableStateOf(IntOffset.Zero)
        private set
    var actualDirection by mutableStateOf(direction)
        private set
    override var availableSize by mutableStateOf<IntSize?>(null)
        private set

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        // 先平移定位基准，让偏移同时参与方向翻转和窗口边界限制。
        val anchor = anchorBounds.translate(offset)
        val width = popupContentSize.width
        val height = popupContentSize.height
        val top = anchor.top - spacing
        val bottom = windowSize.height - anchor.bottom - spacing
        val left = anchor.left - spacing
        val right = windowSize.width - anchor.right - spacing
        // 两侧都放不下时优先使用空间较大的一侧。
        val side = if (!autoFlip) direction else when (direction) {
            PopupDirection.Top -> if (top < height && bottom > top) PopupDirection.Bottom else direction
            PopupDirection.Bottom -> if (bottom < height && top > bottom) PopupDirection.Top else direction
            PopupDirection.Left -> if (left < width && right > left) PopupDirection.Right else direction
            PopupDirection.Right -> if (right < width && left > right) PopupDirection.Left else direction
        }
        actualDirection = side
        // 取可用空间较大一侧作为测量上限，避免因面板被缩小而反复翻转。
        // 显式固定方向时按原有规则平移到窗口内，贴边时仍能操作面板。
        availableSize = if (!autoFlip) windowSize else when (direction) {
            PopupDirection.Top, PopupDirection.Bottom ->
                IntSize(windowSize.width, maxOf(top, bottom).coerceIn(0, windowSize.height))
            PopupDirection.Left, PopupDirection.Right ->
                IntSize(maxOf(left, right).coerceIn(0, windowSize.width), windowSize.height)
        }
        val x = when (side) {
            PopupDirection.Left -> anchor.left - spacing - width
            PopupDirection.Right -> anchor.right + spacing
            else -> anchor.center.x - width / 2
        }
        val y = when (side) {
            PopupDirection.Top -> anchor.top - spacing - height
            PopupDirection.Bottom -> anchor.bottom + spacing
            else -> anchor.center.y - height / 2
        }
        val position = IntOffset(
            x.coerceIn(0, (windowSize.width - width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - height).coerceAtLeast(0))
        )
        anchorCenter = anchorBounds.center - position
        return position
    }
}

@Composable
internal fun rememberMenuPositionProvider(point: IntOffset?, config: PopupConfig, minHeight: Dp): MenuPositionProvider {
    val density = LocalDensity.current
    return remember(point, config, minHeight, density) {
        with(density) {
            MenuPositionProvider(
                point, config.direction, config.spacing.roundToPx(), config.autoFlip,
                IntOffset(config.horizontalOffset.roundToPx(), config.verticalOffset.roundToPx()),
                minOf(minHeight, config.size?.maxHeight ?: Dp.Infinity).roundToPx()
            )
        }
    }
}

/** 鼠标位置相对于触发区域，键盘唤起时以区域中心为起点。两个轴可独立翻转。 */
internal class MenuPositionProvider(
    private val point: IntOffset?,
    private val direction: PopupDirection,
    private val spacing: Int,
    private val autoFlip: Boolean,
    private val offset: IntOffset,
    private val minHeight: Int = 0
) : PanelPositionProvider {
    override var availableSize by mutableStateOf<IntSize?>(null)
        private set
    override var transformOrigin by mutableStateOf(TransformOrigin(0f, 0f))
        private set
    private var lastCursor: IntOffset? = null
    private var lastWindow: IntSize? = null
    private var useTop = false

    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize
    ): IntOffset {
        val cursor = (point?.let { anchorBounds.topLeft + it } ?: anchorBounds.center) + offset
        val left = cursor.x - spacing
        val right = windowSize.width - cursor.x - spacing
        val above = cursor.y - spacing
        val below = windowSize.height - cursor.y - spacing
        val width = popupContentSize.width
        val height = popupContentSize.height
        val useLeft = preferStart(direction == PopupDirection.Left, left, right, width)
        // 同一次打开时固定纵向展开方向，子菜单变高后在原来的一侧滚动。
        if (cursor != lastCursor || windowSize != lastWindow) {
            useTop = preferStart(direction == PopupDirection.Top, above, below, maxOf(height, minHeight))
            lastCursor = cursor
            lastWindow = windowSize
        }
        transformOrigin = TransformOrigin(if (useLeft) 1f else 0f, if (useTop) 1f else 0f)
        val room = if (useTop) above else below
        availableSize = if (autoFlip) {
            IntSize(windowSize.width, room.coerceIn(0, windowSize.height))
        } else windowSize
        val x = if (useLeft) left - width else cursor.x + spacing
        val y = if (useTop) above - height else cursor.y + spacing
        return IntOffset(
            x.coerceIn(0, (windowSize.width - width).coerceAtLeast(0)),
            y.coerceIn(0, (windowSize.height - height).coerceAtLeast(0))
        )
    }

    private fun preferStart(start: Boolean, before: Int, after: Int, extent: Int): Boolean = when {
        !autoFlip -> start
        start -> before >= extent || before >= after
        else -> after < extent && before > after
    }
}
