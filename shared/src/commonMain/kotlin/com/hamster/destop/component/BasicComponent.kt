package com.hamster.destop.component

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.triStateToggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipScope
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect as ComposeBlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hamster.destop.component.function.PopupDirection
import com.hamster.destop.component.function.interaction.CardResizeBox
import com.hamster.destop.component.function.interaction.controlFeedback
import com.hamster.destop.component.function.interaction.controlOpacity
import com.hamster.destop.component.function.interaction.platformShortcutLabel
import com.hamster.destop.component.function.interaction.popIn
import com.hamster.destop.component.function.popup.rememberAnchoredPopupPositionProvider
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.cardColor
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.greenLight
import com.hamster.destop.component.parameter.shadowColor
import com.hamster.destop.component.parameter.squircleShape
import com.hamster.destop.component.parameter.squircleShapeSmall
import io.github.alexzhirkevich.compottie.ExperimentalCompottieApi
import io.github.alexzhirkevich.compottie.dynamic.rememberLottieDynamicProperties
import io.github.alexzhirkevich.compottie.rememberLottiePainter
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.delay

enum class CardEdge { Left, Right, Top, Bottom }

private val defaultCardPadding = PaddingValues(horizontal = 20.dp, vertical = 1.dp)

@Composable
fun ContentColumnCard(
    modifier: Modifier = Modifier,
    color: Color = componentStyle.surface,
    outerPadding: PaddingValues = defaultCardPadding,
    resizeLeft: Boolean = false,
    resizeRight: Boolean = false,
    resizeTop: Boolean = false,
    resizeBottom: Boolean = false,
    minWidth: Dp = 0.dp,
    minHeight: Dp = 0.dp,
    onResize: ((CardEdge, Dp) -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    CardResizeBox(
        modifier, outerPadding, minWidth, minHeight,
        resizeLeft, resizeRight, resizeTop, resizeBottom, onResize
    ) {
        ContentCard(color) { Column(modifier = Modifier.fillMaxWidth(), content = content) }
    }
}

@Composable
fun ContentRowCard(
    modifier: Modifier = Modifier,
    color: Color = componentStyle.surface,
    outerPadding: PaddingValues = defaultCardPadding,
    resizeLeft: Boolean = false,
    resizeRight: Boolean = false,
    resizeTop: Boolean = false,
    resizeBottom: Boolean = false,
    minWidth: Dp = 0.dp,
    minHeight: Dp = 0.dp,
    onResize: ((CardEdge, Dp) -> Unit)? = null,
    content: @Composable RowScope.() -> Unit
) {
    CardResizeBox(
        modifier, outerPadding, minWidth, minHeight,
        resizeLeft, resizeRight, resizeTop, resizeBottom, onResize
    ) {
        ContentCard(color) { Row(modifier = Modifier.fillMaxHeight(), content = content) }
    }
}

@Composable
private fun ContentCard(color: Color, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.shadow(
            elevation = 2.dp,
            shape = squircleShape,
            clip = false,
            spotColor = shadowColor,
            ambientColor = shadowColor
        ),
        colors = CardDefaults.cardColors(containerColor = color, contentColor = componentStyle.text),
        shape = squircleShape,
        content = content
    )
}

