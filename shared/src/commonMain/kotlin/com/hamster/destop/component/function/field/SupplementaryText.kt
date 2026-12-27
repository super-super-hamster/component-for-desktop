package com.hamster.destop.component.function.field

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp

/** 在编辑区上单独绘制预览，避免补充内容进入光标、选区、剪贴板或输入法。 */
@Composable
internal fun SupplementaryText(
    text: String,
    style: TextStyle,
    singleLine: Boolean,
    scroll: ScrollState,
    modifier: Modifier,
    alignTop: Boolean,
    layout: () -> TextLayoutResult?
) {
    val measurer = rememberTextMeasurer()
    Box(modifier.clipToBounds().drawWithCache {
        val source = layout() ?: return@drawWithCache onDrawBehind {}
        val end = source.getCursorRect(source.layoutInput.text.length)
        // 用占位符为末行已有文字留出空间，预览换行后从左边缘继续。
        val indent = if (singleLine) 0f else end.left.coerceIn(0f, size.width)
        val preview = measurer.measure(
            text = AnnotatedString(if (indent > 0f) "\uFFFC$text" else text),
            style = style.copy(color = style.color.copy(alpha = style.color.alpha * 0.5f)),
            softWrap = !singleLine,
            constraints = if (singleLine) Constraints() else Constraints(maxWidth = size.width.toInt()),
            placeholders = if (indent > 0f) {
                listOf(AnnotatedString.Range(Placeholder(indent.toSp(), 0.sp, PlaceholderVerticalAlign.AboveBaseline), 0, 1))
            } else emptyList()
        )
        val top = if (alignTop) 0f else (size.height - source.size.height).coerceAtLeast(0f) / 2f
        val y = top + source.lastBaseline - preview.firstBaseline
        onDrawBehind {
            val origin = if (singleLine) Offset(end.left - scroll.value, y) else Offset(0f, y - scroll.value)
            drawText(preview, topLeft = origin)
        }
    })
}
