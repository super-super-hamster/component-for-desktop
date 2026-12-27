package com.hamster.destop.component.function.field

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.layout.*
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.interaction.actionFeedback
import com.hamster.destop.component.function.interaction.controlOpacity
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.FieldColors
import com.hamster.destop.component.parameter.componentStyle
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

internal data class FieldConfig(
    val shape: Shape,
    val size: DpSize,
    val title: String?,
    val enabled: Boolean,
    val readOnly: Boolean,
    val isError: Boolean,
    val errorText: String?,
    val supportingText: String?,
    val colors: FieldColors
) {
    val editable get() = enabled && !readOnly
}

@Composable
internal fun FieldFrame(
    field: FieldConfig,
    modifier: Modifier,
    interactionActive: Boolean = false,
    restoringFocus: Boolean = false,
    localError: String? = null,
    counter: String? = null,
    onFocusChange: (Boolean) -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val colors = field.colors
    val message = localError ?: field.errorText?.takeIf { it.isNotBlank() }
    val inputError = stringResource(Res.string.input_error)
    val invalid = field.isError || message != null
    // 关闭面板或退出数字编辑后，保留键盘焦点，下一次交互再高亮。
    var keyboardFocus by remember { mutableStateOf(false) }
    var showFocus by remember(interactionActive) { mutableStateOf(false) }
    val active = interactionActive || (focused && showFocus)
    val targetBorder = when {
        invalid -> colors.errorBorderColor
        active -> colors.focusedBorderColor
        else -> colors.borderColor
    }
    // 只缓入聚焦色。失焦、报错和面板退出时直接恢复正确的边框。
    val focusBorder by animateColorAsState(targetBorder,
        tween(componentStyle.duration(if (active && !invalid) ComponentMotion.feedback else 0)),
        label = "FieldFocus")
    val border = if (active && !invalid) focusBorder else targetBorder
    Column(
        modifier.width(field.size.width).controlOpacity(field.enabled, field.readOnly),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        field.title?.takeIf { it.isNotBlank() }?.let {
            Text(it, style = MaterialTheme.typography.labelMedium, color = colors.textColor)
        }
        // 只用交互区域作为弹层锚点，标题和错误文案不影响定位。
        Box(
            Modifier.fillMaxWidth().heightIn(min = field.size.height)
                .onFocusChanged {
                    if (focused != it.hasFocus) {
                        focused = it.hasFocus
                        if (!focused) keyboardFocus = false
                        showFocus = focused && !restoringFocus
                        onFocusChange(focused)
                    }
                }
                .onPreviewKeyEvent {
                    if (it.type == KeyEventType.KeyDown) {
                        keyboardFocus = true
                        showFocus = true
                    }
                    false
                }
                .pointerInput(interactionActive) {
                    awaitPointerEventScope {
                        while (true) {
                            if (awaitPointerEvent(PointerEventPass.Initial).type == PointerEventType.Press) {
                                showFocus = true
                                keyboardFocus = false
                            }
                        }
                    }
                }
                .focusGroup()
                .semantics {
                    field.title?.let { contentDescription = it }
                    if (invalid) error(message ?: inputError)
                    if (!field.enabled) disabled()
                }
                .clip(field.shape)
                .background(colors.backgroundColor)
                .drawWithContent {
                    drawContent()
                    if (focused && (invalid || (!active && keyboardFocus)) && size.minDimension > 10.dp.toPx()) {
                        inset(3.dp.toPx()) {
                            drawOutline(field.shape.createOutline(size, layoutDirection, this),
                                colors.focusedBorderColor, style = Stroke(1.dp.toPx()))
                        }
                    }
                }
                .border(if (active || invalid) 2.dp else 1.dp, border, field.shape),
            propagateMinConstraints = true
        ) {
            CompositionLocalProvider(LocalContentColor provides colors.textColor) {
                ProvideTextStyle(MaterialTheme.typography.bodyMedium) { content() }
            }
        }
        val help = message ?: field.supportingText
        val reveal = animateFloatAsState(if (message == null) 0f else 1f,
            tween(if (message == null) 0 else componentStyle.duration(ComponentMotion.appear)), label = "FieldError")
        if (!help.isNullOrBlank() || counter != null) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Text(
                    help.orEmpty(), modifier = Modifier.weight(1f).graphicsLayer {
                        if (message != null) {
                            alpha = reveal.value
                            translationY = 3.dp.toPx() * (1f - reveal.value)
                        }
                    },
                    color = if (message != null) colors.errorTextColor else colors.hintColor,
                    style = MaterialTheme.typography.labelSmall
                )
                if (counter != null) Text(counter, color = colors.hintColor, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

@Composable
internal fun FieldActionButton(
    field: FieldConfig,
    description: String,
    enabled: Boolean,
    disabledAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier.heightIn(min = field.size.height)
            .actionFeedback(enabled = enabled, row = true, onClick = onClick)
            .semantics { contentDescription = description }
            .alpha(if (enabled) 1f else disabledAlpha),
        contentAlignment = Alignment.Center
    ) { content() }
}

@Composable
internal fun FieldDivider(field: FieldConfig) {
    VerticalDivider(Modifier.height(field.size.height * 0.52f), color = field.colors.borderColor)
}
