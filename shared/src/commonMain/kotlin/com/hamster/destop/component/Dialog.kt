package com.hamster.destop.component

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LayerOutsets
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog as ComposeDialog
import androidx.compose.ui.window.DialogProperties
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.ComponentStyle
import com.hamster.destop.component.parameter.componentStyle
import com.hamster.destop.component.parameter.squircleShape
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

private val LocalDialogCount = staticCompositionLocalOf<MutableIntState?> { null }

private fun ComponentStyle.dialogMotion(entering: Boolean) = tween<Float>(
    durationMillis = duration(if (entering) ComponentMotion.dialogEnter else ComponentMotion.dialogExit),
    easing = if (entering) FastOutSlowInEasing else FastOutLinearInEasing
)

@Composable
fun DialogHost(
    modifier: Modifier = Modifier,
    blurRadius: Int = 8,
    dimAmount: Float = 0f,
    content: @Composable () -> Unit
) {
    val style = componentStyle
    val useBlur = blurRadius > 0 && !style.reduceTransparency
    val count = remember { mutableIntStateOf(0) }
    val visible = count.intValue > 0
    val opacity = animateFloatAsState(
        if (visible) 1f else 0f,
        style.dialogMotion(visible),
        label = "DialogBackdrop"
    )
    val showing by remember { derivedStateOf { opacity.value > 0f } }

    CompositionLocalProvider(LocalDialogCount provides count) {
        Box(modifier.fillMaxSize()) {
            Backdrop(
                blurRadius = if (useBlur && showing) blurRadius.dp else 0.dp,
                blurDimAmount = dimAmount,
                fallbackDimAmount = if (!useBlur) maxOf(dimAmount, 0.22f) else 0f,
                opacity = { opacity.value },
                content = content
            )
        }
    }
}

@Composable
fun Dialog(
    visible: MutableState<Boolean>,
    modifier: Modifier = Modifier,
    onDismissRequest: () -> Unit = { visible.value = false },
    title: String? = null,
    content: @Composable () -> Unit
) {
    Dialog(visible.value, onDismissRequest, modifier, title, content)
}

/** 保持组件在组合中，通过 [visible] 控制显隐，让窗口在退场完成后再移除。 */
@Composable
fun Dialog(
    visible: Boolean = true,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit
) {
    val style = componentStyle
    val state = remember { MutableTransitionState(false) }
    state.targetState = visible
    val transition = rememberTransition(state, label = "Dialog")
    val progress by transition.animateFloat(
        transitionSpec = { style.dialogMotion(targetState) },
        label = "DialogProgress"
    ) { if (it) 1f else 0f }
    if (!visible && (state.isIdle || style.reduceMotion)) return

    val count = LocalDialogCount.current
    if (count != null && visible) {
        DisposableEffect(count) {
            count.intValue++
            onDispose { count.intValue-- }
        }
    }

    // 退场期间保持窗口，禁止继续点击、按键或从无障碍服务提交。
    val guard = if (visible) Modifier else Modifier.clearAndSetSemantics { }
        .onPreviewKeyEvent { true }
        .pointerInput(Unit) {
            awaitPointerEventScope {
                while (true) awaitPointerEvent(PointerEventPass.Initial).changes.forEach { it.consume() }
            }
        }
    ComposeDialog(
        onDismissRequest = { if (visible) onDismissRequest() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            scrimColor = if (count == null) Color.Black.copy(alpha = 0.2f * progress.coerceIn(0f, 1f)) else Color.Transparent
        )
    ) {
        Card(
            // 进退共用一条轨迹，中途关闭或重新打开时从当前画面继续。
            modifier = guard.graphicsLayer {
                outsets = LayerOutsets(48.dp)
                val fraction = progress.coerceIn(0f, 1f)
                alpha = fraction
                scaleX = 0.92f + 0.08f * fraction
                scaleY = scaleX
                translationY = 10.dp.toPx() * (1f - fraction)
            }.then(modifier),
            shape = squircleShape,
            border = BorderStroke(1.dp, componentStyle.divider),
            colors = CardDefaults.cardColors(containerColor = componentStyle.panel, contentColor = componentStyle.text),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = componentStyle.text,
                    textAlign = TextAlign.Center
                )
            }
            content()
        }
    }
}

@Composable
fun ConfirmDialog(
    visible: MutableState<Boolean>,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    confirmText: String = stringResource(Res.string.confirm),
    cancelText: String = stringResource(Res.string.cancel),
    confirmButtonColor: Color = componentStyle.confirmButton,
    cancelButtonColor: Color = componentStyle.track,
    onDismissRequest: () -> Unit = { visible.value = false },
    onCancel: () -> Unit = onDismissRequest,
    confirmEnabled: Boolean = true,
    submitting: Boolean = false,
    content: @Composable () -> Unit = {}
) {
    ConfirmDialog(
        visible.value, onDismissRequest, onConfirm, modifier, title,
        confirmText, cancelText, confirmButtonColor, cancelButtonColor, onCancel, confirmEnabled, submitting, content
    )
}