/** 保留 Material 的触发、互斥和关闭逻辑。减少动态效果时只显示最终帧。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberHintState(): TooltipState {
    val reduced = componentStyle.reduceMotion
    return key(reduced) {
        val state = rememberTooltipState(isPersistent = true)
        if (!reduced) state else remember(state) {
            object : TooltipState by state {
                override val transition = MutableTransitionState(true)
                override val isVisible get() = state.transition.targetState
            }
        }
    }
}

/** 提示偏移量 [horizontalOffset] 向右为正，[verticalOffset] 向下为正。 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Tooltip(
    text: String,
    modifier: Modifier = Modifier,
    direction: PopupDirection = PopupDirection.Top,
    backgroundColor: Color = if (componentStyle.reduceTransparency) shadowColor else shadowColor.copy(alpha = 0.9f),
    textColor: Color = Color.White,
    fontSize: TextUnit = 12.sp,
    spacing: Dp = 6.dp,
    maxWidth: Dp = 240.dp,
    delayMillis: Long = 400L,
    enabled: Boolean = true,
    autoFlip: Boolean = true,
    horizontalOffset: Dp = 0.dp,
    verticalOffset: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    val provider = rememberAnchoredPopupPositionProvider(
        direction, spacing, autoFlip, DpOffset(horizontalOffset, verticalOffset)
    )
    val state = rememberHintState()
    val interactions = remember { MutableInteractionSource() }
    val hovered by interactions.collectIsHoveredAsState()
    val active = enabled && text.isNotBlank()
    var focused by remember { mutableStateOf(false) }
    var dismissed by remember(hovered, focused, text) { mutableStateOf(false) }

    LaunchedEffect(state, hovered, focused, dismissed, active, delayMillis) {
        if ((hovered || focused) && active && !dismissed) {
            delay(delayMillis.milliseconds)
            state.show()
        }
    }

    Box(modifier.onFocusChanged { focused = it.hasFocus }
        .onKeyEvent {
            if (it.key == Key.Escape && it.type == KeyEventType.KeyDown && state.isVisible) {
                dismissed = true
                state.dismiss()
                true
            } else false
        }.focusGroup()) {
        TooltipBox(
            modifier = Modifier.hoverable(interactions, enabled = active),
            positionProvider = provider,
            state = state,
            enableUserInput = false,
            tooltip = { TooltipContent(text, backgroundColor, textColor, fontSize, maxWidth) },
            content = content
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TooltipScope.TooltipContent(
    text: String,
    backgroundColor: Color = if (componentStyle.reduceTransparency) shadowColor else shadowColor.copy(alpha = 0.9f),
    textColor: Color = Color.White,
    fontSize: TextUnit = 12.sp,
    maxWidth: Dp = 240.dp
) {
    PlainTooltip(
        shape = squircleShapeSmall,
        containerColor = backgroundColor,
        contentColor = textColor,
        maxWidth = maxWidth
    ) {
        Text(text, modifier = Modifier.padding(2.dp), fontSize = fontSize)
    }
}

/** 将快捷键拆成独立键帽，仅展示按键，不注册快捷键。加号键可写作 "Ctrl++"。 */
@Composable
fun Shortcut(
    shortcut: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = componentStyle.track,
    textColor: Color = componentStyle.text
) = ShortcutLabels(shortcut, modifier, backgroundColor, textColor, animateKeys = false)

@Composable
internal fun ShortcutLabels(
    shortcut: String,
    modifier: Modifier,
    backgroundColor: Color,
    textColor: Color,
    animateKeys: Boolean
) {
    if (shortcut.isBlank()) return
    val keys = remember(shortcut) {
        val labels = shortcut.split('+').map { it.trim() }.filter { it.isNotEmpty() }
        // 末尾的加号是按键本身，例如 "Ctrl++" 或 "Ctrl + +"。
        if (shortcut.trimEnd().endsWith('+')) labels + "+" else labels
    }
    FlowRow(
        modifier = modifier.clearAndSetSemantics { text = AnnotatedString(keys.joinToString("+")) },
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        keys.forEachIndexed { index, key ->
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                if (index > 0) Text("+", color = componentStyle.secondary, fontSize = 11.sp, lineHeight = 14.sp)
                Box(
                    modifier = Modifier.heightIn(min = 20.dp).widthIn(min = 20.dp)
                        .then(if (animateKeys) Modifier.popIn(key) else Modifier)
                        .background(backgroundColor, RoundedCornerShape(4.dp))
                        .padding(horizontal = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(platformShortcutLabel(key), color = textColor, fontSize = 11.sp, lineHeight = 14.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun BlurEffect(
    blurRadius: Dp,
    blurDimAmount: Float = 0f,
    fallbackDimAmount: Float = 0.6f,
    content: @Composable () -> Unit,
) = Backdrop(blurRadius, blurDimAmount, fallbackDimAmount, { 1f }, content)

@Composable
internal fun Backdrop(
    blurRadius: Dp, blurDimAmount: Float, fallbackDimAmount: Float,
    opacity: () -> Float, content: @Composable () -> Unit
) {
    val blurLayer = if (blurRadius > 0.dp) rememberGraphicsLayer() else null
    val background = Modifier.fillMaxSize()

    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = if (blurLayer == null) background else {
                background.drawWithContent {
                    blurLayer.record { this@drawWithContent.drawContent() }
                    drawLayer(blurLayer)
                }
            }
        ) {
            content()
        }

        if (blurLayer != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        alpha = opacity()
                        val radius = blurRadius.toPx()
                        renderEffect = ComposeBlurEffect(radius, radius, TileMode.Clamp)
                    }
                    .drawBehind { drawLayer(blurLayer) }
                    .background(Color.Black.copy(alpha = blurDimAmount))
            )
        } else if (fallbackDimAmount > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(Color.Black, alpha = fallbackDimAmount * opacity()) }
            )
        }
    }
}

