@file:OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)

package com.hamster.destop.component

import androidx.compose.animation.*
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hamster.destop.component.function.field.FieldConfig
import com.hamster.destop.component.function.field.FieldFrame
import com.hamster.destop.component.function.interaction.*
import com.hamster.destop.component.function.parseCalendarDate
import com.hamster.destop.component.function.picker.*
import com.hamster.destop.component.function.popup.AnchoredPanel
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import kotlinx.datetime.*
import kotlin.time.TimeMark
import kotlin.time.TimeSource
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** 日历负责点击、选中背景和日期语义，内容可直接调用 [DayNumber] 并叠加业务标记。 */
class CalendarDayScope internal constructor(
    box: BoxScope,
    val date: LocalDate,
    val isCurrentMonth: Boolean,
    val isToday: Boolean,
    val enabled: Boolean,
    val isSelected: Boolean,
    val isInRange: Boolean,
    val isRangeStart: Boolean,
    val isRangeEnd: Boolean,
    val isPreview: Boolean,
    val isHovered: Boolean,
    val isFocused: Boolean,
    val textColor: Color,
    val fontSize: TextUnit,
    private val emphasized: Boolean,
    private val defaultUnderline: Color
) : BoxScope by box {
    /** 可覆盖默认的今天或禁用标记，传入 Color.Unspecified 隐藏横线。 */
    @Composable
    fun DayNumber(modifier: Modifier = Modifier, underlineColor: Color = defaultUnderline) {
        if (underlineColor != Color.Unspecified) {
            Canvas(Modifier.matchParentSize()) {
                val y = dayMarkerY(fontSize)
                val halfWidth = minOf(5.dp.toPx(), size.width * 0.18f)
                drawLine(underlineColor, Offset(center.x - halfWidth, y), Offset(center.x + halfWidth, y),
                    strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
        }
        Text(date.day.toString(), modifier, color = textColor, fontSize = fontSize, maxLines = 1,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal)
    }
}

/**
 * [allowTextInput] 开启后文字区接受输入和粘贴，Enter 提交，Esc 还原，↓ 打开面板。
 * 自定义 [dateFormatter] 时可用 [dateParser] 提供对应解析，返回 null 表示格式无效。
 * 默认点击日期、空白处或右侧图标打开日历。[showClearButton] 控制字段中的清除按钮。
 * 仅非空白的校验错误阻止提交。[selectionHint] 只提供说明，不影响日期合法性。
 */
@Composable
fun DatePicker(
    value: LocalDate?,
    onValueChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.inputSize,
    title: String? = null,
    hint: String = stringResource(Res.string.date_hint),
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    dateEnabled: (LocalDate) -> Boolean = { true },
    validateDate: (LocalDate) -> String? = { null },
    selectionHint: (LocalDate?) -> String? = { null },
    showClearButton: Boolean = true,
    showTodayButton: Boolean = true,
    commitMode: DateCommitMode = DateCommitMode.Immediate,
    presets: List<DatePreset<LocalDate>> = emptyList(),
    presetsExpanded: Boolean? = null,
    onPresetsExpandedChange: (Boolean) -> Unit = {},
    dateFormatter: (LocalDate) -> String = { it.toString() },
    calendarConfig: CalendarConfig = CalendarConfig(),
    popupConfig: PopupConfig = PopupConfig(),
    allowTextInput: Boolean = false,
    dateParser: (String) -> LocalDate? = ::parseCalendarDate,
    dayContent: (@Composable CalendarDayScope.() -> Unit)? = null
) {
    val settings = CalendarOptions(
        true, calendarConfig, dateRules(minDate, maxDate, dateEnabled) { validateDate(it.start) },
        { start, _ -> selectionHint(start) }, showTodayButton, false, dayContent
    )
    DateField(
        value?.let(::dayRange), { onValueChange(it?.start) }, modifier,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        hint, null, dateFormatter, showClearButton, commitMode, settings, popupConfig,
        presets.map { preset -> DatePreset(preset.label) { dayRange(preset.value()) } },
        presetsExpanded, onPresetsExpandedChange, allowTextInput, dateParser
    )
}

/**
 * 区间包含首尾两天。第一次选择后 [selectionHint] 收到起点和 null，选完后收到排好序的两个日期。
 * [validateRange] 可检查区间内部的任意规则。返回非空白文字时保留草稿、显示错误并阻止提交。
 * [allowTextInput] 开启时可分开编辑或粘贴完整区间，Enter 同时确认两端。
 * 离开整个字段或按 Esc 会还原未提交的内容。按 ↓ 可将已输入的端点带到日历继续选。
 * [presetsExpanded] 留空由组件管理，传值时请在 [onPresetsExpandedChange] 中更新。
 */
@Composable
fun DateRangePicker(
    value: DateRange?,
    onValueChange: (DateRange?) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = DpSize(328.dp, 40.dp),
    title: String? = null,
    startHint: String = stringResource(Res.string.date_start),
    endHint: String = stringResource(Res.string.date_end),
    supportingText: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    dateEnabled: (LocalDate) -> Boolean = { true },
    minRangeDays: Int = 1,
    maxRangeDays: Int? = null,
    validateRange: (DateRange) -> String? = { null },
    selectionHint: (LocalDate?, LocalDate?) -> String? = { _, _ -> null },
    showClearButton: Boolean = true,
    showTodayButton: Boolean = true,
    showDayCount: Boolean = true,
    commitMode: DateCommitMode = DateCommitMode.Confirm,
    presets: List<DatePreset<DateRange>> = emptyList(),
    presetsExpanded: Boolean? = null,
    onPresetsExpandedChange: (Boolean) -> Unit = {},
    dateFormatter: (LocalDate) -> String = { it.toString() },
    calendarConfig: CalendarConfig = CalendarConfig(),
    popupConfig: PopupConfig = PopupConfig(),
    allowTextInput: Boolean = false,
    dateParser: (String) -> LocalDate? = ::parseCalendarDate,
    dayContent: (@Composable CalendarDayScope.() -> Unit)? = null
) {
    val settings = CalendarOptions(
        false, calendarConfig, dateRules(minDate, maxDate, dateEnabled, minRangeDays, maxRangeDays, validateRange),
        selectionHint, showTodayButton, showDayCount, dayContent
    )
    DateField(
        value, onValueChange, modifier,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        startHint, endHint, dateFormatter, showClearButton, commitMode, settings, popupConfig,
        presets, presetsExpanded, onPresetsExpandedChange, allowTextInput, dateParser
    )
}

@Composable
fun Calendar(
    selectedDate: LocalDate?,
    onDateSelected: (LocalDate) -> Unit,
    modifier: Modifier = Modifier,
    state: CalendarState = rememberCalendarState(selectedDate ?: localToday()),
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    dateEnabled: (LocalDate) -> Boolean = { true },
    validateDate: (LocalDate) -> String? = { null },
    selectionHint: (LocalDate?) -> String? = { null },
    showTodayButton: Boolean = true,
    calendarConfig: CalendarConfig = CalendarConfig(),
    dayContent: (@Composable CalendarDayScope.() -> Unit)? = null
) {
    val settings = CalendarOptions(
        true, calendarConfig, dateRules(minDate, maxDate, dateEnabled) { validateDate(it.start) },
        { day, _ -> selectionHint(day) }, showTodayButton, false, dayContent
    )
    CalendarEditor(state, DateDraft(selectedDate?.let(::dayRange)), settings, modifier) { onDateSelected(it.start) }
}

@Composable
fun Calendar(
    selectedRange: DateRange?,
    onRangeSelected: (DateRange) -> Unit,
    modifier: Modifier = Modifier,
    state: CalendarState = rememberCalendarState(selectedRange?.start ?: localToday()),
    minDate: LocalDate? = null,
    maxDate: LocalDate? = null,
    dateEnabled: (LocalDate) -> Boolean = { true },
    minRangeDays: Int = 1,
    maxRangeDays: Int? = null,
    validateRange: (DateRange) -> String? = { null },
    selectionHint: (LocalDate?, LocalDate?) -> String? = { _, _ -> null },
    showTodayButton: Boolean = true,
    showDayCount: Boolean = true,
    calendarConfig: CalendarConfig = CalendarConfig(),
    dayContent: (@Composable CalendarDayScope.() -> Unit)? = null
) {
    val settings = CalendarOptions(
        false, calendarConfig, dateRules(minDate, maxDate, dateEnabled, minRangeDays, maxRangeDays, validateRange),
        selectionHint, showTodayButton, showDayCount, dayContent
    )
    CalendarEditor(state, DateDraft(selectedRange), settings, modifier, onCommit = onRangeSelected)
}

private class CalendarOptions(
    val single: Boolean,
    val config: CalendarConfig,
    val rules: DateRules,
    val hint: (LocalDate?, LocalDate?) -> String?,
    val showToday: Boolean,
    val showCount: Boolean,
    val dayContent: (@Composable CalendarDayScope.() -> Unit)?
)

@Composable
private fun dateRules(
    min: LocalDate?, max: LocalDate?, enabled: (LocalDate) -> Boolean,
    minDays: Int = 1, maxDays: Int? = null, validate: (DateRange) -> String?
): DateRules {
    require(minDays > 0 && (maxDays == null || maxDays >= minDays))
    val tooShort = stringResource(Res.string.date_min_days, minDays)
    val tooLong = maxDays?.let { stringResource(Res.string.date_max_days, it) }
    return DateRules(min, max, enabled, stringResource(Res.string.date_unavailable)) {
        when {
            it.days < minDays -> tooShort
            maxDays != null && it.days > maxDays -> tooLong
            else -> validate(it)
        }
    }
}

private enum class DateTarget { Calendar, Start, End }

@Composable
private fun DateField(
    value: DateRange?, onChange: (DateRange?) -> Unit, modifier: Modifier, field: FieldConfig,
    startHint: String, endHint: String?, format: (LocalDate) -> String, showClear: Boolean,
    commitMode: DateCommitMode, options: CalendarOptions, popup: PopupConfig,
    presets: List<DatePreset<DateRange>>, presetsExpanded: Boolean?, onPresetsExpandedChange: (Boolean) -> Unit,
    allowTextInput: Boolean, parser: (String) -> LocalDate?
) {
    var expanded by remember(field.editable) { mutableStateOf(false) }
    val formattedStart = value?.start?.let(format).orEmpty()
    val formattedEnd = if (options.single) null else value?.endInclusive?.let(format).orEmpty()
    val editor = if (allowTextInput && field.editable) {
        remember(value, formattedStart, formattedEnd) { DateTextInput(formattedStart, formattedEnd) }
    } else null
    var opening by remember { mutableStateOf(DateDraft()) }
    var openingDate by remember { mutableStateOf<LocalDate?>(null) }
    var session by remember { mutableIntStateOf(0) }
    var localExpanded by remember { mutableStateOf(false) }
    fun open(part: DateTarget) {
        if (!field.editable || expanded) return
        val target = if (value == null || options.single) DateTarget.Calendar else part
        opening = when (target) {
            DateTarget.Calendar -> editor?.draft(parser)?.takeIf { it.range != null || it.anchor != null } ?: DateDraft(value)
            DateTarget.Start -> DateDraft(anchor = value?.endInclusive)
            DateTarget.End -> DateDraft(anchor = value?.start)
        }
        openingDate = when (target) {
            DateTarget.Calendar -> opening.range?.start ?: opening.anchor
            DateTarget.Start -> value?.start
            DateTarget.End -> value?.endInclusive
        }
        editor?.reset()
        session++
        expanded = true
    }
    fun Modifier.dateTrigger(part: DateTarget) = onPreviewKeyEvent {
        if (field.editable && it.type == KeyEventType.KeyDown && it.key == Key.DirectionDown) {
            open(part)
            true
        } else false
    }.noRippleClickable(enabled = field.editable, role = Role.DropdownList) { open(part) }

    FieldFrame(
        field, modifier, expanded, localError = editor?.error,
        onFocusChange = { if (!it) editor?.reset() }
    ) {
        // 单日字段的内边距也能打开日历，区间则保留两个端点各自的编辑入口。
        val trigger = Modifier.dateTrigger(DateTarget.Calendar)
        Row(
            Modifier.fillMaxWidth().heightIn(min = field.size.height)
                .then(if (options.single && editor == null) trigger else Modifier).padding(start = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (editor != null) {
                DateTextFields(
                    editor, field, startHint, endHint, parser, options.rules, Modifier.weight(1f),
                    onOpen = { open(DateTarget.Calendar) }, onCommit = onChange
                )
            } else if (endHint == null) {
                Text(
                    if (value == null) startHint else formattedStart,
                    Modifier.weight(1f).padding(horizontal = 2.dp, vertical = 4.dp),
                    color = if (value == null) field.colors.hintColor else field.colors.textColor,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            } else BoxWithConstraints(Modifier.weight(1f)) {
                val start = if (value == null) startHint else formattedStart
                val end = if (value == null) endHint else formattedEnd ?: endHint
                val measurer = rememberTextMeasurer()
                val textStyle = LocalTextStyle.current
                fun width(label: String) = measurer.measure(label, style = textStyle, maxLines = 1).size.width
                val stack = with(LocalDensity.current) {
                    maxOf(width(start), width(end)) * 2 + width("→") + 14.dp.roundToPx() > constraints.maxWidth
                }
                @Composable
                fun Part(label: String, part: DateTarget, modifier: Modifier) {
                    Text(
                        label, modifier = modifier
                            .heightIn(min = if (stack) 28.dp else field.size.height)
                            .dateTrigger(part)
                            .wrapContentHeight().padding(horizontal = 2.dp, vertical = 4.dp),
                        color = if (value == null) field.colors.hintColor else field.colors.textColor,
                        textAlign = TextAlign.Center,
                        maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                }
                if (stack) {
                    Column {
                        Part(start, DateTarget.Start, Modifier.fillMaxWidth())
                        HorizontalDivider(color = componentStyle.divider)
                        Part(end, DateTarget.End, Modifier.fillMaxWidth())
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Part(start, DateTarget.Start, Modifier.weight(1f))
                        Text("→", Modifier.mirrorForRtl().then(trigger).padding(horizontal = 3.dp),
                            color = field.colors.hintColor)
                        Part(end, DateTarget.End, Modifier.weight(1f))
                    }
                }
            }
            if (showClear) {
                FieldClearButton(field, value != null || editor?.empty == false, reserveSpace = editor != null) {
                    editor?.reset()
                    if (value != null) onChange(null)
                }
            }
            IconButton(
                icon = painterResource(Res.drawable.calendar_line),
                onClick = { open(DateTarget.Calendar) },
                modifier = Modifier.focusProperties { canFocus = false },
                hoverColor = Color.Transparent,
                size = minOf(40.dp, field.size.height),
                enabled = field.editable,
                tint = if (expanded) field.colors.focusedBorderColor else field.colors.textColor,
                contentDescription = stringResource(Res.string.date_calendar)
            )
        }
        AnchoredPanel(
            expanded, popup, onDismiss = { expanded = false },
            defaultSize = PopupSize(calendarWidth(options.config), 640.dp)
        ) {
            // 收起动画仍会保留内容。快速重开时也必须建立新的草稿。
            key(session) {
                val state = rememberCalendarState(openingDate ?: localToday())
                CalendarEditor(
                    state, opening, options, Modifier.fillMaxWidth(), commitMode,
                    onDismiss = { expanded = false },
                    presets = presets, presetsExpanded = presetsExpanded ?: localExpanded,
                    onPresetsExpandedChange = {
                        if (presetsExpanded == null) localExpanded = it
                        onPresetsExpandedChange(it)
                    }
                ) {
                    if (expanded) {
                        expanded = false
                        onChange(it)
                    }
                }
            }
        }
    }
}

@Composable
private fun DateTextFields(
    editor: DateTextInput, field: FieldConfig, startHint: String, endHint: String?,
    parser: (String) -> LocalDate?, rules: DateRules, modifier: Modifier,
    onOpen: () -> Unit, onCommit: (DateRange?) -> Unit
) {
    val focus = LocalFocusManager.current
    val invalid = stringResource(Res.string.date_invalid)
    val incomplete = stringResource(Res.string.date_incomplete)
    val style = LocalTextStyle.current.copy(color = field.colors.textColor)
    val measurer = rememberTextMeasurer()
    BoxWithConstraints(
        modifier.onPreviewKeyEvent { event ->
            if (event.type != KeyEventType.KeyDown || editor.composing) return@onPreviewKeyEvent false
            when {
                event.isEnter -> {
                    if (editor.submit(parser, rules, invalid, incomplete, onCommit)) focus.clearFocus()
                }
                event.key == Key.Escape -> {
                    editor.reset()
                    focus.clearFocus()
                }
                event.key == Key.DirectionDown -> onOpen()
                else -> return@onPreviewKeyEvent false
            }
            true
        }
    ) {
        // 按稳定的日期宽度排版，避免每输入一位都重建编辑器、丢失焦点。
        val stacked = endHint != null && with(LocalDensity.current) {
            measurer.measure("0000-00-00", style = style).size.width * 2 +
                measurer.measure("→", style = style).size.width + 14.dp.roundToPx() > constraints.maxWidth
        }
        @Composable
        fun Part(first: Boolean, hint: String, modifier: Modifier) {
            val text = if (first) editor.start else editor.end
            LaunchedEffect(text) { editor.observe(text) }
            PickerTextField(text, field, hint, modifier.heightIn(min = if (stacked) 28.dp else field.size.height))
        }

        if (endHint == null) {
            Part(true, startHint, Modifier.fillMaxWidth())
        } else if (stacked) {
            Column {
                Part(true, startHint, Modifier.fillMaxWidth())
                HorizontalDivider(color = componentStyle.divider)
                Part(false, endHint, Modifier.fillMaxWidth())
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Part(true, startHint, Modifier.weight(1f))
                Text("→", Modifier.mirrorForRtl().padding(horizontal = 3.dp), color = field.colors.hintColor)
                Part(false, endHint, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun calendarWidth(config: CalendarConfig) =
    maxOf(config.daySize, with(LocalDensity.current) { 24.sp.toDp() + 10.dp }) *
        (if (config.showWeekNumbers) 8 else 7) + 28.dp

@Composable
private fun CalendarEditor(
    state: CalendarState, initial: DateDraft, options: CalendarOptions, modifier: Modifier,
    mode: DateCommitMode = DateCommitMode.Immediate, onDismiss: (() -> Unit)? = null,
    presets: List<DatePreset<DateRange>> = emptyList(), presetsExpanded: Boolean = false,
    onPresetsExpandedChange: (Boolean) -> Unit = {}, onCommit: (DateRange) -> Unit
) {
    val rules = options.rules
    val config = options.config
    val style = componentStyle
    var draft by remember(initial, state) { mutableStateOf(initial) }
    var page by remember(state) { mutableStateOf(CalendarPage.Days) }
    var preview by remember(draft, page) { mutableStateOf<LocalDate?>(null) }
    var typedYear by remember(page) { mutableStateOf("") }
    val gridFocus = remember { FocusRequester() }
    var focused by remember { mutableStateOf(false) }
    var keyboard by remember { mutableStateOf(true) }
    val today = localToday()
    val scroll = rememberScrollState()
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val months = stringResource(Res.string.date_months).split(',')
    val weekdays = stringResource(Res.string.date_weekdays).split(',')
    val cursor = state.cursor.coerceIn(rules.first, rules.last)
    val range = draft.range
    val error = range?.let(rules::error)
    val hint = error ?: options.hint(draft.anchor ?: range?.start, range?.endInclusive)?.takeIf { it.isNotBlank() }
    // 独立单选日历保留原选中项，校验失败的尝试仅用于显示错误。
    val visibleDraft = if (options.single && onDismiss == null && error != null) initial else draft
    val shown = visibleDraft.preview(preview)
    val confirm = mode == DateCommitMode.Confirm && onDismiss != null
    val yearStart = cursor.yearPageStart
    LaunchedEffect(state.cursor, rules.first, rules.last) {
        if (cursor != state.cursor) state.goToDate(cursor)
    }
    LaunchedEffect(typedYear) {
        if (typedYear.isNotEmpty()) {
            kotlinx.coroutines.delay(1600)
            typedYear = ""
        }
    }
    LaunchedEffect(state) {
        if (onDismiss != null) gridFocus.requestFocus()
    }

    var lastTurn by remember(state) { mutableStateOf<TimeMark?>(null) }
    var rapidTurn by remember(state) { mutableStateOf(false) }
    fun navigate(date: LocalDate, keys: Boolean = false) {
        val next = date.coerceIn(rules.first, rules.last)
        if (page == CalendarPage.Days && next.monthStart() != state.cursor.monthStart()) {
            rapidTurn = lastTurn?.elapsedNow()?.let { it.inWholeMilliseconds < ComponentMotion.calendar } == true
            lastTurn = TimeSource.Monotonic.markNow()
        }
        state.goToDate(next)
        keyboard = keys
        preview = if (keys && page == CalendarPage.Days && rules.selectable(next)) next else null
    }

    fun changePage(next: CalendarPage) {
        page = next
        gridFocus.requestFocus()
    }

    fun choose(next: DateDraft) {
        draft = next
        preview = null
        val complete = next.range ?: return
        if (!confirm && rules.error(complete) == null) {
            if (onDismiss == null) draft = initial
            onCommit(complete)
        }
    }

    fun chooseDay(date: LocalDate) {
        if (!rules.selectable(date)) return
        navigate(date, keyboard)
        choose(draft.choose(date, options.single))
    }

    fun pickPeriod(year: Int, month: Int) {
        val offset = (year - cursor.year) * 12 + month - cursor.month.number
        navigate(cursor.plus(offset, DateTimeUnit.MONTH), keyboard)
        changePage(if (page == CalendarPage.Years) CalendarPage.Months else CalendarPage.Days)
    }

    fun pageBy(step: Int, view: CalendarPage = page) {
        navigate(state.cursor.coerceIn(rules.first, rules.last).plus(step * view.monthsPerPage, DateTimeUnit.MONTH))
    }

    fun handleKey(event: KeyEvent): Boolean {
        if (event.type != KeyEventType.KeyDown || event.isCtrlPressed || event.isMetaPressed || event.isAltPressed) return false
        keyboard = true
        if (page == CalendarPage.Years) {
            val digit = event.shortcutLabel()?.removePrefix("Num")?.singleOrNull()?.takeIf { it.isDigit() }
            if (digit != null) {
                typedYear = (typedYear + digit).takeLast(4)
                if (typedYear.length == 4) {
                    val year = typedYear.toInt()
                    if (year in rules.first.year..rules.last.year) pickPeriod(year, cursor.month.number)
                    typedYear = ""
                }
                return true
            }
            if (event.key == Key.Backspace) {
                typedYear = typedYear.dropLast(1)
                return true
            }
        }
        if (event.isEnter || event.key == Key.Spacebar) {
            if (page == CalendarPage.Days) chooseDay(cursor) else pickPeriod(cursor.year, cursor.month.number)
            return true
        }
        val next = page.keyTarget(event, cursor, config.firstDayOfWeek, rtl) ?: return false
        navigate(next, true)
        return true
    }

    val daySize = maxOf(config.daySize, with(LocalDensity.current) { 24.sp.toDp() + 8.dp })

    LaunchedEffect(error) { if (error != null) scroll.scrollTo(0) }
    Column(
        modifier.width(calendarWidth(config))
            .onPreviewKeyEvent {
                if (it.type == KeyEventType.KeyDown && it.key == Key.Escape && page != CalendarPage.Days) {
                    changePage(CalendarPage.Days)
                    true
                } else false
            }
            .onPointerEvent(PointerEventType.Press, PointerEventPass.Initial) { keyboard = false }
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val body = if (onDismiss == null) Modifier else Modifier.weight(1f, fill = false).verticalScroll(scroll)
        Column(body) {
            CalendarToolbar(page, cursor, months, rules, config, ::pageBy, ::changePage)
            Spacer(Modifier.height(6.dp))
            if (hint != null) {
                Text(
                    hint, Modifier.fillMaxWidth().padding(start = 6.dp, bottom = 6.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (error != null) style.danger else style.secondary
                )
            }
            val frame = when (page) {
                CalendarPage.Days -> cursor.monthStart()
                CalendarPage.Months -> LocalDate(cursor.year, 1, 1)
                CalendarPage.Years -> LocalDate(yearStart, 1, 1)
            }
            Box(
                Modifier.fillMaxWidth().focusRequester(gridFocus)
                    .onFocusChanged { focused = it.isFocused }
                    .onKeyEvent(::handleKey)
                    .semantics { stateDescription = cursor.toString() }
                    .focusable()
                    .calendarWheel(config.enableMouseWheel && (onDismiss == null || scroll.maxValue == 0)) { pageBy(it) }
            ) {
                AnimatedContent(
                    targetState = page to frame,
                    transitionSpec = {
                        val duration = style.duration(ComponentMotion.calendar)
                        val sign = if ((targetState.second > initialState.second) xor rtl) 1 else -1
                        if (style.reduceMotion) {
                            (EnterTransition.None togetherWith ExitTransition.None).using(null)
                        } else if (rapidTurn && initialState.first == CalendarPage.Days && targetState.first == CalendarPage.Days) {
                            (fadeIn(tween(ComponentMotion.feedback)) togetherWith fadeOut(tween(ComponentMotion.feedback))).using(null)
                        } else if (initialState.first == targetState.first) {
                            (slideInHorizontally(tween(duration)) { sign * it } + fadeIn(tween(duration))) togetherWith
                                (slideOutHorizontally(tween(duration)) { -sign * it } + fadeOut(tween(duration)))
                        } else {
                            (scaleIn(tween(duration), initialScale = 0.94f) + fadeIn(tween(duration))) togetherWith
                                fadeOut(tween(style.duration(110)))
                        }
                    }, label = "CalendarPage"
                ) { (view, date) ->
                    if (view == CalendarPage.Days) {
                        MonthGrid(
                            date, weekdays, config, daySize, rules, today, options.dayContent, single = options.single,
                            selected = visibleDraft.preview(null), shown = shown,
                            focus = if (focused && keyboard) cursor else null,
                            onHover = {
                                if (page == view && frame == date) {
                                    keyboard = false
                                    preview = it
                                }
                            },
                            onDay = {
                                if (page == view && frame == date) {
                                    gridFocus.requestFocus()
                                    chooseDay(it)
                                }
                            }
                        )
                    } else {
                        PeriodGrid(view, date, cursor, months, typedYear, rules, daySize) { year, month ->
                            if (page == view && frame == date) pickPeriod(year, month)
                        }
                    }
                }
            }
            if (presets.isNotEmpty()) {
                PresetOptions(stringResource(Res.string.date_presets), presets, presetsExpanded, onPresetsExpandedChange) { result ->
                    changePage(CalendarPage.Days)
                    navigate(result.start)
                    choose(DateDraft(result))
                }
            }
        }
        if (options.showToday || confirm || (options.showCount && shown != null)) {
            HorizontalDivider(Modifier.padding(vertical = 6.dp), color = style.divider)
            FlowRow(
                Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (options.showToday) {
                        Button(
                            onClick = {
                                changePage(CalendarPage.Days)
                                if (options.single) chooseDay(today) else navigate(today)
                            },
                            enabled = if (options.single) rules.selectable(today) else today in rules.first..rules.last,
                            backgroundColor = Color.Transparent, hoverColor = style.hover,
                            contentPadding = PaddingValues(7.dp)
                        ) { Text(stringResource(Res.string.date_today), color = style.accent, style = MaterialTheme.typography.labelLarge) }
                    }
                    if (options.showCount && shown != null) {
                        Text(
                            if (shown.days == 1) stringResource(Res.string.date_one_day)
                            else stringResource(Res.string.date_count, shown.days),
                            color = style.secondary, style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
                if (confirm) {
                    PickerActions(range != null && error == null, onDismiss) {
                        if (range != null && rules.error(range) == null) onCommit(range)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarToolbar(
    page: CalendarPage, cursor: LocalDate, months: List<String>, rules: DateRules, config: CalendarConfig,
    pageBy: (Int, CalendarPage) -> Unit, changePage: (CalendarPage) -> Unit
) {
    val style = componentStyle
    val yearStart = cursor.yearPageStart
    val previous = when (page) {
        CalendarPage.Days -> cursor.monthStart() > rules.first
        CalendarPage.Months -> cursor.year > rules.first.year
        CalendarPage.Years -> yearStart > rules.first.year
    }
    val next = when (page) {
        CalendarPage.Days -> cursor.monthStart() < rules.last.monthStart()
        CalendarPage.Months -> cursor.year < rules.last.year
        CalendarPage.Years -> yearStart + 11 < rules.last.year
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        BoxWithConstraints(Modifier.weight(1f)) {
            // 两个标题各自保留箭头和点击边距，窄卡片下给年月文字分配剩余宽度。
            val years = page == CalendarPage.Years
            val available = if (years) maxWidth - 24.dp else maxWidth - 48.dp
            val fontSize = with(LocalDensity.current) { minOf(16.sp.toDp(), available.coerceAtLeast(64.dp) / 6).toSp() }
            Row(verticalAlignment = Alignment.CenterVertically) {
                CalendarHeading(
                    if (years) "$yearStart – ${yearStart + 11}" else stringResource(Res.string.date_year, cursor.year),
                    years, fontSize,
                    Modifier.calendarWheel(config.enableMouseWheel) {
                        pageBy(it, if (years) page else CalendarPage.Months)
                    }
                ) { changePage(if (years) CalendarPage.Days else CalendarPage.Years) }
                if (!years) {
                    CalendarHeading(
                        months[cursor.month.number - 1], page == CalendarPage.Months, fontSize,
                        Modifier.calendarWheel(config.enableMouseWheel) { pageBy(it, CalendarPage.Days) }
                    ) { changePage(if (page == CalendarPage.Months) CalendarPage.Days else CalendarPage.Months) }
                }
            }
        }
        IconButton(
            painterResource(Res.drawable.left_line), { pageBy(-1, page) }, Modifier.mirrorForRtl(),
            enabled = previous, size = 32.dp, iconSize = 18.dp, tint = style.text,
            contentDescription = stringResource(Res.string.date_previous)
        )
        IconButton(
            painterResource(Res.drawable.right_line), { pageBy(1, page) }, Modifier.mirrorForRtl(),
            enabled = next, size = 32.dp, iconSize = 18.dp, tint = style.text,
            contentDescription = stringResource(Res.string.date_next)
        )
    }
}

@Composable
private fun PeriodGrid(
    view: CalendarPage, date: LocalDate, cursor: LocalDate, months: List<String>, typedYear: String,
    rules: DateRules, daySize: Dp, pickPeriod: (Int, Int) -> Unit
) {
    val style = componentStyle
    val years = view == CalendarPage.Years
    Column(Modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().heightIn(min = 26.dp), contentAlignment = Alignment.Center) {
            if (years) Text(
                typedYear.ifEmpty { stringResource(Res.string.date_year_hint) },
                style = MaterialTheme.typography.bodySmall, color = style.secondary
            )
        }
        repeat(4) { row ->
            Row {
                repeat(3) { col ->
                    val i = row * 3 + col
                    val year = if (years) date.year + i else date.year
                    val month = if (years) cursor.month.number else i + 1
                    val available = if (years) year in rules.first.year..rules.last.year
                    else LocalDate(year, month, 1) in rules.first.monthStart()..rules.last.monthStart()
                    val current = cursor.year == year && cursor.month.number == month
                    Button(
                        onClick = { pickPeriod(year, month) },
                        modifier = Modifier.weight(1f).height(daySize * 1.5f).padding(4.dp)
                            .focusProperties { canFocus = false }.semantics { selected = current },
                        contentPadding = PaddingValues(0.dp),
                        enabled = available, prominent = current,
                        backgroundColor = if (current) style.accent else Color.Transparent
                    ) {
                        Text(if (years) year.toString() else months[i], style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarHeading(text: String, active: Boolean, fontSize: TextUnit, modifier: Modifier, toggle: () -> Unit) {
    val style = componentStyle
    val color = if (active) style.accent else style.text
    Row(
        modifier.clip(squircleShapeSmall).actionFeedback(row = true, onClick = toggle)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = color, fontSize = fontSize, fontWeight = FontWeight.SemiBold, maxLines = 1)
        DropdownArrow(active, Modifier.size(14.dp), color)
    }
}

@Composable
private fun Modifier.calendarWheel(enabled: Boolean, move: (Int) -> Unit): Modifier {
    if (!enabled) return this
    var delta by remember { mutableFloatStateOf(0f) }
    return onPointerEvent(PointerEventType.Scroll) { event ->
        val change = event.changes.firstOrNull() ?: return@onPointerEvent
        val dy = change.scrollDelta.y
        if (change.isConsumed || dy == 0f) return@onPointerEvent
        delta = if (dy * delta < 0f) dy else delta + dy
        if (kotlin.math.abs(delta) >= 1f) {
            move(if (delta > 0f) 1 else -1)
            delta = 0f
        }
        change.consume()
    }
}

private fun DrawScope.dayMarkerY(fontSize: TextUnit) =
    minOf(center.y + fontSize.toPx() / 2 + 6.dp.toPx(), size.height - 3.dp.toPx())

// 按周绘制连续的胶囊，隐藏相邻月份时在当月边界收圆。
private fun Modifier.weekRangeBand(
    weekStart: LocalDate, month: LocalDate, config: CalendarConfig, range: DateRange?, color: Color
): Modifier {
    if (range == null || range.start == range.endInclusive) return this
    val start = if (config.showOutsideDays) range.start else maxOf(range.start, month)
    val end = if (config.showOutsideDays) range.endInclusive else {
        minOf(range.endInclusive, month.plus(1, DateTimeUnit.MONTH).minus(1, DateTimeUnit.DAY))
    }
    val first = weekStart.daysUntil(start).coerceAtLeast(0)
    val last = weekStart.daysUntil(end).coerceAtMost(6)
    if (first > last) return this
    val weekColumn = if (config.showWeekNumbers) 1 else 0
    return drawBehind {
        val width = size.width / (7 + weekColumn)
        val radius = minOf(width, size.height) * 0.475f
        val left = if (layoutDirection == LayoutDirection.Rtl) 6 - last else first + weekColumn
        drawRoundRect(
            color, topLeft = Offset((left + 0.5f) * width - radius, center.y - radius),
            size = Size((last - first) * width + radius * 2, radius * 2),
            cornerRadius = CornerRadius(radius)
        )
    }
}

@Composable
private fun MonthGrid(
    month: LocalDate, weekdays: List<String>, config: CalendarConfig, daySize: Dp, rules: DateRules,
    today: LocalDate, dayContent: (@Composable CalendarDayScope.() -> Unit)?,
    single: Boolean, selected: DateRange?, shown: DateRange?, focus: LocalDate?,
    onHover: (LocalDate?) -> Unit, onDay: (LocalDate) -> Unit
) {
    val style = componentStyle
    val dates = remember(month, config.firstDayOfWeek) { calendarDates(month, config.firstDayOfWeek) }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cellWidth = maxWidth / (if (config.showWeekNumbers) 8 else 7)
        val density = LocalDensity.current
        val dayFont = with(density) { minOf(14.sp.toDp(), cellWidth * 0.64f).toSp() }
        val labelFont = with(density) { minOf(11.sp.toDp(), cellWidth * 0.48f).toSp() }
        Column {
            Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically) {
                if (config.showWeekNumbers) {
                    Text(stringResource(Res.string.week_number), Modifier.weight(1f),
                        textAlign = TextAlign.Center, fontSize = labelFont, style = MaterialTheme.typography.labelSmall, color = style.secondary)
                }
                for (i in 0..6) {
                    Text(
                        weekdays[dates[i].dayOfWeek.ordinal], Modifier.weight(1f),
                        textAlign = TextAlign.Center, fontSize = labelFont, style = MaterialTheme.typography.labelSmall,
                        color = style.secondary
                    )
                }
            }
            val band = style.accent.copy(alpha = if (shown == selected) 0.18f else 0.10f)
            repeat(6) { row ->
                Row(Modifier.fillMaxWidth().height(daySize)
                    .weekRangeBand(dates[row * 7], month, config, shown, band)) {
                    if (config.showWeekNumbers) {
                        val (year, week) = calendarWeek(dates[row * 7])
                        val label = stringResource(Res.string.week_label, year, week)
                        Box(Modifier.weight(1f).fillMaxHeight().clearAndSetSemantics { contentDescription = label },
                            contentAlignment = Alignment.Center) {
                            Text(week.toString(), color = style.secondary, fontSize = labelFont, style = MaterialTheme.typography.labelSmall)
                            Spacer(Modifier.align(Alignment.CenterEnd).width(1.dp).fillMaxHeight(0.5f).background(style.divider))
                        }
                    }
                    repeat(7) { col ->
                        val day = dates[row * 7 + col]
                        val other = day.month != month.month
                        val cell = Modifier.weight(1f).fillMaxHeight()
                        if ((other && !config.showOutsideDays) || day.year !in 1..9999) {
                            Spacer(cell)
                        } else {
                            val enabled = rules.selectable(day)
                            val inRange = shown != null && day in shown
                            val endpoint = day == shown?.start || day == shown?.endInclusive
                            val chosen = selected != null && day in selected
                            val isToday = config.highlightToday && day == today
                            val weekend = config.highlightWeekend && day.dayOfWeek.ordinal >= 5
                            val source = remember { MutableInteractionSource() }
                            val hovered by source.collectIsHoveredAsState()
                            val pressed by source.collectIsPressedAsState()
                            val hoverAlpha by animateFloatAsState(
                                if (hovered && !inRange) 1f else 0f,
                                tween(style.duration(110)), label = "DayHover"
                            )
                            val ink = when {
                                endpoint -> if (style.accent.luminance() < 0.18f) Color.White else Color.Black
                                other -> style.adjacentMonthText
                                !enabled -> style.secondary
                                isToday -> style.accent
                                weekend -> style.danger
                                else -> style.text
                            }
                            val scale by animateFloatAsState(
                                when {
                                    pressed -> 0.88f
                                    endpoint -> 1f
                                    else -> 0.92f
                                }, tween(style.duration(130)), label = "DayScale"
                            )
                            Box(
                                cell.focusProperties { canFocus = false }
                                    .onPointerEvent(PointerEventType.Enter) { onHover(day.takeIf { enabled }) }
                                    .onPointerEvent(PointerEventType.Exit) { onHover(null) }
                                    .semantics {
                                        contentDescription = day.toString()
                                        this.selected = chosen
                                    }
                                    .noRippleClickable(enabled, source) { onDay(day) },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(Modifier.matchParentSize()) {
                                    val radius = size.minDimension * if (!single && endpoint) 0.375f else 0.40f
                                    when {
                                        endpoint -> drawCircle(style.accent, radius * scale)
                                        pressed -> drawCircle(style.pressed, radius * scale)
                                        hoverAlpha > 0f -> drawCircle(style.hover, radius * scale, alpha = hoverAlpha)
                                    }
                                    if (!single && isToday && !endpoint) {
                                        drawCircle(style.accent, 1.6.dp.toPx(), Offset(center.x, dayMarkerY(dayFont)))
                                    }
                                    if (day == focus) {
                                        drawCircle(style.accent, size.minDimension * 0.47f, style = Stroke(1.5.dp.toPx()))
                                    }
                                }
                                val scope = CalendarDayScope(
                                    this, day, isCurrentMonth = !other, isToday = day == today, enabled = enabled,
                                    isSelected = chosen, isInRange = inRange,
                                    isRangeStart = day == shown?.start, isRangeEnd = day == shown?.endInclusive,
                                    isPreview = inRange && !chosen, isHovered = hovered, isFocused = day == focus,
                                    textColor = ink, fontSize = dayFont, emphasized = endpoint || isToday,
                                    defaultUnderline = when {
                                        !single || endpoint -> Color.Unspecified
                                        !enabled -> style.danger
                                        isToday -> style.accent
                                        else -> Color.Unspecified
                                    }
                                )
                                if (dayContent == null) {
                                    scope.DayNumber(Modifier.controlOpacity(enabled || endpoint))
                                } else {
                                    Box(Modifier.matchParentSize().controlOpacity(enabled || endpoint).clipToBounds(),
                                        contentAlignment = Alignment.Center) {
                                        CompositionLocalProvider(LocalContentColor provides ink) { scope.dayContent() }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
