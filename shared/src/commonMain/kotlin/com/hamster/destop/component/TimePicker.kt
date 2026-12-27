@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hamster.destop.component

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hamster.destop.component.function.field.FieldConfig
import com.hamster.destop.component.function.field.FieldFrame
import com.hamster.destop.component.function.interaction.isEnter
import com.hamster.destop.component.function.interaction.noRippleClickable
import com.hamster.destop.component.function.interaction.shortcutLabel
import com.hamster.destop.component.function.parsePickerTime
import com.hamster.destop.component.function.picker.*
import com.hamster.destop.component.function.popup.AnchoredPanel
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalTime
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 以本地时间表示一天中的时刻。minTime 和 maxTime 均包含边界。
 * 默认确认时提交，Immediate 模式每次完成有效调整就提交，面板保持打开。
 * 开启 allowTextInput 后可直接输入或粘贴，回车提交，方向下键打开滚轮。
 */
@Composable
fun TimePicker(
    value: LocalTime?,
    onValueChange: (LocalTime?) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.inputSize,
    title: String? = null,
    hint: String = stringResource(Res.string.time_hint),
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    minTime: LocalTime? = null,
    maxTime: LocalTime? = null,
    validateTime: (LocalTime) -> String? = { null },
    selectionHint: (LocalTime) -> String? = { null },
    showClearButton: Boolean = true,
    commitMode: DateCommitMode = DateCommitMode.Confirm,
    presets: List<DatePreset<LocalTime>> = emptyList(),
    presetsExpanded: Boolean? = null,
    onPresetsExpandedChange: (Boolean) -> Unit = {},
    timeConfig: TimePickerConfig = TimePickerConfig(),
    popupConfig: PopupConfig = PopupConfig(),
    allowTextInput: Boolean = false,
    timeFormatter: ((LocalTime) -> String)? = null,
    timeParser: (String) -> LocalTime? = ::parsePickerTime
) {
    val field = FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors)
    val twelve = when (timeConfig.format) {
        TimeFormat.System -> remember { systemUses12Hours() }
        TimeFormat.Hour12 -> true
        TimeFormat.Hour24 -> false
    }
    val rules = remember(timeConfig, twelve, minTime, maxTime) { TimeRules(timeConfig, twelve, minTime, maxTime) }
    val am = stringResource(Res.string.time_am)
    val pm = stringResource(Res.string.time_pm)
    val invalid = stringResource(Res.string.time_invalid)
    val outOfBounds = stringResource(Res.string.time_bounds)
    val step = stringResource(Res.string.time_step)
    val empty = stringResource(Res.string.time_empty)
    fun error(time: LocalTime): String? = when {
        !rules.available -> empty
        !rules.inBounds(time) -> outOfBounds
        !rules.aligned(time) -> step
        else -> validateTime(time)?.takeIf { it.isNotBlank() }
    }

    val formatted = value?.let { timeFormatter?.invoke(it) ?: it.pickerText(twelve, rules.seconds, am, pm) }.orEmpty()
    val editor = if (allowTextInput && field.editable) remember(value, formatted) { TextFieldState(formatted) } else null
    var inputError by remember(editor?.text) { mutableStateOf<String?>(null) }
    var expanded by remember(field.editable, rules) { mutableStateOf(false) }
    var opening by remember { mutableStateOf(LocalTime(0, 0)) }
    var session by remember { mutableIntStateOf(0) }
    var localPresets by remember { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    fun reset() {
        inputError = null
        editor?.setTextAndPlaceCursorAtEnd(formatted)
    }
    fun open() {
        if (expanded || !field.editable) return
        val typed = editor?.text?.toString()?.takeIf { it.isNotBlank() && it != formatted }?.let(timeParser)
        opening = rules.nearest(typed ?: value ?: localTimeNow())
        reset()
        session++
        expanded = true
    }
    fun submit(text: String) {
        val parsed = if (text.isBlank()) null else timeParser(text.trim())
        inputError = when {
            parsed != null -> error(parsed)
            text.isBlank() -> null
            else -> invalid
        }
        if (inputError == null) {
            focus.clearFocus()
            onValueChange(parsed)
        }
    }

    FieldFrame(field, modifier, expanded, localError = inputError, onFocusChange = { if (!it) reset() }) {
        val trigger = if (editor != null) Modifier else Modifier.onPreviewKeyEvent {
            if (field.editable && it.type == KeyEventType.KeyDown && it.key == Key.DirectionDown) {
                open()
                true
            } else false
        }.noRippleClickable(enabled = field.editable, role = Role.DropdownList, onClick = ::open)
        Row(
            Modifier.fillMaxWidth().heightIn(min = size.height).then(trigger).padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (editor != null) {
                PickerTextField(editor, field, hint, Modifier.weight(1f).heightIn(min = size.height)
                    .onPreviewKeyEvent {
                        if (it.type != KeyEventType.KeyDown || editor.composition != null) return@onPreviewKeyEvent false
                        when {
                            it.isEnter -> submit(editor.text.toString())
                            it.key == Key.Escape -> focus.clearFocus()
                            it.key == Key.DirectionDown -> open()
                            else -> return@onPreviewKeyEvent false
                        }
                        true
                    })
            } else {
                Text(if (value == null) hint else formatted, Modifier.weight(1f).padding(horizontal = 2.dp),
                    color = if (value == null) colors.hintColor else colors.textColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (showClearButton) {
                FieldClearButton(field, value != null || !editor?.text.isNullOrEmpty(), reserveSpace = editor != null) {
                    reset()
                    if (value != null) onValueChange(null)
                }
            }
            IconButton(
                icon = painterResource(Res.drawable.time_line), onClick = ::open,
                modifier = Modifier.focusProperties { canFocus = false },
                hoverColor = Color.Transparent, size = minOf(40.dp, size.height), enabled = field.editable,
                tint = if (expanded) colors.focusedBorderColor else colors.textColor,
                contentDescription = stringResource(Res.string.time_open)
            )
        }
        val width = with(LocalDensity.current) { maxOf(264.dp, (if (twelve) 244.sp else 210.sp).toDp()) }
        AnchoredPanel(expanded, popupConfig, onDismiss = { expanded = false }, defaultSize = PopupSize(width, 480.dp)) {
            key(session) {
                TimeEditor(
                    opening, rules, commitMode, ::error, selectionHint, presets,
                    presetsExpanded ?: localPresets,
                    onPresetsExpandedChange = {
                        if (presetsExpanded == null) localPresets = it
                        onPresetsExpandedChange(it)
                    },
                    onDismiss = { expanded = false },
                    onCommit = { if (expanded) onValueChange(it) }
                )
            }
        }
    }
}

@Composable
private fun TimeEditor(
    initial: LocalTime, rules: TimeRules, mode: DateCommitMode,
    error: (LocalTime) -> String?, selectionHint: (LocalTime) -> String?,
    presets: List<DatePreset<LocalTime>>, presetsExpanded: Boolean, onPresetsExpandedChange: (Boolean) -> Unit,
    onDismiss: () -> Unit, onCommit: (LocalTime) -> Unit
) {
    val style = componentStyle
    val confirm = mode == DateCommitMode.Confirm
    var draft by remember { mutableStateOf(initial) }
    var editing by remember { mutableStateOf<TimePart?>(null) }
    var digits by remember { mutableStateOf("") }
    val requesters = remember(rules) { rules.parts.associateWith { FocusRequester() } }
    LaunchedEffect(requesters) { requesters.getValue(TimePart.Hour).requestFocus() }

    fun typed(part: TimePart, text: String): LocalTime? {
        val number = text.toIntOrNull() ?: return null
        val index = (0 until rules.count(part)).firstOrNull { rules.number(part, it) == number } ?: return null
        return rules.select(draft, part, index)
    }
    // 一次按键序列可能在下一帧重组前完成，提交时读取最新的草稿。
    fun current() = if (digits.isEmpty()) draft else editing?.let { typed(it, digits) }
    val candidate = current()
    val failure = if (candidate == null) stringResource(Res.string.time_invalid) else error(candidate)
    val hint = failure ?: candidate?.let(selectionHint)?.takeIf { it.isNotBlank() }
    var lastSent by remember { mutableStateOf<LocalTime?>(null) }
    fun submit(time: LocalTime) {
        if (time != lastSent) {
            lastSent = time
            onCommit(time)
        }
    }
    fun choose(time: LocalTime) {
        editing = null
        digits = ""
        draft = time
        if (!confirm && error(time) == null) submit(time)
    }
    fun chooseShortcut(time: LocalTime) {
        requesters.getValue(TimePart.Hour).requestFocus()
        choose(time)
    }
    fun finish() {
        val time = current() ?: return
        if (error(time) == null) {
            submit(time)
            onDismiss()
        }
    }
    fun begin(part: TimePart) {
        if (editing != part && digits.isNotEmpty()) current()?.let(::choose)
        editing = part
        digits = ""
    }
    fun move(part: TimePart, delta: Int) {
        val next = rules.parts.getOrNull(rules.parts.indexOf(part) + delta) ?: return
        if (digits.isNotEmpty()) choose(current() ?: return)
        editing = null
        requesters.getValue(next).requestFocus()
    }
    fun input(part: TimePart, digit: Char) {
        if (editing != part) begin(part)
        val text = if (digits.length == 1) digits + digit else digit.toString()
        digits = text
        if (text.length == 2) {
            choose(typed(part, text) ?: return)
            rules.parts.getOrNull(rules.parts.indexOf(part) + 1)?.let { requesters.getValue(it).requestFocus() }
        }
    }

    val height = with(LocalDensity.current) { maxOf(36.dp, 26.sp.toDp() + 8.dp) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            if (hint != null) {
                Text(hint, Modifier.fillMaxWidth().padding(bottom = 6.dp).semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall, color = if (failure != null) style.danger else style.secondary)
            }
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                Spacer(Modifier.fillMaxWidth().padding(bottom = height * 2).height(height)
                    .background(style.track, squircleShapeSmall))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    for (part in rules.parts) {
                        if (part == TimePart.Minute || part == TimePart.Second) {
                            Box(Modifier.height(height * 5), contentAlignment = Alignment.Center) {
                                Text(":", color = style.text, fontSize = 18.sp)
                            }
                        }
                        val label = stringResource(when (part) {
                            TimePart.Period -> Res.string.time_period
                            TimePart.Hour -> Res.string.time_hour
                            TimePart.Minute -> Res.string.time_minute
                            TimePart.Second -> Res.string.time_second
                        })
                        Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(label, color = style.secondary, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                            TimeWheel(
                                rules, candidate ?: draft, part, label, height, requesters.getValue(part),
                                digits.takeIf { editing == part },
                                onSelect = ::choose,
                                onEdit = { begin(part) },
                                onKey = { event ->
                                    val digit = event.shortcutLabel()?.removePrefix("Num")?.singleOrNull()?.takeIf { it.isDigit() }
                                    when {
                                        event.isEnter -> finish()
                                        event.key == Key.DirectionLeft -> move(part, -1)
                                        event.key == Key.DirectionRight -> move(part, 1)
                                        event.key == Key.Backspace && editing == part -> digits = digits.dropLast(1)
                                        digit != null && part != TimePart.Period -> input(part, digit)
                                        else -> return@TimeWheel false
                                    }
                                    true
                                }
                            )
                        }
                    }
                }
            }
            if (presets.isNotEmpty()) {
                PresetOptions(stringResource(Res.string.time_presets), presets, presetsExpanded,
                    onPresetsExpandedChange, ::chooseShortcut)
            }
        }
        if (rules.config.showNowButton || confirm) {
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = style.divider)
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Box {
                    if (rules.config.showNowButton) {
                        Button(onClick = { chooseShortcut(rules.nearest(localTimeNow())) }, enabled = rules.available,
                            backgroundColor = Color.Transparent, hoverColor = style.hover, contentPadding = PaddingValues(7.dp)) {
                            Text(stringResource(Res.string.time_now), color = style.accent, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
                if (confirm) PickerActions(failure == null, onDismiss, ::finish)
            }
        }
    }
}

/** offset 以行为单位。拖动时只移动数字，松开后一次性提交目标行并吸附。 */
@Composable
private fun TimeWheel(
    rules: TimeRules, time: LocalTime, part: TimePart, label: String, height: Dp,
    focus: FocusRequester, digits: String?, onSelect: (LocalTime) -> Unit,
    onEdit: () -> Unit, onKey: (KeyEvent) -> Boolean
) {
    val style = componentStyle
    val index = rules.index(time, part)
    val count = rules.count(part)
    val cyclic = part != TimePart.Period && count > 1
    val am = stringResource(Res.string.time_am)
    val pm = stringResource(Res.string.time_pm)
    fun text(i: Int) = when {
        part != TimePart.Period -> rules.number(part, i).twoDigits()
        i == 0 -> am
        else -> pm
    }
    fun rowIndex(delta: Int) = if (cyclic) (index + delta).mod(count) else index + delta
    val rowPx = with(LocalDensity.current) { height.toPx() }
    var offset by remember { mutableFloatStateOf(0f) }
    var scroll by remember { mutableFloatStateOf(0f) }
    var snap by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(style.reduceMotion) {
        if (style.reduceMotion && snap?.isActive == true) {
            snap?.cancel()
            offset = 0f
        }
    }
    fun settle(delta: Int) {
        snap?.cancel()
        val target = rules.select(time, part, rowIndex(delta))
        if (target != null && delta != 0) {
            onSelect(target)
            offset -= delta
        }
        // 大幅滚动保留全部输入，只限制屏幕上需要追赶的距离。
        offset = if (style.reduceMotion) 0f else offset.coerceIn(-5f, 5f)
        if (offset == 0f) return
        val duration = if (abs(offset) <= 1f) 140 else 210
        snap = scope.launch {
            animate(offset, 0f, animationSpec = tween(duration)) { value, _ -> offset = value }
        }
    }
    val tap by rememberUpdatedState<(Int) -> Unit> { delta ->
        focus.requestFocus()
        if (delta == 0 && part != TimePart.Period) onEdit() else settle(delta)
    }
    var focused by remember { mutableStateOf(false) }
    val draggable = rememberDraggableState { dy ->
        val next = offset - dy / rowPx
        offset = if (cyclic) next else next.coerceIn(-index.toFloat(), (count - 1 - index).toFloat())
    }
    Box(
        Modifier.fillMaxWidth().height(height * 5).clipToBounds()
            .focusRequester(focus).onFocusChanged { focused = it.isFocused }
            .onPreviewKeyEvent {
                if (it.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                when (it.key) {
                    Key.DirectionUp -> settle(-1)
                    Key.DirectionDown -> settle(1)
                    else -> return@onPreviewKeyEvent onKey(it)
                }
                true
            }
            .semantics {
                contentDescription = label
                stateDescription = digits?.takeIf { it.isNotEmpty() } ?: text(index)
                onClick { tap(0); true }
                scrollBy { _, y -> settle(if (y < 0f) -1 else 1); true }
            }
            .focusable()
            .onPointerEvent(PointerEventType.Scroll) { event ->
                val change = event.changes.firstOrNull() ?: return@onPointerEvent
                val dy = change.scrollDelta.y
                if (dy == 0f || change.isConsumed) return@onPointerEvent
                change.consume()
                focus.requestFocus()
                scroll = if (dy * scroll < 0f) dy else scroll + dy
                if (abs(scroll) >= 1f) {
                    val steps = scroll.toInt()
                    scroll -= steps
                    settle(steps)
                }
            }
            .draggable(draggable, Orientation.Vertical, enabled = count > 1,
                onDragStarted = {
                    focus.requestFocus()
                    snap?.cancel()
                },
                onDragStopped = { velocity ->
                    val delta = wheelLanding(offset, velocity, rowPx)
                    settle(if (cyclic) delta else delta.coerceIn(-index, count - 1 - index))
                })
            .pointerInput(rowPx) {
                detectTapGestures { tap(((it.y - size.height / 2f) / rowPx + offset).roundToInt()) }
            },
        contentAlignment = Alignment.Center
    ) {
        if (focused && digits != null) {
            Spacer(Modifier.fillMaxWidth().height(height).padding(3.dp)
                .background(style.accent.copy(alpha = 0.16f), squircleShapeSmall))
        }
        val center by remember { derivedStateOf { offset.roundToInt() } }
        for (delta in center - 3..center + 3) {
            val i = rowIndex(delta)
            if (i !in 0 until count) continue
            val enabled = rules.select(time, part, i) != null
            BasicText(
                if (delta == 0 && !digits.isNullOrEmpty()) digits else text(i),
                modifier = Modifier.clearAndSetSemantics { }.graphicsLayer {
                    val distance = delta - offset
                    val fraction = (abs(distance) / 2.6f).coerceAtMost(1f)
                    translationY = distance * rowPx
                    alpha = (1f - fraction) * if (enabled) 1f else 0.32f
                    scaleX = 1f - 0.22f * fraction
                    scaleY = scaleX
                    rotationX = -distance * 13f
                },
                color = {
                    if (focused) lerp(style.text, style.accent, (1f - abs(delta - offset)).coerceIn(0f, 1f))
                    else style.text
                },
                style = LocalTextStyle.current.copy(
                    fontFeatureSettings = "tnum", fontSize = 19.sp,
                    fontWeight = if (delta == center) FontWeight.SemiBold else FontWeight.Normal
                ),
                maxLines = 1
            )
        }
    }
}
