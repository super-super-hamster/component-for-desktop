package com.hamster.destop.component

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.CacheDrawScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.toSize
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShapeSmall
import kotlin.math.PI
import kotlin.math.cos
import kotlinx.coroutines.flow.collectLatest

enum class SkeletonAnimation { Shimmer, Pulse, None }

/** Local 在各自区域内同步播放，Shared 在同一根布局中共用一道流光。 */
enum class SkeletonSyncMode { Local, Shared }

/** 同一个状态只启动一个动画时钟。没有骨架屏正在加载时保留进度并自动暂停。 */
@Composable
fun rememberSkeletonState(
    animation: SkeletonAnimation = SkeletonAnimation.Shimmer,
    durationMillis: Int = 1500,
    autoPlay: Boolean = true,
    initialProgress: Float = 0f,
    syncMode: SkeletonSyncMode = SkeletonSyncMode.Shared
): SkeletonState {
    val reduced = componentStyle.reduceMotion
    val state = remember(animation, durationMillis, autoPlay, initialProgress, syncMode) {
        SkeletonState(animation, durationMillis, autoPlay, initialProgress, syncMode)
    }
    SideEffect { state.motionAllowed = !reduced }
    LaunchedEffect(state) {
        snapshotFlow { state.isPlaying }.collectLatest { playing ->
            if (!playing) return@collectLatest
            var previous: Long? = null
            while (true) {
                withInfiniteAnimationFrameNanos { now ->
                    previous?.let { state.advance(now - it) }
                    previous = now
                }
            }
        }
    }
    return state
}

@Stable
class SkeletonState internal constructor(
    val animation: SkeletonAnimation,
    val durationMillis: Int,
    private val autoPlay: Boolean,
    private val initialProgress: Float,
    val syncMode: SkeletonSyncMode
) {
    init {
        require(durationMillis > 0) { "动画周期必须为正数" }
        require(initialProgress in 0f..1f) { "初始进度必须在 0 到 1 之间" }
    }

    private val participants = mutableStateListOf<State<Rect>>()
    internal var motionAllowed by mutableStateOf(true)
    private var playRequested by mutableStateOf(autoPlay)
    var progress by mutableFloatStateOf(initialProgress)
        private set
    val isPlaying: Boolean
        get() = motionAllowed && playRequested && animation != SkeletonAnimation.None && participants.isNotEmpty()

    fun play() { playRequested = true }
    fun pause() { playRequested = false }

    fun stop() {
        pause()
        progress = 0f
    }

    /** 跳转不改变播放状态，手动拖动进度时可先调用 [pause]。 */
    fun seekTo(value: Float) {
        require(!value.isNaN()) { "动画进度不能为 NaN" }
        progress = value.coerceIn(0f, 1f)
    }

    fun reset() {
        progress = initialProgress
        playRequested = autoPlay
    }

    internal fun advance(elapsedNanos: Long) {
        if (isPlaying) progress = ((progress + elapsedNanos / (durationMillis * 1_000_000.0)) % 1.0).toFloat()
    }

    internal fun attach(bounds: State<Rect>) { participants.add(bounds) }
    internal fun detach(bounds: State<Rect>) { participants.remove(bounds) }

    // 仅在成员或位置变化时重新计算，绘制每帧时共享同一个结果。
    internal val sharedBounds by derivedStateOf {
        var result = Rect.Zero
        for (participant in participants) {
            val rect = participant.value
            if (rect.isEmpty) continue
            result = if (result.isEmpty) rect else Rect(
                minOf(result.left, rect.left), minOf(result.top, rect.top),
                maxOf(result.right, rect.right), maxOf(result.bottom, rect.bottom)
            )
        }
        result
    }
}

/** 图片和占位区域共用 [size] 与 [shape]，加载完成后不会改变尺寸。 */
@Composable
fun ImageSkeleton(
    loading: Boolean = true,
    modifier: Modifier = Modifier,
    state: SkeletonState? = null,
    size: DpSize = DpSize(160.dp, 100.dp),
    shape: Shape = squircleShapeSmall,
    color: Color = componentStyle.track,
    highlightColor: Color = if (componentStyle.dark) componentStyle.pressed else componentStyle.surface,
    transitionDurationMillis: Int = 200,
    announceLoading: Boolean = true,
    content: @Composable BoxScope.() -> Unit = {}
) {
    require(size.width > 0.dp && size.height > 0.dp) { "图片骨架屏宽高必须为正数" }
    SkeletonContainer(
        loading, modifier.size(size).clip(shape), transitionDurationMillis,
        placeholder = {
            SkeletonPlaceholder(state ?: rememberSkeletonState(), color, highlightColor, announceLoading, Modifier.fillMaxSize()) {
                val bounds = Rect(Offset.Zero, this.size)
                Path().apply { addRect(bounds) }
            }
        }
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center, content = content)
    }
}