/** 取消默认请求关闭。确认只调用 [onConfirm]，由调用方决定是否关闭。 */
@Composable
fun ConfirmDialog(
    visible: Boolean = true,
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    confirmText: String = stringResource(Res.string.confirm),
    cancelText: String = stringResource(Res.string.cancel),
    confirmButtonColor: Color = componentStyle.confirmButton,
    cancelButtonColor: Color = componentStyle.track,
    onCancel: () -> Unit = onDismissRequest,
    confirmEnabled: Boolean = true,
    submitting: Boolean = false,
    content: @Composable () -> Unit = {}
) {
    Dialog(visible, onDismissRequest, modifier.width(320.dp), title) {
        Column(
            Modifier.fillMaxWidth().padding(
                start = 20.dp, end = 20.dp, bottom = 20.dp,
                top = if (title.isNullOrBlank()) 20.dp else 0.dp
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false)) { content() }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Absolute.spacedBy(12.dp)) {
                DialogButton(cancelText, cancelButtonColor, onCancel)
                DialogButton(confirmText, confirmButtonColor, onConfirm, confirmEnabled && !submitting)
            }
        }
    }
}

@Composable
private fun RowScope.DialogButton(text: String, color: Color, onClick: () -> Unit, enabled: Boolean = true) {
    val foreground = if (color.luminance() < 0.18f) Color.White else Color.Black
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.weight(1f).heightIn(min = 40.dp),
        backgroundColor = color,
        hoverColor = lerp(color, foreground, 0.08f)
    ) {
        Text(text, color = foreground, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun InputDialog(
    visible: MutableState<Boolean>,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    initialValue: String = "",
    hint: String = "",
    confirmText: String = stringResource(Res.string.confirm),
    cancelText: String = stringResource(Res.string.cancel),
    confirmButtonColor: Color = componentStyle.confirmButton,
    cancelButtonColor: Color = componentStyle.track,
    onDismissRequest: () -> Unit = { visible.value = false },
    confirmEnabled: Boolean = true,
    submitting: Boolean = false,
    validate: (String) -> String? = { null },
    errorText: String? = null,
    submitOnEnter: Boolean = true,
    onCancel: () -> Unit = onDismissRequest
) {
    InputDialog(
        visible.value, onDismissRequest, onConfirm, modifier, title, initialValue, hint,
        confirmText, cancelText, confirmButtonColor, cancelButtonColor,
        confirmEnabled, submitting, validate, errorText, submitOnEnter, onCancel
    )
}

/** 每次打开从 [initialValue] 开始编辑。点击确认或按回车时通过 [onConfirm] 返回输入内容。 */
@Composable
fun InputDialog(
    visible: Boolean = true,
    onDismissRequest: () -> Unit,
    onConfirm: (String) -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    initialValue: String = "",
    hint: String = "",
    confirmText: String = stringResource(Res.string.confirm),
    cancelText: String = stringResource(Res.string.cancel),
    confirmButtonColor: Color = componentStyle.confirmButton,
    cancelButtonColor: Color = componentStyle.track,
    confirmEnabled: Boolean = true,
    submitting: Boolean = false,
    validate: (String) -> String? = { null },
    errorText: String? = null,
    submitOnEnter: Boolean = true,
    onCancel: () -> Unit = onDismissRequest
) {
    var value by remember { mutableStateOf(initialValue) }
    var warning by remember { mutableStateOf<String?>(null) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(visible) {
        if (visible) {
            value = initialValue
            warning = null
        }
    }
    fun submit(text: String) {
        if (!visible || !confirmEnabled || submitting) return
        warning = validate(text)?.takeIf { it.isNotBlank() }
        if (warning == null) onConfirm(text) else focus.requestFocus()
    }
    ConfirmDialog(
        visible = visible,
        onDismissRequest = onDismissRequest,
        onConfirm = { submit(value) },
        confirmEnabled = confirmEnabled,
        submitting = submitting,
        modifier = modifier,
        title = title,
        confirmText = confirmText,
        cancelText = cancelText,
        confirmButtonColor = confirmButtonColor,
        cancelButtonColor = cancelButtonColor,
        onCancel = onCancel
    ) {
        Input(
            value = value,
            onValueChange = { value = it; warning = null },
            readOnly = submitting,
            errorText = warning ?: errorText,
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            hint = hint,
            onSubmit = if (submitOnEnter) ::submit else null
        )
        LaunchedEffect(visible, errorText, submitting) { if (visible && !submitting) focus.requestFocus() }
    }
}

