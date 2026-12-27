package com.hamster.destop.component.function

import androidx.compose.ui.graphics.TransformOrigin

/** Left、Right 对应窗口的物理方向，不随文字排版方向改变。 */
enum class PopupDirection(internal val transformOrigin: TransformOrigin) {
    Top(TransformOrigin(0.5f, 1f)),
    Bottom(TransformOrigin(0.5f, 0f)),
    Left(TransformOrigin(1f, 0.5f)),
    Right(TransformOrigin(0f, 0.5f))
}