/** [lineFractions] 非空时直接指定各行比例及行数。加载完成后由正文决定实际高度。 */
@Composable
fun TextSkeleton(
    loading: Boolean = true,
    modifier: Modifier = Modifier,
    state: SkeletonState? = null,
    width: Dp = Dp.Unspecified,
    lineHeight: Dp = 14.dp,
    lines: Int = 1,
    lineSpacing: Dp = 8.dp,
    lastLineFraction: Float = 0.6f,
    lineFractions: List<Float>? = null,
    shape: Shape = squircleShapeSmall,
    color: Color = componentStyle.track,
    highlightColor: Color = if (componentStyle.dark) componentStyle.pressed else componentStyle.surface,
    transitionDurationMillis: Int = 200,
    announceLoading: Boolean = true,
    content: @Composable () -> Unit = {}
) {
    require(width == Dp.Unspecified || width > 0.dp) { "文字骨架屏宽度必须为正数" }
    require(lineHeight > 0.dp && lineSpacing >= 0.dp) { "行高必须为正数，行距不能为负数" }
    val count = lineFractions?.size ?: lines
    require(count > 0) { "文字骨架屏至少需要一行" }
    val valid = lineFractions?.all { it > 0f && it <= 1f }
        ?: (count == 1 || (lastLineFraction > 0f && lastLineFraction <= 1f))
    require(valid) { "行宽比例必须大于 0 且不超过 1" }
    val sized = if (width == Dp.Unspecified) modifier.fillMaxWidth() else modifier.width(width)
    SkeletonContainer(loading, sized, transitionDurationMillis, placeholder = {
        val height = lineHeight * count + lineSpacing * (count - 1)
        SkeletonPlaceholder(
            state ?: rememberSkeletonState(), color, highlightColor, announceLoading,
            Modifier.fillMaxWidth().height(height).clipToBounds()
        ) {
            // 合并为一条路径，所有行共用同一条渐变。
            val path = Path()
            val step = (lineHeight + lineSpacing).toPx()
            repeat(count) { index ->
                val fraction = lineFractions?.get(index)
                    ?: if (count > 1 && index == count - 1) lastLineFraction else 1f
                val rowSize = Size(size.width * fraction, lineHeight.toPx())
                val outline = shape.createOutline(rowSize, layoutDirection, this)
                val row = Path().apply { addOutline(outline) }
                path.addPath(row, Offset(0f, step * index))
            }
            path
        }
    }, content = content)
}

@Composable
private fun SkeletonContainer(
    loading: Boolean,
    modifier: Modifier,
    transitionDurationMillis: Int,
    placeholder: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    require(transitionDurationMillis >= 0) { "过渡时长不能为负数" }
    if (componentStyle.reduceMotion || transitionDurationMillis == 0) {
        Box(modifier) { if (loading) placeholder() else content() }
    } else {
        Crossfade(loading, modifier, tween(transitionDurationMillis), label = "Skeleton") { pending ->
            if (pending) placeholder() else content()
        }
    }
}

@Composable
private fun SkeletonPlaceholder(
    state: SkeletonState,
    color: Color,
    highlightColor: Color,
    announceLoading: Boolean,
    modifier: Modifier,
    outline: CacheDrawScope.() -> Path
) {
    val bounds = remember { mutableStateOf(Rect.Zero) }
    val reduced = componentStyle.reduceMotion
    DisposableEffect(state, reduced) {
        if (!reduced) state.attach(bounds)
        onDispose { state.detach(bounds) }
    }
    val shared = state.animation == SkeletonAnimation.Shimmer && state.syncMode == SkeletonSyncMode.Shared
    val positioned = if (shared) modifier.onGloballyPositioned {
        bounds.value = Rect(it.positionInRoot(), it.size.toSize())
    } else modifier
    Spacer(positioned.semantics { if (announceLoading) progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate }
        .drawWithCache {
            val path = outline()
            val area = if (shared) state.sharedBounds else Rect(Offset.Zero, size)
            val origin = if (shared) area.topLeft - bounds.value.topLeft else Offset.Zero
            val tilt = 0.2679492f // tan(15°)
            val extent = area.width + tilt * area.height
            val halfWidth = (area.width * 0.24f).coerceIn(24.dp.toPx(), 144.dp.toPx())
            val offset = Offset(1f, tilt) * (halfWidth / (1 + tilt * tilt))
            // 渐变仅随颜色、位置或尺寸变化重建，逐帧只平移画布，裁剪路径留在原地。
            val shimmer = if (!reduced && state.motionAllowed && state.animation == SkeletonAnimation.Shimmer) {
                Brush.linearGradient(listOf(color, highlightColor, color), origin - offset, origin + offset)
            } else null
            onDrawBehind {
                when (if (reduced || !state.motionAllowed) SkeletonAnimation.None else state.animation) {
                    SkeletonAnimation.None -> drawPath(path, color)
                    SkeletonAnimation.Pulse -> {
                        val intensity = (1 - cos(2 * PI * state.progress)).toFloat() / 2
                        drawPath(path, lerp(color, highlightColor, intensity))
                    }
                    SkeletonAnimation.Shimmer -> {
                        val x = (extent + 2 * halfWidth) * state.progress - halfWidth
                        if (shimmer != null) clipPath(path) {
                            translate(left = x) { drawRect(shimmer, topLeft = Offset(-x, 0f)) }
                        }
                    }
                }
            }
        })
}
