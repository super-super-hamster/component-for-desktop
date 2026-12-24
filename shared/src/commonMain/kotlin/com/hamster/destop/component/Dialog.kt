package com.hamster.destop.component

import androidx.compose.animation.core.animateDpAsState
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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog as ComposeDialog
import androidx.compose.ui.window.DialogProperties
import com.hamster.destop.component.parameter.blueLight
import com.hamster.destop.component.parameter.cardColor
import com.hamster.destop.component.parameter.gray3Light
import com.hamster.destop.component.parameter.gray5Light
import com.hamster.destop.component.parameter.shadowColor
import com.hamster.destop.component.parameter.squircleShape

private val LocalDialogCount = staticCompositionLocalOf<MutableIntState?> { null }

@Composable
fun DialogHost(
    modifier: Modifier = Modifier,
    blurRadius: Int = 8,
    dimAmount: Float = 0f,
    content: @Composable () -> Unit
) {
    val count = remember { mutableIntStateOf(0) }
    val visible = count.intValue > 0
    val animatedRadius by animateDpAsState(
        targetValue = if (visible) blurRadius.dp else 0.dp,
        animationSpec = tween(100),
        label = "DialogBlur"
    )

    CompositionLocalProvider(LocalDialogCount provides count) {
        Box(modifier.fillMaxSize()) {
            BlurEffect(
                blurRadius = animatedRadius,
                blurDimAmount = dimAmount,
                fallbackDimAmount = if (visible) dimAmount else 0f,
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

@Composable
fun Dialog(
    visible: Boolean = true,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable () -> Unit
) {
    if (!visible) return

    val count = LocalDialogCount.current
    if (count != null) {
        DisposableEffect(count) {
            count.intValue++
            onDispose { count.intValue-- }
        }
    }

    ComposeDialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            scrimColor = if (count == null) Color.Black.copy(alpha = 0.2f) else Color.Transparent
        )
    ) {
        Card(
            modifier = modifier,
            shape = squircleShape,
            border = BorderStroke(2.dp, gray3Light),
            colors = CardDefaults.cardColors(containerColor = cardColor),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            if (!title.isNullOrBlank()) {
                Text(
                    text = title,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                        .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 12.dp)
                        .semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                    color = shadowColor,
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
    confirmText: String = "确认",
    cancelText: String = "取消",
    confirmButtonColor: Color = blueLight,
    cancelButtonColor: Color = gray5Light,
    onDismissRequest: () -> Unit = { visible.value = false },
    onCancel: () -> Unit = onDismissRequest,
    content: @Composable () -> Unit = {}
) {
    ConfirmDialog(
        visible.value, onDismissRequest, onConfirm, modifier, title,
        confirmText, cancelText, confirmButtonColor, cancelButtonColor, onCancel, content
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
    confirmText: String = "确认",
    cancelText: String = "取消",
    confirmButtonColor: Color = blueLight,
    cancelButtonColor: Color = gray5Light,
    onCancel: () -> Unit = onDismissRequest,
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
                DialogButton(confirmText, confirmButtonColor, onConfirm)
            }
        }
    }
}

@Composable
private fun RowScope.DialogButton(text: String, color: Color, onClick: () -> Unit) {
    val foreground = if (color.luminance() < 0.18f) Color.White else Color.Black
    Button(
        onClick = onClick,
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
    confirmText: String = "确认",
    cancelText: String = "取消",
    confirmButtonColor: Color = blueLight,
    cancelButtonColor: Color = gray5Light,
    onDismissRequest: () -> Unit = { visible.value = false },
    onCancel: () -> Unit = onDismissRequest
) {
    InputDialog(
        visible.value, onDismissRequest, onConfirm, modifier, title, initialValue, hint,
        confirmText, cancelText, confirmButtonColor, cancelButtonColor, onCancel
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
    confirmText: String = "确认",
    cancelText: String = "取消",
    confirmButtonColor: Color = blueLight,
    cancelButtonColor: Color = gray5Light,
    onCancel: () -> Unit = onDismissRequest
) {
    if (!visible) return
    var value by remember { mutableStateOf(initialValue) }
    ConfirmDialog(
        onDismissRequest = onDismissRequest,
        onConfirm = { onConfirm(value) },
        modifier = modifier,
        title = title,
        confirmText = confirmText,
        cancelText = cancelText,
        confirmButtonColor = confirmButtonColor,
        cancelButtonColor = cancelButtonColor,
        onCancel = onCancel
    ) {
        val focus = remember { FocusRequester() }
        Input(
            value = value,
            onValueChange = { value = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            hint = hint,
            onSubmit = onConfirm
        )
        LaunchedEffect(Unit) { focus.requestFocus() }
    }
}

