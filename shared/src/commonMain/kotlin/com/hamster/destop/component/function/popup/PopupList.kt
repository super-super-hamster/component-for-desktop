package com.hamster.destop.component.function.popup

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.ComponentOpacity
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall

internal val popupItemMinHeight = 40.dp
internal val popupItemPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)

@Composable
internal fun Modifier.popupItem(
    enabled: Boolean,
    highlighted: Boolean,
    disabledAlpha: Float = ComponentOpacity.DisabledOption
) = fillMaxWidth()
    .clip(squircleShapeSmall)
    .background(if (enabled && highlighted) componentStyle.hover else Color.Transparent)
    .alpha(if (enabled) 1f else disabledAlpha)

@Composable
internal fun PopupList(
    highlightedIndex: Int,
    modifier: Modifier = Modifier,
    list: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(6.dp),
    content: LazyListScope.() -> Unit
) {
    LaunchedEffect(list, highlightedIndex) {
        if (highlightedIndex < 0) return@LaunchedEffect
        val layout = list.layoutInfo
        val item = layout.visibleItemsInfo.firstOrNull { it.index == highlightedIndex }
        if (item == null || item.offset < 0 || item.offset + item.size > layout.viewportEndOffset) {
            list.scrollToItem(highlightedIndex)
        }
    }
    LazyColumn(modifier = modifier, state = list, contentPadding = contentPadding, content = content)
}
