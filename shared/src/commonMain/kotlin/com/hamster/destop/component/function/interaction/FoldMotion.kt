package com.hamster.destop.component.function.interaction

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.layout
import com.hamster.destop.component.parameter.componentStyle
import kotlin.math.abs
import kotlin.math.roundToInt

/** 高度与箭头共用时间轴。箭头素材自带缓动，高度在布局时单独应用曲线。 */
@Composable
internal fun rememberFoldProgress(expanded: Boolean, enter: Int, exit: Int = enter): State<Float> {
    val target = if (expanded) 1f else 0f
    if (componentStyle.reduceMotion) return rememberUpdatedState(target)
    val progress = remember { Animatable(target) }
    LaunchedEffect(target, enter, exit) {
        val remaining = abs(target - progress.value)
        val duration = if (expanded) enter else exit
        if (remaining > 0f) progress.animateTo(target, tween((duration * remaining).roundToInt(), easing = LinearEasing))
    }
    return progress.asState()
}

@Composable
internal fun FoldContent(expanded: Boolean, progress: State<Float>, content: @Composable () -> Unit) {
    val visible by remember(progress) { derivedStateOf { progress.value > 0f } }
    if (!expanded && !visible) return
    Box(Modifier.clipToBounds().layout { measurable, constraints ->
        val child = measurable.measure(constraints.copy(minHeight = 0))
        val height = (child.height * FastOutSlowInEasing.transform(progress.value)).roundToInt()
        layout(child.width, height.coerceAtLeast(constraints.minHeight)) { child.place(0, 0) }
    }) { content() }
}
