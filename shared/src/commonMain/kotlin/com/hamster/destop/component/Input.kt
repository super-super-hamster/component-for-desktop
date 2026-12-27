package com.hamster.destop.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hamster.destop.component.function.field.*
import com.hamster.destop.component.function.interaction.*
import com.hamster.destop.component.function.navigation.rememberPopupNavigation
import com.hamster.destop.component.function.popup.*
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

/**
 * [isPassword] 开启时使用单行输入，默认显示星号，值和提交回调仍使用原文。
 * 密码模式下 [showPasswordToggle] 优先于 [showClearButton]。内置按钮位于 [trailingContent] 右侧。
 * [inputRegex] 匹配完整输入，允许清空。[supplementaryText] 为末尾预览，按 Tab 接受。
 */
@Composable
fun Input(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.inputSize,
    title: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    hint: String = "",
    maxLength: Int? = null,
    maxLines: Int = 1,
    showCounter: Boolean = false,
    isPassword: Boolean = false,
    inputRegex: String? = null,
    supplementaryText: String = "",
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    showPasswordToggle: Boolean = true,
    showClearButton: Boolean = true,
    onSubmit: ((String) -> Unit)? = null
) {
    TextEditor(
        value, onValueChange, modifier,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        hint, maxLength, maxLines, maxLines, showCounter, onSubmit,
        isPassword = isPassword,
        showPasswordToggle = showPasswordToggle, showClearButton = showClearButton,
        inputRegex = inputRegex, supplementaryText = supplementaryText,
        leadingContent = leadingContent, trailingContent = trailingContent
    )
}

/**
 * [inputRegex] 匹配全部行。[supplementaryText] 按 Tab 接受时同样受字数和行数限制。
 * [showClearButton] 控制右上角的清除按钮，点击可清空所有行。
 */
@Composable
fun InputArea(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.areaSize,
    title: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    hint: String = "",
    maxLength: Int? = null,
    maxLines: Int? = null,
    maxVisibleLines: Int = 8,
    showCounter: Boolean = false,
    inputRegex: String? = null,
    supplementaryText: String = "",
    showClearButton: Boolean = true,
    onSubmit: ((String) -> Unit)? = null
) {
    TextEditor(
        value, onValueChange, modifier,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        hint, maxLength, maxLines, maxVisibleLines, showCounter, onSubmit, area = true,
        showClearButton = showClearButton, inputRegex = inputRegex, supplementaryText = supplementaryText
    )
}