/** 仅在未选中时触发 [onClick]。传入 null 时由父组件处理选择和无障碍语义。 */
@Composable
fun Radio(
    selected: Boolean,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
    size: Dp = 26.dp,
    unselectedColor: Color = componentStyle.outline,
    selectedColor: Color = componentStyle.focus,
    readOnly: Boolean = false
) {
    val color by animateColorAsState(
        if (selected) selectedColor else unselectedColor, tween(componentStyle.duration(160)), label = "RadioColor"
    )
    val progress by animateFloatAsState(
        if (selected) 1f else 0f,
        if (selected && !componentStyle.reduceMotion) keyframes {
            durationMillis = ComponentMotion.step
            1.09f at 120
        } else tween(componentStyle.duration(ComponentMotion.close)),
        label = "RadioDot"
    )
    Canvas(modifier.size(size).radioSelection(selected, readOnly, onClick)) {
        val radius = this.size.minDimension / 2f
        val stroke = minOf(2.dp.toPx(), radius * 0.25f)
        drawCircle(color, radius - stroke / 2f, style = Stroke(stroke))
        if (progress > 0f) drawCircle(color, radius * 0.55f * progress)
    }
}

@Composable
internal fun Modifier.radioSelection(
    selected: Boolean,
    readOnly: Boolean,
    onClick: (() -> Unit)?,
    row: Boolean = false,
    animatePress: Boolean = false
): Modifier {
    val base = controlOpacity(readOnly = readOnly)
    if (onClick == null) return base
    val source = remember { MutableInteractionSource() }
    return base.controlFeedback(source, !readOnly, if (row) squircleShapeSmall else CircleShape, row,
        outerRing = !row, animatePress = animatePress).selectable(
        selected = selected,
        enabled = !readOnly,
        role = Role.RadioButton,
        interactionSource = source,
        indication = null,
        onClick = { if (!selected) onClick() }
    )
}

/** [readOnly] 为 true 时不可修改。[onCheckedChange] 为 null 时由父组件处理切换。 */
@Composable
fun CheckBox(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    uncheckedBackgroundColor: Color = componentStyle.unchecked,
    checkedBackgroundColor: Color = componentStyle.focus,
    readOnly: Boolean = false
) = CheckBox(
    ToggleableState(checked), onCheckedChange, modifier, size, uncheckedBackgroundColor, checkedBackgroundColor, readOnly
)

/** 部分选中时点击请求全选。汇总值由调用方根据可用子项计算。 */
@Composable
fun CheckBox(
    state: ToggleableState,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    uncheckedBackgroundColor: Color = componentStyle.unchecked,
    checkedBackgroundColor: Color = componentStyle.focus,
    readOnly: Boolean = false
) {
    val style = componentStyle
    val shape = squircleShapeSmall
    val action = if (onCheckedChange == null) Modifier else Modifier.checkSelection(state, readOnly, false, onCheckedChange)
    val tint = if (checkedBackgroundColor.luminance() < 0.2f) Color.White else Color.Black
    val off = state == ToggleableState.Off
    val fill by animateColorAsState(if (off) uncheckedBackgroundColor else checkedBackgroundColor,
        tween(style.duration(ComponentMotion.toggle)), label = "CheckFill")
    val outline by toggleOutline(off, ComponentMotion.toggle)
    Box(
        modifier.size(size).controlOpacity(readOnly = readOnly).then(action).clip(shape)
            .background(fill)
            .border(1.dp, outline, shape),
        contentAlignment = Alignment.Center
    ) {
        CheckMark(state, size, tint)
    }
}

@Composable
internal fun Modifier.checkSelection(
    state: ToggleableState,
    readOnly: Boolean,
    row: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    animatePress: Boolean = false
): Modifier {
    val source = remember { MutableInteractionSource() }
    return controlFeedback(source, !readOnly, row = row, outerRing = !row, animatePress = animatePress)
        .triStateToggleable(state, interactionSource = source, indication = null, enabled = !readOnly,
            role = Role.Checkbox, onClick = { onCheckedChange(state != ToggleableState.On) })
}

@Composable
internal fun Modifier.controlToggle(
    checked: Boolean,
    readOnly: Boolean,
    role: Role,
    onCheckedChange: ((Boolean) -> Unit)?,
    row: Boolean = false,
    animatePress: Boolean = false
): Modifier {
    if (onCheckedChange == null) return this
    val source = remember { MutableInteractionSource() }
    return controlFeedback(source, !readOnly, if (row) squircleShapeSmall else RoundedCornerShape(50), row,
        outerRing = !row, animatePress = animatePress).toggleable(
        value = checked, enabled = !readOnly, role = role, interactionSource = source,
        indication = null, onValueChange = onCheckedChange
    )
}

@Composable
private fun toggleOutline(visible: Boolean, duration: Int): State<Color> {
    val style = componentStyle
    return animateColorAsState(
        if (visible) style.outline else style.outline.copy(alpha = 0f),
        tween(style.duration(duration)), label = "ToggleOutline"
    )
}

