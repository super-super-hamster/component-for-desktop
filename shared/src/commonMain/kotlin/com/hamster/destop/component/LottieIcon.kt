package com.hamster.destop.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.parameter.componentStyle
import component.shared.generated.resources.Res
import component.shared.generated.resources.eraser_line
import component.shared.generated.resources.eye_close_line
import component.shared.generated.resources.eye_line
import component.shared.generated.resources.right_line
import io.github.alexzhirkevich.compottie.LottieComposition
import io.github.alexzhirkevich.compottie.LottieCompositionSpec
import io.github.alexzhirkevich.compottie.rememberLottieComposition
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

internal class LottieIconSpec(
    val fileName: String,
    val durationMillis: Int,
    val endProgress: Float = 1f,
    val fallback: @Composable (Modifier, Boolean) -> Unit
)

internal object LottieIcons {
    // 末尾为静止帧，反向播放直接从动作结束帧开始。
    val Eye = LottieIconSpec("eye_close_line.json", 500, 18f / 30f) { modifier, closed ->
        val drawable = if (closed) Res.drawable.eye_close_line else Res.drawable.eye_line
        Image(painterResource(drawable), null, modifier)
    }
    val FoldArrow = LottieIconSpec("right_to_down.json", 300, 15f / 18f) { modifier, expanded ->
        Image(painterResource(Res.drawable.right_line), null, modifier.rotate(if (expanded) 90f else 0f))
    }
    val Eraser = LottieIconSpec("eraser_line.json", 800) { modifier, _ ->
        Image(painterResource(Res.drawable.eraser_line), null, modifier)
    }
}

@Composable
internal fun rememberCheckComposition() = rememberIconComposition("check_line.json")

@Composable
internal fun rememberIconComposition(fileName: String): LottieComposition? {
    val composition by rememberLottieComposition(fileName) {
        LottieCompositionSpec.JsonString(
            Res.readBytes("files/animations/$fileName").decodeToString()
        )
    }
    return composition
}

/** 图标保持可见。按完整时间轴的时长匀速播放到目标帧，切换方向时从当前帧继续。 */
@Composable
internal fun LottieIcon(
    icon: LottieIconSpec,
    atEnd: Boolean,
    modifier: Modifier = Modifier.size(20.dp),
    tint: Color = if (componentStyle.dark) componentStyle.text else Color.Unspecified
) {
    val composition = rememberIconComposition(icon.fileName) ?: return icon.fallback(modifier, atEnd)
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
    tint: Color = if (componentStyle.dark) componentStyle.text else Color.Unspecified
) {
    val composition = rememberIconComposition(icon.fileName) ?: return icon.fallback(modifier, false)
    if (componentStyle.reduceMotion) {
        LottieImage(composition, { 0f }, modifier, tint)
        return
    }
    val progress = remember(composition) { Animatable(0f) }
    LaunchedEffect(composition, playCount) {
        if (playCount == 0) return@LaunchedEffect
        progress.snapTo(0f)
        progress.animateTo(1f, tween(icon.durationMillis, easing = LinearEasing))
        progress.snapTo(0f)
    }
    LottieImage(composition, { progress.value }, modifier, tint)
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
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    if (componentStyle.reduceMotion) {
        Box(modifier, contentAlignment = Alignment.Center) {
            if (visible) {
                if (composition == null) Text("✓", color = tint)
                else LottieImage(composition, { 1f }, Modifier.fillMaxSize(), tint)
            }
        }
        return
    }
    val opacity by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(if (visible) 0 else 100),
        label = "LottieIconOpacity"
    )
    LaunchedEffect(visible, composition) {
        if (!visible) {
            delay(100)
            progress.snapTo(0f)
        } else if (composition != null && progress.value < 1f) {
            progress.animateTo(1f, tween(durationMillis))
        }
    }
    Box(modifier.alpha(opacity), contentAlignment = Alignment.Center) {
        if (!visible && opacity == 0f) return@Box
        if (composition == null) {
            Text("✓", color = tint)
        } else {
            LottieImage(composition, { progress.value }, Modifier.fillMaxSize(), tint)
        }
    }
}

@Composable
private fun LottieImage(
    composition: LottieComposition,
    progress: () -> Float,
    modifier: Modifier,
    tint: Color
) {
    Image(
        painter = rememberLottiePainter(composition, progress = progress),
        contentDescription = null,
        colorFilter = if (tint == Color.Unspecified) null else ColorFilter.tint(tint),
        modifier = modifier
    )
}
