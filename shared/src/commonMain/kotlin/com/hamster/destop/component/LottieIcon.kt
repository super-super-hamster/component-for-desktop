package com.hamster.destop.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.interaction.rememberFoldProgress
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall
import component.shared.generated.resources.Res
import component.shared.generated.resources.eraser_line
import component.shared.generated.resources.eye_close_line
import component.shared.generated.resources.eye_line
import component.shared.generated.resources.right_line
import component.shared.generated.resources.search_line
import io.github.alexzhirkevich.compottie.LottieComposition
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlin.math.abs
import kotlin.math.roundToInt
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

internal class LottieIconSpec(
    val fileName: String,
    val durationMillis: Int,
    val endProgress: Float = 1f,
    val fallback: (Boolean) -> DrawableResource
)

internal object LottieIcons {
    val Eye = LottieIconSpec("eye_close_line.json", 500, 18f / 30f) { closed ->
        if (closed) Res.drawable.eye_close_line else Res.drawable.eye_line
    }
    val Eraser = LottieIconSpec("eraser_line.json", 800) { Res.drawable.eraser_line }
    val Search = LottieIconSpec("search_line.json", 1200) { Res.drawable.search_line }
}

private fun Color.filter() = if (this == Color.Unspecified) null else ColorFilter.tint(this)

@Composable
internal fun FoldArrow(progress: State<Float>, modifier: Modifier, tint: Color) {
    val composition = rememberIconComposition("right_to_down.json")
    if (composition == null) {
        Image(painterResource(Res.drawable.right_line), null,
            modifier.graphicsLayer { rotationZ = progress.value * 90f }, colorFilter = tint.filter())
    } else {
        // 有效动作在 0 到 15 帧，跳过末尾的静止帧。
        LottieImage(composition, { progress.value * (15f / 18f) }, modifier, tint)
    }
}

private val arrowEasing = CubicBezierEasing(0.34f, 0f, 0.26f, 1f)

/** 素材本身旋转 90°，外层从 90° 同步旋转至 180°，合成向下到向上的翻转。 */
@Composable
internal fun DropdownArrow(expanded: Boolean, modifier: Modifier, tint: Color) {
    val progress = rememberFoldProgress(expanded, ComponentMotion.open, ComponentMotion.close)
    FoldArrow(progress, modifier.graphicsLayer {
        rotationZ = 90f + 90f * arrowEasing.transform(progress.value)
    }, tint)
}

@Composable
internal fun rememberCheckComposition() = rememberIconComposition("check_line.json")

@Composable
internal fun rememberIconComposition(fileName: String) = rememberIconResult(fileName).value

@Composable
private fun rememberIconResult(fileName: String) =
    rememberLottieComposition(fileName) {
        LottieCompositionSpec.JsonString(
            Res.readBytes("files/animations/$fileName").decodeToString()
        )
    }

/** 图标保持可见。按完整时间轴的时长匀速播放到目标帧，切换方向时从当前帧继续。 */
@Composable
internal fun LottieIcon(
    icon: LottieIconSpec,
    atEnd: Boolean,
    modifier: Modifier = Modifier.size(20.dp),
    tint: Color = if (componentStyle.dark) componentStyle.text else Color.Unspecified
) {
    val composition = rememberIconComposition(icon.fileName) ?: return Image(
        painterResource(icon.fallback(atEnd)), null, modifier, colorFilter = tint.filter())
    val targetProgress = if (atEnd) icon.endProgress else 0f
    if (componentStyle.reduceMotion) {
        LottieImage(composition, { targetProgress }, modifier, tint)
        return
    }
    val progress = remember(composition) { Animatable(targetProgress) }
    LaunchedEffect(composition, targetProgress) {
        val distance = abs(targetProgress - progress.value)
        if (distance > 0f) {
            progress.animateTo(targetProgress, tween((icon.durationMillis * distance).roundToInt(), easing = LinearEasing))
        }
    }
    LottieImage(composition, { progress.value }, modifier, tint)
}

