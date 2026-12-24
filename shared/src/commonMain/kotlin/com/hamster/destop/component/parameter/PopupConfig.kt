package com.hamster.destop.component.parameter

import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.PopupDirection

/**
 * 列表面板的公共配置。[horizontalOffset] 向右为正，[verticalOffset] 向下为正。
 * [size] 和 [shape] 留空时沿用各组件的默认尺寸和形状，单独修改位置不影响外观。
 */
data class PopupConfig(
    val direction: PopupDirection = PopupDirection.Bottom,
    val spacing: Dp = 6.dp,
    val autoFlip: Boolean = true,
    val horizontalOffset: Dp = 0.dp,
    val verticalOffset: Dp = 0.dp,
    val size: PopupSize? = null,
    val shape: Shape? = null
) {
    internal val offset get() = DpOffset(horizontalOffset, verticalOffset)
}

/** 宽度留空时跟随锚点宽度。 */
data class PopupSize(val width: Dp? = null, val maxHeight: Dp = 280.dp) {
    init {
        require(width == null || width.value > 0f) { "width 必须为正数" }
        require(maxHeight.value > 0f) { "maxHeight 必须为正数" }
    }
}