// switch.json 在 400 × 400 的画布中央绘制了 184 × 106 的开关。
private const val TrackWidth = 184f
private const val TrackHeight = 106f
private const val CanvasSide = 400f
private const val OpenEnd = 55f
private const val CloseStart = 90f
private const val CloseEnd = 146f

/**
 * [size] 为开关宽度，高度按动画比例缩放。[readOnly] 为 true 时不响应点击。
 * [onCheckedChange] 为 null 时仅绘制开关，由父组件处理切换和无障碍语义。
 */
@OptIn(ExperimentalCompottieApi::class)
@Composable
fun Switch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    uncheckedBackgroundColor: Color = componentStyle.unchecked,
    checkedBackgroundColor: Color = if (componentStyle.highContrast) componentStyle.accent else greenLight,
    thumbColor: Color = cardColor,
    readOnly: Boolean = false,
    showStateSymbols: Boolean = componentStyle.highContrast
) {
    val style = componentStyle
    val composition = rememberIconComposition("switch.json")
    val frame = remember { Animatable(if (checked) OpenEnd else 0f) }
    LaunchedEffect(checked, style.reduceMotion) {
        if (style.reduceMotion) {
            frame.snapTo(if (checked) OpenEnd else 0f)
            return@LaunchedEffect
        }
        // 跳过两段动作间的静止帧。切换途中再次点击时，从当前帧反向播放。
        if (checked && frame.value == CloseEnd) frame.snapTo(0f)
        if (!checked && frame.value == OpenEnd) frame.snapTo(CloseStart)
        val openingSegment = frame.value <= OpenEnd
        val from = if (openingSegment) 0f else CloseStart
        val to = if (openingSegment) OpenEnd else CloseEnd
        val target = if (checked == openingSegment) to else from
        if (target != frame.value) {
            val duration = (300 * abs(target - frame.value) / (to - from)).roundToInt()
            frame.animateTo(target, tween(duration, easing = LinearEasing))
        }
    }

    val outline by toggleOutline(!checked, ComponentMotion.switchTrack)
    val trackColor by animateColorAsState(
        targetValue = if (checked) checkedBackgroundColor else uncheckedBackgroundColor,
        animationSpec = tween(style.duration(ComponentMotion.switchTrack)),
        label = "SwitchTrack"
    )
    val currentThumb by rememberUpdatedState(thumbColor)
    val properties = rememberLottieDynamicProperties {
        shapeLayer("background") {
            fill("Group 1", "Fill 1") {
                color { trackColor }
                opacity { trackColor.alpha }
            }
        }
        shapeLayer("circle") {
            // 原素材有两个重叠的白色填充，只保留一个以支持半透明滑块。
            fill("Group 1", "Fill 1") { hidden { true } }
            fill("Group 1", "Fill 2") {
                color { currentThumb }
                opacity { currentThumb.alpha }
            }
        }
    }
    val painter = rememberLottiePainter(
        composition = composition,
        progress = { frame.value / (composition?.durationFrames ?: 1f) },
        dynamicProperties = properties,
        enableExpressions = false
    )
    Canvas(
        modifier = modifier
            .width(size)
            .aspectRatio(TrackWidth / TrackHeight)
            .controlOpacity(readOnly = readOnly)
            .border(1.dp, outline, RoundedCornerShape(50))
            .controlToggle(checked, readOnly, Role.Switch, onCheckedChange)
            .drawWithContent {
                drawContent()
                if (showStateSymbols) {
                    val ink = if (trackColor.luminance() < 0.18f) Color.White else Color.Black
                    val x = this.size.width * if (checked) 0.26f else 0.74f
                    val radius = this.size.height * 0.13f
                    if (checked) drawLine(ink, Offset(x, center.y - radius), Offset(x, center.y + radius), 1.5.dp.toPx())
                    else drawCircle(ink, radius, Offset(x, center.y), style = Stroke(1.5.dp.toPx()))
                }
            }
    ) {
        // 动画异步加载期间也显示对应状态，避免首次展示时开关短暂空白。
        if (composition == null || painter.intrinsicSize.width <= 1f) {
            val radius = this.size.height / 2
            drawRoundRect(trackColor, cornerRadius = CornerRadius(radius))
            val travel = if (frame.value <= OpenEnd) frame.value else 120f - frame.value
            val x = radius + (this.size.width - 2 * radius) * (travel / 30f).coerceIn(0f, 1f)
            drawCircle(thumbColor, radius * 0.76f, Offset(x, radius))
            return@Canvas
        }
        val width = this.size.width * CanvasSide / TrackWidth
        val height = this.size.height * CanvasSide / TrackHeight
        translate((this.size.width - width) / 2, (this.size.height - height) / 2) {
            with(painter) { draw(Size(width, height)) }
        }
    }
}