/** 首帧为静止图标。每次 [playCount] 增加时从头播放一次，结束后回到首帧。 */
@Composable
internal fun LottieIcon(
    icon: LottieIconSpec,
    playCount: Int,
    modifier: Modifier = Modifier.size(20.dp),
    tint: Color = if (componentStyle.dark) componentStyle.text else Color.Unspecified,
    onFinished: (Int) -> Unit
) {
    val result = rememberIconResult(icon.fileName)
    val composition = result.value
    val reduced = componentStyle.reduceMotion
    val finished by rememberUpdatedState(onFinished)
    val progress = remember(icon) { Animatable(0f) }
    LaunchedEffect(playCount, result.isComplete, reduced) {
        progress.snapTo(0f)
        if (playCount == 0 || (!reduced && !result.isComplete)) return@LaunchedEffect
        if (!reduced && composition != null) {
            progress.animateTo(1f, tween(icon.durationMillis, easing = LinearEasing))
            progress.snapTo(0f)
        }
        finished(playCount)
    }
    if (composition == null) {
        Image(painterResource(icon.fallback(false)), null, modifier, colorFilter = tint.filter())
    } else {
        LottieImage(composition, { progress.value }, modifier, tint)
    }
}

/** 普通勾选保留原有描边动画，只有半选与全选互换时才加载路径变形。 */
@Composable
internal fun CheckMark(state: ToggleableState, size: Dp, tint: Color) {
    val check = rememberCheckComposition()
    val mixed = state == ToggleableState.Indeterminate
    val checked = state == ToggleableState.On
    val reduced = componentStyle.reduceMotion
    var last by remember { mutableStateOf(state) }
    val modifier = Modifier.fillMaxSize(0.8f)
    if (!reduced && (mixed || checked && last == ToggleableState.Indeterminate)) {
        val progress = remember { Animatable(if (last == ToggleableState.On) 1f else 0f) }
        val result = rememberIconResult("minus_to_check.json")
        val composition = result.value
        LaunchedEffect(state, composition) {
            if (composition == null) return@LaunchedEffect
            if (mixed) last = state
            val target = if (mixed) 0f else 1f
            val duration = (abs(target - progress.value) * ComponentMotion.checkMorph).roundToInt()
            if (duration > 0) progress.animateTo(target, tween(duration, easing = LinearEasing))
            last = state
        }
        if (composition != null) {
            LottieImage(composition, { progress.value * (11f / 12f) }, modifier, tint)
            return
        }
        // 首次解码时保留上一帧，避免先跳到目标图形再回放。
        if (!result.isComplete && last == ToggleableState.On) {
            CheckIcon(check, visible = true, modifier = modifier, tint = tint)
            return
        }
    } else {
        SideEffect { last = state }
    }
    if (mixed) {
        Box(Modifier.width(size * 0.48f).height(size * 0.1f).background(tint, squircleShapeSmall))
    } else CheckIcon(check, visible = checked, modifier = modifier, tint = tint)
}

/** 初次显示时保持末帧，后续每次由隐藏切换到显示时播放一次。 */
@Composable
internal fun CheckIcon(
    composition: LottieComposition? = rememberCheckComposition(),
    visible: Boolean,
    modifier: Modifier = Modifier,
    tint: Color = if (componentStyle.dark) componentStyle.text else Color.Unspecified,
    durationMillis: Int = 300
) {
    val reduced = componentStyle.reduceMotion
    val progress = remember(reduced) { Animatable(if (visible) 1f else 0f) }
    val opacity = remember(reduced) { Animatable(if (visible) 1f else 0f) }
    val fading by remember(opacity) { derivedStateOf { opacity.value > 0f } }
    if (!reduced && (visible || fading)) {
        LaunchedEffect(visible, composition) {
            if (visible) {
                opacity.snapTo(1f)
                if (composition != null && progress.value < 1f) {
                    progress.animateTo(1f, tween(durationMillis))
                }
            } else {
                opacity.animateTo(0f, tween(100))
                progress.snapTo(0f)
            }
        }
    }
    Box(modifier.graphicsLayer { alpha = if (reduced) 1f else opacity.value }, contentAlignment = Alignment.Center) {
        if (!visible && (reduced || !fading)) return@Box
        if (composition == null) {
            Text("✓", color = tint)
        } else {
            LottieImage(composition, { if (reduced) 1f else progress.value }, Modifier.fillMaxSize(), tint)
        }
    }
}

@Composable
internal fun LottieImage(
    composition: LottieComposition,
    progress: () -> Float,
    modifier: Modifier,
    tint: Color
) {
    Image(
        painter = rememberLottiePainter(composition, progress = progress),
        contentDescription = null,
        colorFilter = tint.filter(),
        modifier = modifier
    )
}
