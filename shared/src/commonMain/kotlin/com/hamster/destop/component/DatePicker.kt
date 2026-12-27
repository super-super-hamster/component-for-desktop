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
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.focus.*
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import com.hamster.destop.component.function.*
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import kotlinx.datetime.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

/** 仅非空白的校验错误阻止提交。selectionHint 只提供说明，不影响日期合法性。 */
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
    popupConfig: PopupConfig = PopupConfig()
) {
    val settings = CalendarOptions(
        true, calendarConfig, dateRules(minDate, maxDate, dateEnabled) { validateDate(it.start) },
        { start, _ -> selectionHint(start) }, showTodayButton, false
    )
    DateField(
        value?.let(::dayRange), { onValueChange(it?.start) }, modifier,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        hint, null, dateFormatter, showClearButton, commitMode, settings, popupConfig,
        presets.map { preset -> DatePreset(preset.label) { dayRange(preset.value()) } },
        presetsExpanded, onPresetsExpandedChange
    )
}

/**
 * 区间包含首尾两天。第一次选择后 [selectionHint] 收到起点和 null，选完后收到排好序的两个日期。
 * [validateRange] 可检查区间内部的任意规则。返回非空白文字时保留草稿、显示错误并阻止提交。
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
    popupConfig: PopupConfig = PopupConfig()
) {
    val settings = CalendarOptions(
        false, calendarConfig, dateRules(minDate, maxDate, dateEnabled, minRangeDays, maxRangeDays, validateRange),
        selectionHint, showTodayButton, showDayCount
    )
    DateField(
        value, onValueChange, modifier,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        startHint, endHint, dateFormatter, showClearButton, commitMode, settings, popupConfig,
        presets, presetsExpanded, onPresetsExpandedChange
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
    calendarConfig: CalendarConfig = CalendarConfig()
) {
    val settings = CalendarOptions(
        true, calendarConfig, dateRules(minDate, maxDate, dateEnabled) { validateDate(it.start) },
        { day, _ -> selectionHint(day) }, showTodayButton, false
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
    calendarConfig: CalendarConfig = CalendarConfig()
) {
    val settings = CalendarOptions(
        false, calendarConfig, dateRules(minDate, maxDate, dateEnabled, minRangeDays, maxRangeDays, validateRange),
        selectionHint, showTodayButton, showDayCount
    )
    CalendarEditor(state, DateDraft(selectedRange), settings, modifier, onCommit = onRangeSelected)
}

private class CalendarOptions(
    val single: Boolean,
    val config: CalendarConfig,
    val rules: DateRules,
    val hint: (LocalDate?, LocalDate?) -> String?,
    val showToday: Boolean,
    val showCount: Boolean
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
    presets: List<DatePreset<DateRange>>, presetsExpanded: Boolean?, onPresetsExpandedChange: (Boolean) -> Unit
) {
    var expanded by remember(field.editable) { mutableStateOf(false) }
    var target by remember { mutableStateOf(DateTarget.Calendar) }
    var session by remember { mutableIntStateOf(0) }
    var localExpanded by remember { mutableStateOf(false) }
    fun open(part: DateTarget) {
        if (!field.editable || expanded) return
        target = if (value == null || options.single) DateTarget.Calendar else part
        session++
        expanded = true
    }
    FieldFrame(field, modifier, expanded) {
        Row(Modifier.fillMaxWidth().padding(start = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            BoxWithConstraints(Modifier.weight(1f)) {
                val start = value?.start?.let(format) ?: startHint
                val end = if (endHint == null) null else value?.endInclusive?.let(format) ?: endHint
                val measurer = rememberTextMeasurer()
                val textStyle = LocalTextStyle.current
                fun width(label: String) = measurer.measure(label, style = textStyle, maxLines = 1).size.width
                val stack = end != null && with(LocalDensity.current) {
                    maxOf(width(start), width(end)) * 2 + width("→") + 14.dp.roundToPx() > constraints.maxWidth
                }
                @Composable
                fun Part(label: String, part: DateTarget, modifier: Modifier) {
                    Text(
                        label, modifier = modifier
                            .heightIn(min = if (stack) 28.dp else field.size.height)
                            .onPreviewKeyEvent {
                                if (it.type == KeyEventType.KeyDown && it.key == Key.DirectionDown && field.editable) {
                                    open(part)
                                    true
                                } else false
                            }
                            .actionFeedback(enabled = field.editable, row = true) { open(part) }
                            .wrapContentHeight().padding(horizontal = 2.dp, vertical = 4.dp),
                        color = if (value == null) field.colors.hintColor else field.colors.textColor,
                        textAlign = if (end == null) TextAlign.Start else TextAlign.Center,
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
                        if (end != null) {
                            Text("→", Modifier.mirrorForRtl().actionFeedback(field.editable) { open(DateTarget.Calendar) }
                                .padding(horizontal = 3.dp), color = field.colors.hintColor)
                            Part(end, DateTarget.End, Modifier.weight(1f))
                        }
                    }
                }
            }
            if (showClear) FieldClearButton(field, value != null) { onChange(null) }
            IconButton(
                painterResource(Res.drawable.calendar_line), { open(DateTarget.Calendar) },
                size = minOf(32.dp, field.size.height), enabled = field.editable,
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
                val initial = when (target) {
                    DateTarget.Calendar -> DateDraft(value)
                    DateTarget.Start -> DateDraft(anchor = value?.endInclusive)
                    DateTarget.End -> DateDraft(anchor = value?.start)
                }
                val date = if (target == DateTarget.End) value?.endInclusive else value?.start
                val state = rememberCalendarState(date ?: localToday())
                CalendarEditor(
                    state, initial, options, Modifier.fillMaxWidth(), commitMode,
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
private fun calendarWidth(config: CalendarConfig) =
    maxOf(config.daySize, with(LocalDensity.current) { 24.sp.toDp() + 10.dp }) * 7 + 28.dp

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
    val shown = draft.preview(preview)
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

    fun navigate(date: LocalDate, keys: Boolean = false) {
        val next = date.coerceIn(rules.first, rules.last)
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
        navigate(cursor.plus(step * view.monthsPerPage, DateTimeUnit.MONTH))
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
                        val duration = style.duration(180)
                        val sign = if ((targetState.second > initialState.second) xor rtl) 1 else -1
                        if (initialState.first == targetState.first) {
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
                            date, weekdays, config, daySize, rules, today,
                            selected = draft.preview(null), shown = shown,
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
                PresetOptions(presets, presetsExpanded, onPresetsExpandedChange) { result ->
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
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(onDismiss, backgroundColor = Color.Transparent, hoverColor = style.hover,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(stringResource(Res.string.cancel), color = style.text, style = MaterialTheme.typography.labelLarge)
                        }
                        Button(
                            onClick = { if (range != null && rules.error(range) == null) onCommit(range) },
                            enabled = range != null && error == null, prominent = true,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
                        ) { Text(stringResource(Res.string.confirm), style = MaterialTheme.typography.labelLarge) }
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
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            CalendarHeading(
                if (page == CalendarPage.Years) "$yearStart – ${yearStart + 11}"
                else stringResource(Res.string.date_year, cursor.year),
                page == CalendarPage.Years,
                Modifier.calendarWheel(config.enableMouseWheel) {
                    pageBy(it, if (page == CalendarPage.Years) page else CalendarPage.Months)
                }
            ) { changePage(if (page == CalendarPage.Years) CalendarPage.Days else CalendarPage.Years) }
            if (page != CalendarPage.Years) {
                CalendarHeading(
                    months[cursor.month.number - 1], page == CalendarPage.Months,
                    Modifier.calendarWheel(config.enableMouseWheel) { pageBy(it, CalendarPage.Days) }
                ) { changePage(if (page == CalendarPage.Months) CalendarPage.Days else CalendarPage.Months) }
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
private fun PresetOptions(
    presets: List<DatePreset<DateRange>>, presetsExpanded: Boolean,
    onPresetsExpandedChange: (Boolean) -> Unit, onSelect: (DateRange) -> Unit
) {
    val style = componentStyle
    HorizontalDivider(Modifier.padding(top = 6.dp), color = style.divider)
    val expansion = stringResource(if (presetsExpanded) Res.string.expanded else Res.string.collapsed)
    Row(
        Modifier.fillMaxWidth().clip(squircleShapeSmall)
            .semantics { stateDescription = expansion }
            .actionFeedback(row = true) { onPresetsExpandedChange(!presetsExpanded) }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(stringResource(Res.string.date_presets), Modifier.weight(1f), color = style.text,
            style = MaterialTheme.typography.labelMedium)
        LottieIcon(LottieIcons.FoldArrow, atEnd = presetsExpanded,
            modifier = Modifier.size(16.dp).mirrorForRtl(), tint = style.secondary)
    }
    AnimatedVisibility(
        presetsExpanded,
        enter = expandVertically(tween(style.duration(160))),
        exit = shrinkVertically(tween(style.duration(120)))
    ) {
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (preset in presets) {
                Button(
                    onClick = { onSelect(preset.value()) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text(preset.label, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}

@Composable
private fun CalendarHeading(text: String, active: Boolean, modifier: Modifier, toggle: () -> Unit) {
    val style = componentStyle
    val color = if (active) style.accent else style.text
    Row(
        modifier.clip(squircleShapeSmall).actionFeedback(row = true, onClick = toggle)
            .padding(horizontal = 5.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text, color = color, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
        Image(painterResource(Res.drawable.right_line), null, Modifier.size(14.dp).rotate(if (active) -90f else 90f),
            colorFilter = ColorFilter.tint(color))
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

@Composable
private fun MonthGrid(
    month: LocalDate, weekdays: List<String>, config: CalendarConfig, daySize: Dp, rules: DateRules,
    today: LocalDate, selected: DateRange?, shown: DateRange?, focus: LocalDate?,
    onHover: (LocalDate?) -> Unit, onDay: (LocalDate) -> Unit
) {
    val style = componentStyle
    val dates = remember(month, config.firstDayOfWeek) { calendarDates(month, config.firstDayOfWeek) }
    Column {
        Row(Modifier.fillMaxWidth().heightIn(min = 26.dp), verticalAlignment = Alignment.CenterVertically) {
            for (i in 0..6) {
                Text(
                    weekdays[dates[i].dayOfWeek.ordinal], Modifier.weight(1f),
                    textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall,
                    color = style.secondary
                )
            }
        }
        repeat(6) { row ->
            Row(Modifier.fillMaxWidth().height(daySize)) {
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
                        val fill by animateColorAsState(
                            when {
                                endpoint -> style.accent
                                pressed -> style.pressed
                                hovered && !inRange -> style.hover
                                else -> Color.Transparent
                            }, tween(style.duration(110)), label = "DayFill"
                        )
                        val ink = when {
                            endpoint -> if (style.accent.luminance() < 0.18f) Color.White else Color.Black
                            !enabled || other -> style.secondary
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
                        val band = style.accent.copy(alpha = if (shown == selected) 0.18f else 0.10f)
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
                                val radius = size.minDimension * 0.40f
                                if (inRange && shown.start != shown.endInclusive) {
                                    val rtl = layoutDirection == LayoutDirection.Rtl
                                    val leftEnd = if (rtl) shown.endInclusive else shown.start
                                    val rightEnd = if (rtl) shown.start else shown.endInclusive
                                    val from = if (day == leftEnd) center.x else 0f
                                    val to = if (day == rightEnd) center.x else size.width
                                    drawRect(band, Offset(from, center.y - radius), Size(to - from, 2 * radius))
                                }
                                drawCircle(fill, radius * scale)
                                if (isToday && !endpoint) {
                                    drawCircle(style.accent, 1.6.dp.toPx(), Offset(center.x, center.y + radius * 0.78f))
                                }
                                if (day == focus) {
                                    drawCircle(style.accent, size.minDimension * 0.47f, style = Stroke(1.5.dp.toPx()))
                                }
                            }
                            Text(
                                day.day.toString(), color = ink,
                                modifier = Modifier.controlOpacity(enabled || endpoint),
                                fontSize = 14.sp, maxLines = 1,
                                fontWeight = if (endpoint || isToday) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }
    }
}