@Composable
private fun TextEditor(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier,
    field: FieldConfig,
    hint: String,
    maxLength: Int?,
    maxLines: Int?,
    maxVisibleLines: Int,
    showCounter: Boolean,
    onSubmit: ((String) -> Unit)? = null,
    area: Boolean = false,
    isPassword: Boolean = false,
    showPasswordToggle: Boolean = false,
    showClearButton: Boolean = false,
    inputRegex: String? = null,
    supplementaryText: String = "",
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    requester: FocusRequester = remember { FocusRequester() },
    interactionActive: Boolean = false,
    onFocusChange: (Boolean) -> Unit = {},
    onKey: (KeyEvent) -> Boolean = { false },
    popup: @Composable BoxScope.() -> Unit = {}
) {
    require(maxLength == null || maxLength >= 0) { "maxLength 不能为负数" }
    require(maxLines == null || maxLines > 0) { "maxLines 必须为正数" }
    require(maxVisibleLines > 0) { "maxVisibleLines 必须为正数" }
    val singleLine = isPassword || (!area && maxLines == 1)
    val hasPasswordToggle = isPassword && showPasswordToggle
    var passwordVisible by remember(hasPasswordToggle, field.enabled) { mutableStateOf(false) }
    val windowFocused = LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) { if (!windowFocused) passwordVisible = false }
    val focus = LocalFocusManager.current
    val editor = remember { TextFieldState(value) }
    val scroll = rememberScrollState()
    val pattern = remember(inputRegex) { inputRegex?.let(::Regex) }
    val suffix = remember(supplementaryText, singleLine) { normalizeLineBreaks(supplementaryText, singleLine) }
    var completedValue by remember(suffix) { mutableStateOf<String?>(null) }
    var rejected by remember(value, suffix, pattern, maxLength, maxLines) { mutableStateOf(false) }
    val showSuffix = !isPassword && !rejected && suffix.isNotEmpty() && value.isNotEmpty() && value != completedValue && editor.composition == null
    val notifyChange by rememberUpdatedState(onValueChange)
    var lastNotified by remember { mutableStateOf(value) }
    var warning by remember(value, suffix, maxLength, maxLines, pattern) { mutableStateOf<String?>(null) }

    val rejectedMessage = stringResource(Res.string.invalid_completion)
    val tooLong = maxLength?.let { stringResource(Res.string.max_characters, it) }
    val tooManyLines = maxLines?.let { stringResource(Res.string.max_lines, it) }

    val lengths = remember(maxLength) { TextLengthCounter() }
    fun accepts(before: String, after: String): Boolean {
        warning = when (lengths.limitError(before, after, maxLength, maxLines)) {
            TextLimit.Length -> tooLong
            TextLimit.Lines -> tooManyLines
            null -> null
        }
        if (warning != null) return false
        if (after.isEmpty() || pattern == null || pattern.matches(after)) return true
        lengths.clear()
        return false
    }

    // 只向外提交确认后的文本，输入法的组合串、选区和光标交给 TextFieldState 保存。
    LaunchedEffect(value, lastNotified, field.editable, maxLines, maxLength, singleLine, pattern) {
        if (value != completedValue) completedValue = null
        // 父级替换或拒绝输入时以外部值为准。正常回写不重置光标和撤销历史。
        if (lastNotified != value || !field.editable) {
            lengths.clear()
            if (editor.text.toString() != value) editor.setTextAndPlaceCursorAtEnd(value)
            lastNotified = value
        }
        if (!field.editable) return@LaunchedEffect
        var accepted = TextFieldValue(value, editor.selection)
        snapshotFlow { TextFieldValue(editor.text.toString(), editor.selection, editor.composition) }
            .collect { next ->
                if (next.composition != null) return@collect
                if (next.text == accepted.text) {
                    accepted = next
                    return@collect
                }
                val candidate = normalizeInput(next, singleLine)
                val previous = accepted.text
                if (accepts(previous, candidate.text)) accepted = candidate
                if (accepted != next) {
                    editor.edit {
                        replace(0, length, accepted.text)
                        selection = accepted.selection
                    }
                }
                if (previous != accepted.text) {
                    lastNotified = accepted.text
                    notifyChange(accepted.text)
                }
            }
    }
    val count = remember(value, showCounter, maxLength) {
        if (!showCounter) null else lengths.count(value.replace("\r\n", "\n")).toString() +
            (maxLength?.let { " / $it" } ?: "")
    }
    FieldFrame(
        field, modifier, interactionActive, localError = warning, counter = count, onFocusChange = { focused ->
            if (!focused) passwordVisible = false
            onFocusChange(focused)
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            leadingContent?.invoke()
            val editorModifier = Modifier.weight(1f).focusRequester(requester)
                .onPreviewKeyEvent { event ->
                    when {
                        editor.composition != null || event.type != KeyEventType.KeyDown -> false
                        field.editable && onKey(event) -> true
                        event.key == Key.Escape -> {
                            focus.clearFocus()
                            true
                        }
                        event.key == Key.Tab -> {
                            if (field.editable && showSuffix && !event.isShiftPressed &&
                                !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed
                            ) {
                                val before = editor.text.toString()
                                val after = before + suffix
                                if (accepts(before, after)) {
                                    completedValue = after
                                    editor.setTextAndPlaceCursorAtEnd(after)
                                } else {
                                    rejected = true
                                    if (warning == null) warning = rejectedMessage
                                }
                            } else {
                                focus.moveFocus(if (event.isShiftPressed) FocusDirection.Previous else FocusDirection.Next)
                            }
                            true
                        }
                        event.isEnter && (singleLine || (event.isCtrlPressed && onSubmit != null)) -> {
                            if (field.editable) onSubmit?.invoke(value)
                            true
                        }
                        else -> false
                    }
                }
            val textStyle = LocalTextStyle.current.copy(color = field.colors.textColor)
            val cursor = SolidColor(field.colors.focusedBorderColor)
            var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
            val onLayout: (Density.(() -> TextLayoutResult?) -> Unit)? =
                if (showSuffix) { result -> layout = result() } else null
            val decorator = TextFieldDecorator { inner ->
                Box(
                    Modifier.fillMaxWidth().heightIn(min = field.size.height)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    contentAlignment = if (area) Alignment.TopStart else Alignment.CenterStart
                ) {
                    if (editor.text.isEmpty() && hint.isNotEmpty()) {
                        Text(
                            hint, color = field.colors.hintColor,
                            maxLines = if (singleLine) 1 else maxVisibleLines,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    inner()
                    if (showSuffix) {
                        SupplementaryText(
                            suffix, textStyle, singleLine, scroll, Modifier.matchParentSize(),
                            alignTop = area
                        ) { layout }
                    }
                }
            }
            if (isPassword) {
                BasicSecureTextField(
                    state = editor,
                    modifier = editorModifier,
                    enabled = field.enabled,
                    readOnly = field.readOnly,
                    textStyle = textStyle,
                    cursorBrush = cursor,
                    decorator = decorator,
                    onTextLayout = onLayout,
                    scrollState = scroll,
                    textObfuscationMode = if (passwordVisible) TextObfuscationMode.Visible else TextObfuscationMode.Hidden,
                    textObfuscationCharacter = '*'
                )
            } else {
                BasicTextField(
                    state = editor,
                    modifier = editorModifier,
                    enabled = field.enabled,
                    readOnly = field.readOnly,
                    textStyle = textStyle,
                    cursorBrush = cursor,
                    decorator = decorator,
                    onTextLayout = onLayout,
                    scrollState = scroll,
                    lineLimits = if (singleLine) TextFieldLineLimits.SingleLine
                        else TextFieldLineLimits.MultiLine(maxHeightInLines = maxVisibleLines)
                )
            }
            trailingContent?.invoke()
            if (hasPasswordToggle || showClearButton) {
                val position = if (area) Modifier.align(Alignment.Top).padding(top = 4.dp) else Modifier
                if (hasPasswordToggle) {
                    val label = stringResource(if (passwordVisible) Res.string.hide_password else Res.string.show_password)
                    IconButton(
                        enabled = field.enabled,
                        modifier = position.padding(end = 4.dp).semantics {
                            contentDescription = label
                        },
                        size = minOf(32.dp, field.size.height),
                        onClick = {
                            passwordVisible = !passwordVisible
                            requester.requestFocus()
                        }
                    ) { LottieIcon(LottieIcons.Eye, atEnd = !passwordVisible) }
                } else {
                    FieldClearButton(field, editor.text.isNotEmpty(), position) {
                        editor.setTextAndPlaceCursorAtEnd("")
                        requester.requestFocus()
                    }
                }
            }
        }
        popup()
    }
}

@Composable
internal fun FieldClearButton(
    field: FieldConfig,
    hasValue: Boolean,
    modifier: Modifier = Modifier,
    reserveSpace: Boolean = true,
    onClear: () -> Unit
) {
    val label = stringResource(Res.string.clear_text)
    var clearCount by remember { mutableIntStateOf(0) }
    var clearing by remember { mutableStateOf(false) }
    LaunchedEffect(hasValue) { if (hasValue) clearing = false }
    val visible = hasValue || clearing
    val reveal = animateFloatAsState(if (visible) 1f else 0f,
        tween(if (visible) componentStyle.duration(ComponentMotion.toggle) else 0), label = "ClearButton")
    if (!reserveSpace && !visible) return
    IconButton(
        enabled = field.editable && hasValue,
        modifier = modifier.padding(end = 4.dp).focusProperties { canFocus = false }
            .semantics { contentDescription = label },
        size = minOf(32.dp, field.size.height),
        onClick = {
            clearing = true
            clearCount++
            onClear()
        }
    ) {
        if (visible) {
            LottieIcon(LottieIcons.Eraser, playCount = if (clearing) clearCount else 0,
                modifier = Modifier.size(20.dp).graphicsLayer {
                    alpha = reveal.value
                    scaleX = 0.8f + 0.2f * reveal.value
                    scaleY = scaleX
                }
            ) { completed ->
                if (completed == clearCount) clearing = false
            }
        }
    }
}

/**
 * 点击后录制一个按键组合，返回可直接用于 [Shortcut]、[MenuItem.shortcut] 的字符串。
 * Esc、失焦取消录制，清空返回空字符串。提供 [defaultValue] 时显示恢复按钮。
 * [isConflict] 返回 true 时提示冲突并保留原值，不负责注册系统快捷键。
 */
@Composable
fun ShortcutInput(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.inputSize,
    title: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    hint: String = stringResource(Res.string.shortcut_hint),
    showClearButton: Boolean = true,
    defaultValue: String? = null,
    isConflict: (String) -> Boolean = { false },
    conflictText: String = stringResource(Res.string.shortcut_conflict)
) {
    val field = FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors)
    val requester = remember { FocusRequester() }
    var recording by remember(value, field.editable) { mutableStateOf(false) }
    var preview by remember { mutableStateOf("") }
    var conflict by remember(value, field.editable) { mutableStateOf(false) }

    fun cancel() {
        recording = false
        preview = ""
        conflict = false
    }
    fun commit(shortcut: String) {
        if (!field.editable) return
        if (shortcut != value && shortcut.isNotEmpty() && isConflict(shortcut)) {
            conflict = true
            preview = shortcut
            return
        }
        cancel()
        if (shortcut != value) onValueChange(shortcut)
    }

    FieldFrame(
        field, modifier, interactionActive = recording,
        localError = if (conflict) conflictText else null
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f).heightIn(min = size.height)
                    .focusRequester(requester)
                    .onFocusChanged { if (!it.isFocused) cancel() }
                    .onPreviewKeyEvent { event ->
                        if (!recording || !field.editable) return@onPreviewKeyEvent false
                        when {
                            event.key == Key.Escape -> cancel()
                            event.key == Key.Tab && !event.isCtrlPressed && !event.isAltPressed && !event.isMetaPressed -> {
                                cancel()
                                return@onPreviewKeyEvent false
                            }
                            event.key.isShortcutModifier -> {
                                if (!conflict) preview = event.shortcutLabel().orEmpty()
                            }
                            event.type == KeyEventType.KeyDown -> event.shortcutLabel()?.let(::commit)
                        }
                        true
                    }
                    .noRippleClickable(enabled = field.editable) {
                        requester.requestFocus()
                        preview = ""
                        conflict = false
                        recording = true
                    }
                    .padding(horizontal = 12.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                val displayed = if (recording) preview else value
                if (displayed.isBlank()) {
                    Text(
                        if (recording) stringResource(Res.string.shortcut_prompt) else hint,
                        color = colors.hintColor, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                } else {
                    ShortcutLabels(displayed, Modifier.padding(vertical = 4.dp), componentStyle.track, colors.textColor,
                        animateKeys = field.editable)
                }
            }
            if (defaultValue != null) {
                Button(
                    onClick = { commit(defaultValue) },
                    enabled = field.editable && value != defaultValue,
                    backgroundColor = Color.Transparent,
                    hoverColor = componentStyle.hover,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp)
                ) { Text(stringResource(Res.string.restore_default), color = colors.textColor, style = MaterialTheme.typography.labelSmall) }
            }
            if (showClearButton) {
                FieldClearButton(field, value.isNotEmpty()) { commit("") }
            }
        }
    }
}

enum class OTPInputType { Unrestricted, Digits, Letters }

/**
 * 分格验证码。使用字符串保留前导零，默认每格接受一个可见字符。
 * [OTPInputType.Digits] 限制为 0–9，[OTPInputType.Letters] 限制为 A–Z 和 a–z。
 */
@Composable
fun InputOTP(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    length: Int = 6,
    inputType: OTPInputType = OTPInputType.Unrestricted,
    isError: Boolean = false,
    isPassword: Boolean = false,
    enabled: Boolean = true,
    cellSize: Dp = 40.dp,
    spacing: Dp = 8.dp,
    colors: FieldColors = componentStyle.fields().copy(
        backgroundColor = componentStyle.track, focusedBorderColor = componentStyle.accent,
        errorBorderColor = componentStyle.danger
    ),
    errorText: String? = null
) {
    require(length > 0) { "length 必须为正数" }
    require(cellSize > 0.dp && spacing >= 0.dp) { "方块尺寸必须为正数，间距不能为负数" }
    val invalid = isError || !errorText.isNullOrBlank()
    val filter = remember(length, inputType) { otpFilter(length, inputType) }
    val initial = remember(value, length, inputType) {
        splitCharacters(value).filter { inputType.accepts(it) }.take(length).joinToString("")
    }
    val editor = remember { TextFieldState(initial) }
    val notifyChange by rememberUpdatedState(onValueChange)
    var lastNotified by remember { mutableStateOf(initial) }
    LaunchedEffect(initial, lastNotified, enabled) {
        if (editor.text.toString() != initial) editor.setTextAndPlaceCursorAtEnd(initial)
        lastNotified = initial
        if (!enabled) return@LaunchedEffect
        snapshotFlow { if (editor.composition == null) editor.text.toString() else null }
            .collect { text ->
                if (text != null && text != initial) {
                    lastNotified = text
                    notifyChange(text)
                }
            }
    }

    val requester = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    val filled = stringResource(Res.string.otp_filled, characterCount(initial), length)
    val errorMessage = errorText?.takeIf { it.isNotBlank() } ?: stringResource(Res.string.otp_error)
    val shake = remember { Animatable(0f) }
    val reduced = componentStyle.reduceMotion
    var wasInvalid by remember { mutableStateOf(invalid) }
    LaunchedEffect(invalid, reduced, enabled) {
        val entered = invalid && !wasInvalid
        wasInvalid = invalid
        shake.snapTo(0f)
        if (entered && !reduced && enabled) shake.animateTo(0f, keyframes {
            durationMillis = ComponentMotion.shake
            -4f at 40
            4f at 95
            -3f at 150
            2f at 205
            -1f at 255
        })
    }
    val fieldModifier = modifier.controlOpacity(enabled)
        .graphicsLayer { translationX = shake.value.dp.toPx() }
        .focusRequester(requester)
        .onFocusChanged { focused = it.isFocused }
        .semantics {
            stateDescription = filled
            if (invalid) error(errorMessage)
        }
    val keyboard = KeyboardOptions(
        keyboardType = when {
            inputType == OTPInputType.Digits && isPassword -> KeyboardType.NumberPassword
            isPassword -> KeyboardType.Password
            inputType == OTPInputType.Digits -> KeyboardType.Number
            else -> KeyboardType.Text
        },
        autoCorrectEnabled = false
    )
    // 所有格子共用一个编辑器，保留输入法、粘贴和键盘操作，只绘制自定义格子。
    val decorator = TextFieldDecorator { inner ->
        Box {
            Box(Modifier.matchParentSize().alpha(0f)) { inner() }
            val text = editor.text.toString()
            val characters = remember(text) { splitCharacters(text) }
            val cursor = characterCount(text.take(editor.selection.min)).coerceAtMost(length - 1)
            Row(
                Modifier.horizontalScroll(rememberScrollState()).clearAndSetSemantics {},
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                repeat(length) { index ->
                    val active = enabled && focused && cursor == index
                    val bringIntoView = remember { BringIntoViewRequester() }
                    LaunchedEffect(active) { if (active) bringIntoView.bringIntoView() }
                    val focusAlpha by animateFloatAsState(if (active) 1f else 0f,
                        tween(componentStyle.duration(ComponentMotion.toggle)), label = "OtpFocus")
                    val border = if (invalid) colors.errorBorderColor else
                        colors.focusedBorderColor.copy(alpha = colors.focusedBorderColor.alpha * focusAlpha)
                    Box(
                        Modifier.size(cellSize).bringIntoViewRequester(bringIntoView)
                            .clip(squircleShapeSmall).background(colors.backgroundColor)
                            .border(2.dp, border, squircleShapeSmall)
                            .pointerInput(enabled, characters) {
                                if (enabled) detectTapGestures {
                                    requester.requestFocus()
                                    val start = characters.take(index).sumOf { it.length }
                                    val end = start + (characters.getOrNull(index)?.length ?: 0)
                                    editor.edit { selection = TextRange(start, end) }
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        if (active && invalid) {
                            Spacer(Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp)
                                .fillMaxWidth(0.42f).height(2.dp).background(colors.textColor))
                        }
                        characters.getOrNull(index)?.let { character ->
                            Text(
                            if (isPassword) "*" else character,
                            modifier = Modifier.popIn(character, animate = focused),
                                color = colors.textColor, style = MaterialTheme.typography.titleMedium,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        if (isPassword) {
            BasicSecureTextField(
                state = editor, modifier = fieldModifier, enabled = enabled,
                inputTransformation = filter, keyboardOptions = keyboard,
                cursorBrush = SolidColor(Color.Transparent), decorator = decorator,
                textObfuscationMode = TextObfuscationMode.Hidden, textObfuscationCharacter = '*'
            )
        } else {
            BasicTextField(
                state = editor, modifier = fieldModifier, enabled = enabled,
                inputTransformation = filter, keyboardOptions = keyboard,
                cursorBrush = SolidColor(Color.Transparent), decorator = decorator,
                lineLimits = TextFieldLineLimits.SingleLine
            )
        }
        if (!errorText.isNullOrBlank()) Text(errorText, color = colors.errorTextColor, style = MaterialTheme.typography.labelSmall)
    }
}

private fun OTPInputType.accepts(character: String): Boolean = when (this) {
    OTPInputType.Unrestricted -> '\r' !in character && '\n' !in character
    OTPInputType.Digits -> character.singleOrNull() in '0'..'9'
    OTPInputType.Letters -> character.singleOrNull() in 'a'..'z' || character.singleOrNull() in 'A'..'Z'
}

private fun otpFilter(limit: Int, type: OTPInputType) = InputTransformation {
    if (changes.changeCount == 0) return@InputTransformation
    val text = asCharSequence().toString()
    if (splitCharacters(text).any { !type.accepts(it) }) return@InputTransformation revertAllChanges()

    // 从中间连续输入时逐格覆盖，保留未触及的后缀。删除操作仍按普通文本处理。
    if (changes.changeCount == 1) {
        val inserted = changes.getRange(0)
        val replaced = changes.getOriginalRange(0)
        if (!inserted.collapsed && inserted.max < length) {
            val added = characterCount(text.substring(inserted.min, inserted.max))
            val removed = characterCount(originalText.substring(replaced.min, replaced.max))
            if (added > removed) {
                val tail = splitCharacters(text.substring(inserted.max))
                val end = inserted.max + tail.take(added - removed).sumOf { it.length }
                delete(inserted.max, end)
            }
        }
    }
    val characters = splitCharacters(asCharSequence().toString())
    if (characters.size > limit) delete(characters.take(limit).sumOf { it.length }, length)
}

sealed interface SearchState<out T> {
    data object Idle : SearchState<Nothing>
    data class Loading(val query: String) : SearchState<Nothing>
    data class Results<T>(val query: String, val items: List<T>) : SearchState<T>
    data class Error(val query: String, val message: String) : SearchState<Nothing>
}

/**
 * 点击左侧搜索按钮或按回车触发 [onSearch]。若已用方向键高亮结果，回车改为选择该项。
 * [showClearButton] 控制右侧清除按钮。异步搜索时请保留请求的原始关键词。
 * [resultGroup] 按组名首次出现的顺序分组，组内保持原顺序。null 和空白组名归入同一无标题组。
 */
@Composable
fun <T : Any> SearchInput(
    query: String,
    onQueryChange: (String) -> Unit,
    state: SearchState<T>,
    onSearch: (String) -> Unit,
    onResultSelected: (T) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.searchSize,
    title: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    hint: String = stringResource(Res.string.search_hint),
    maxLength: Int? = null,
    showCounter: Boolean = false,
    resultKey: (T) -> Any = { it },
    resultLabel: (T) -> String = { it.toString() },
    resultEnabled: (T) -> Boolean = { true },
    resultContent: (@Composable (T, Boolean) -> Unit)? = null,
    searchButtonContent: (@Composable () -> Unit)? = null,
    popupConfig: PopupConfig = PopupConfig(),
    showClearButton: Boolean = true,
    resultGroup: ((T) -> String?)? = null,
) {
    val field = FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors)
    val requester = remember { FocusRequester() }
    val keyword = query.trim()
    // 用户操作授权本次展开。结果更新本身不会重新打开已关闭的面板。
    var openedFor by remember(field.editable) { mutableStateOf<String?>(null) }
    val matches = when (state) {
        SearchState.Idle -> false
        is SearchState.Loading -> state.query == keyword
        is SearchState.Error -> state.query == keyword
        is SearchState.Results -> state.query == keyword
    }
    val items = if (state is SearchState.Results && matches) state.items else emptyList()
    val results = rememberSearchResults(items, resultGroup)
    val navigation = rememberPopupNavigation(results.items, resultKey, resultEnabled, keyword)
    val expanded = field.editable && matches && openedFor == keyword && keyword.isNotEmpty()
    var searchCount by remember { mutableIntStateOf(0) }
    val canSearch = field.editable && keyword.isNotEmpty() && !(state is SearchState.Loading && matches)
    val index = navigation.index

    fun dismiss() {
        openedFor = null
        navigation.clear()
    }
    fun search() {
        if (!canSearch) return
        requester.requestFocus()
        navigation.clear()
        openedFor = keyword
        if (searchButtonContent == null) searchCount++
        onSearch(keyword)
    }
    fun choose(item: T) {
        if (!expanded || !resultEnabled(item)) return
        dismiss()
        onResultSelected(item)
    }
    LaunchedEffect(index, keyword) {
        if (index < 0) navigation.clear()
        if (openedFor != keyword) dismiss()
    }

    TextEditor(
        query, { text ->
            navigation.clear()
            openedFor = text.trim()
            onQueryChange(text)
        }, modifier, field, hint, maxLength, 1, 1, showCounter,
        showClearButton = showClearButton,
        requester = requester,
        // 编辑新关键词时，搜索结果尚未返回也要显示聚焦边框。
        interactionActive = openedFor != null,
        onFocusChange = { if (!it) dismiss() },
        onKey = { event ->
            when {
                event.key == Key.Escape && openedFor != null -> { dismiss(); true }
                event.key == Key.Tab -> { dismiss(); false }
                navigation.move(event.key) -> {
                    openedFor = keyword
                    true
                }
                event.isEnter -> {
                    val current = navigation.current
                    if (expanded && current != null) choose(current) else search()
                    true
                }
                else -> false
            }
        },
        leadingContent = {
            FieldActionButton(
                field = field,
                description = stringResource(Res.string.search_action),
                enabled = canSearch,
                disabledAlpha = ComponentOpacity.DisabledSearchAction,
                onClick = { search() }
            ) {
                Box(Modifier.padding(horizontal = 12.dp)) {
                    if (searchButtonContent != null) searchButtonContent()
                    else LottieIcon(LottieIcons.Search, playCount = searchCount) { completed ->
                        if (completed == searchCount) searchCount = 0
                    }
                }
            }
            FieldDivider(field)
        },
        popup = {
            AnchoredPanel(expanded, popupConfig, { dismiss() }, defaultShape = shape, focusable = false) {
                val message = when {
                    !matches -> null
                    state is SearchState.Loading -> stringResource(Res.string.search_loading)
                    state is SearchState.Error -> state.message
                    results.items.isEmpty() -> stringResource(Res.string.search_empty)
                    else -> null
                }
                val count = message ?: stringResource(Res.string.search_count, results.items.size)
                val fade = if (componentStyle.reduceMotion) null else tween<Float>(ComponentMotion.appear)
                PopupList(index, Modifier.semantics {
                    liveRegion = LiveRegionMode.Polite
                    stateDescription = count
                }) {
                    if (message != null) item(key = SearchStatus(message)) {
                        Text(message, modifier = Modifier.animateItem(fade, null, fade).padding(10.dp),
                            color = if (state is SearchState.Error) colors.errorTextColor else colors.textColor)
                    }
                    itemsIndexed(results.items, key = { _, item -> resultKey(item) }) { i, item ->
                        if (i in results.groupStarts) {
                            if (i > 0) Spacer(Modifier.height(8.dp))
                            results.groupStarts[i]?.let { SearchGroupTitle(it) }
                        }
                        val interactions = remember { MutableInteractionSource() }
                        val available = resultEnabled(item)
                        val highlighted = interactions.isHighlighted(available, i == index)
                        Box(
                            Modifier.animateItem(fade, null, fade)
                                .popupItem(available, highlighted, ComponentOpacity.DisabledSearchResult)
                                .focusProperties { canFocus = false }
                                .noRippleClickable(available, interactions) { choose(item) }
                                .semantics {
                                    selected = i == index
                                    if (resultContent != null) contentDescription = resultLabel(item)
                                }
                        ) {
                            if (resultContent != null) resultContent(item, highlighted)
                            else SearchResultItem(resultLabel(item))
                        }
                    }
                }
            }
        }
    )
}

private data class SearchStatus(val message: String)

@Composable
private fun SearchGroupTitle(title: String) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 4.dp)
            .semantics { heading() },
        color = componentStyle.secondary,
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
fun SearchResultItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingContent: (@Composable () -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null,
    shape: Shape = squircleShapeSmall,
    size: DpSize = DpSize(Dp.Unspecified, popupItemMinHeight)
) {
    val width = if (size.width == Dp.Unspecified) Modifier.fillMaxWidth() else Modifier.width(size.width)
    Row(
        modifier.then(width).heightIn(min = size.height).clip(shape).padding(popupItemPadding),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        leadingContent?.invoke()
        Column(Modifier.weight(1f)) {
            Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodySmall,
                    color = componentStyle.fields().hintColor)
            }
        }
        trailingContent?.invoke()
    }
}
