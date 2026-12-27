package com.hamster.destop.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.selectAll
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.*
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.function.field.*
import com.hamster.destop.component.function.interaction.isEnter
import com.hamster.destop.component.function.interaction.noRippleClickable
import com.hamster.destop.component.function.navigation.rememberPopupNavigation
import com.hamster.destop.component.function.popup.OptionPanel
import com.hamster.destop.component.function.popup.Selection
import com.hamster.destop.component.function.popup.multiSelection
import com.hamster.destop.component.function.popup.singleSelection
import com.hamster.destop.component.parameter.*
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource

@Composable
fun <T : Any> Select(
    options: List<T>,
    selectedOption: T?,
    onSelectionChange: (T) -> Unit,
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
    hint: String = stringResource(Res.string.select_hint),
    optionLabel: (T) -> String = { it.toString() },
    optionKey: (T) -> Any = { it },
    optionEnabled: (T) -> Boolean = { true },
    optionContent: (@Composable (T) -> Unit)? = null,
    selectedContent: (@Composable (T) -> Unit)? = null,
    closeOnSelect: Boolean = true,
    popupConfig: PopupConfig = PopupConfig(),
) {
    val selection = singleSelection(selectedOption, optionKey, onSelectionChange)
    val selected = if (selectedOption == null) emptyList() else {
        listOf(options.firstOrNull(selection.selected) ?: selectedOption)
    }
    SelectField(
        options, selection,
        modifier, FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        popupConfig,
        hint, optionLabel, optionEnabled, optionContent, closeOnSelect, selected,
        if (selectedContent == null || selected.isEmpty()) null else { { selectedContent(selected.first()) } }
    )
}

@Composable
fun <T : Any> Select(
    options: List<T>,
    selectedOptions: Set<T>,
    onSelectionChange: (Set<T>) -> Unit,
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
    hint: String = stringResource(Res.string.select_hint),
    optionLabel: (T) -> String = { it.toString() },
    optionKey: (T) -> Any = { it },
    optionEnabled: (T) -> Boolean = { true },
    optionContent: (@Composable (T) -> Unit)? = null,
    selectedContent: (@Composable (Set<T>) -> Unit)? = null,
    closeOnSelect: Boolean = false,
    popupConfig: PopupConfig = PopupConfig(),
) {
    val selected = if (selectedOptions.isEmpty()) emptyList() else buildList {
        val remaining = selectedOptions.associateByTo(linkedMapOf(), optionKey)
        for (option in options) {
            if (remaining.remove(optionKey(option)) != null) add(option)
            if (remaining.isEmpty()) break
        }
        // 优先使用列表中的最新对象，保留尚未加载的选中项。
        addAll(remaining.values)
    }
    SelectField(
        options, multiSelection(selectedOptions, optionKey, onSelectionChange),
        modifier, FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors),
        popupConfig,
        hint, optionLabel, optionEnabled, optionContent, closeOnSelect, selected,
        if (selectedContent == null || selected.isEmpty()) null else { { selectedContent(selected.toSet()) } }
    )
}

@Composable
private fun <T : Any> SelectField(
    options: List<T>,
    selection: Selection<T>,
    modifier: Modifier,
    field: FieldConfig,
    panel: PopupConfig,
    hint: String,
    label: (T) -> String,
    enabled: (T) -> Boolean,
    optionContent: (@Composable (T) -> Unit)?,
    closeOnSelect: Boolean,
    selected: List<T>,
    display: (@Composable () -> Unit)?
) {
    val active = field.editable && options.any(enabled)
    var expanded by remember(active) { mutableStateOf(false) }
    val navigation = rememberPopupNavigation(options, selection.key, enabled, active)
    fun open() {
        if (!active) return
        val selectedIndex = if (selection.hasSelection) options.indexOfFirst { selection.selected(it) && enabled(it) } else -1
        navigation.highlightAt(if (selectedIndex >= 0) selectedIndex else options.indexOfFirst(enabled))
        expanded = true
    }
    FieldFrame(field, modifier, expanded) {
        Row(
            Modifier.fillMaxWidth()
                .onPreviewKeyEvent { event ->
                    if (active && event.type == KeyEventType.KeyDown &&
                        (event.isEnter || event.key == Key.Spacebar || event.key == Key.DirectionDown)
                    ) {
                        if (!expanded) open()
                        true
                    } else false
                }
                .noRippleClickable(enabled = active, role = Role.DropdownList) {
                    if (expanded) expanded = false else open()
                }
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.weight(1f).padding(end = 8.dp)) {
                when {
                    selected.isEmpty() -> Text(hint, color = field.colors.hintColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    display != null -> display()
                    else -> SelectionSummary(selected.map(label), !expanded && field.enabled)
                }
            }
            DropdownArrow(expanded, Modifier.size(16.dp), field.colors.textColor)
        }
        OptionPanel(
            expanded, panel, options, selection, label, enabled, optionContent,
            navigation, closeOnSelect, defaultShape = field.shape, onDismiss = { expanded = false }
        )
    }
}

@Composable
private fun SelectionSummary(labels: List<String>, showTooltip: Boolean) {
    val text = labels.joinToString("、")
    val measurer = rememberTextMeasurer()
    BoxWithConstraints {
        val overflow = measurer.measure(text, style = LocalTextStyle.current, maxLines = 1).size.width > constraints.maxWidth
        Tooltip(text, enabled = showTooltip && overflow) {
            if (overflow && labels.size > 1) {
                Row {
                    Text(labels.first(), Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(" +${labels.lastIndex}", maxLines = 1)
                }
            } else Text(text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** 保留一个 Text 的排版、滚动和语义。按小数点对齐新旧位，只有变化的数字滚动。 */
@Composable
private fun RollingNumber(formatted: String, modifier: Modifier) {
    if (componentStyle.reduceMotion) {
        Text(formatted, modifier, maxLines = 1)
        return
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val previous = remember(formatted) { layout }
    val old = previous?.layoutInput?.text?.text.orEmpty()
    val direction = remember(formatted) {
        val before = old.toDoubleOrNull()
        val after = formatted.toDoubleOrNull()
        if (before == null || after == null || !before.isFinite() || !after.isFinite()) 0
        else after.compareTo(before)
    }
    val progress = remember(formatted) { Animatable(if (direction == 0) 1f else 0f) }
    LaunchedEffect(progress) {
        if (progress.value < 1f) progress.animateTo(1f, tween(ComponentMotion.step))
    }
    val shift = old.substringBefore('.').length - formatted.substringBefore('.').length
    Text(formatted, modifier.drawWithContent {
        val current = layout
        val fraction = progress.value
        if (previous == null || fraction >= 1f || current?.layoutInput?.text?.text != formatted) {
            drawContent()
            return@drawWithContent
        }
        val travel = size.height * direction
        for (i in formatted.indices) {
            val j = i + shift
            val cell = current.getBoundingBox(i)
            clipRect(left = cell.left, right = cell.right) {
                if (!formatted[i].isDigit() || formatted[i] == old.getOrNull(j)) {
                    drawText(current)
                } else {
                    if (old.getOrNull(j)?.isDigit() == true) {
                        val x = cell.left - previous.getBoundingBox(j).left
                        drawText(previous, topLeft = Offset(x, -travel * fraction))
                    }
                    drawText(current, topLeft = Offset(0f, travel * (1f - fraction)))
                }
            }
        }
    }, maxLines = 1, onTextLayout = { layout = it })
}

@Composable
fun NumberSelect(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.numberSize,
    title: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    range: IntRange? = null,
    step: Int = 1
) {
    val rules = remember(range, step) { integerRules(range, step) }
    NumberEditor(
        value, onValueChange, modifier, rules,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors)
    )
}

@Composable
fun NumberSelect(
    value: Double,
    onValueChange: (Double) -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = squircleShapeSmall,
    size: DpSize = FieldDefaults.numberSize,
    title: String? = null,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    isError: Boolean = false,
    errorText: String? = null,
    supportingText: String? = null,
    colors: FieldColors = componentStyle.fields(),
    range: ClosedFloatingPointRange<Double>? = null,
    step: Double = 0.1,
    decimalPlaces: Int = 2
) {
    val rules = remember(range, step, decimalPlaces) { decimalRules(range, step, decimalPlaces) }
    NumberEditor(
        value, onValueChange, modifier, rules,
        FieldConfig(shape, size, title, enabled, readOnly, isError, errorText, supportingText, colors)
    )
}

@Composable
private fun <T : Number> NumberEditor(
    value: T,
    onValueChange: (T) -> Unit,
    modifier: Modifier,
    rules: NumberRules<T>,
    field: FieldConfig
) {
    val formatted = rules.format(value)
    val current = rules.evaluate(formatted)
    var editor by remember(value, rules, field.editable) { mutableStateOf<TextFieldState?>(null) }
    var warning by remember(value, rules, field.editable) { mutableStateOf<NumberError?>(null) }
    val inputFocus = remember { FocusRequester() }
    val displayFocus = remember { FocusRequester() }
    var restoreFocus by remember { mutableStateOf(false) }
    var editorFocused by remember { mutableStateOf(false) }

    fun start() {
        if (!field.editable) return
        warning = null
        editorFocused = false
        editor = TextFieldState(formatted).apply { edit { selectAll() } }
    }

    fun finish(direction: Int = 0, leaving: Boolean = false) {
        val draft = editor
        if (!field.editable || draft?.composition != null) return
        val result = rules.evaluate(draft?.text?.toString() ?: formatted, direction)
        warning = result.error
        if (result.value == null && !leaving) {
            if (draft != null) inputFocus.requestFocus()
            return
        }
        editor = null
        if (draft != null && !leaving) restoreFocus = true
        result.value?.let { if (it != value) onValueChange(it) }
    }

    LaunchedEffect(editor) {
        if (editor != null) inputFocus.requestFocus()
        else if (restoreFocus) {
            restoreFocus = false
            if (field.editable) displayFocus.requestFocus()
        }
    }

    val draft = editor
    val error = warning ?: if (draft == null) current.error else null
    FieldFrame(
        field, modifier, interactionActive = draft != null, restoringFocus = restoreFocus, localError = error?.let { stringResource(it.message, *it.arguments) },
        onFocusChange = { focused ->
            if (!focused && editor != null && editorFocused) finish(leaving = true)
        }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            @Composable
            fun StepButton(direction: Int) {
                val canStep = field.editable && (draft != null ||
                    (current.error == null && rules.evaluate(formatted, direction).value != value))
                FieldActionButton(
                    field = field,
                    description = stringResource(if (direction > 0) Res.string.increase else Res.string.decrease),
                    enabled = canStep,
                    disabledAlpha = if (field.editable) ComponentOpacity.DisabledStep else 1f,
                    onClick = { finish(direction) },
                    modifier = Modifier.width(36.dp)
                ) {
                    Image(
                        painter = painterResource(if (direction > 0) Res.drawable.add_line else Res.drawable.minimize_line),
                        contentDescription = null,
                        colorFilter = componentStyle.iconFilter,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            StepButton(-1)
            FieldDivider(field)
            val center = Modifier.weight(1f).heightIn(min = field.size.height)
            if (draft == null) {
                Tooltip(stringResource(Res.string.number_hint), modifier = center, enabled = field.editable) {
                    Box(
                        Modifier.fillMaxWidth().heightIn(min = field.size.height).focusRequester(displayFocus)
                            .onPreviewKeyEvent {
                                if (it.type != KeyEventType.KeyDown || !field.editable) return@onPreviewKeyEvent false
                                when (it.key) {
                                    Key.F2 -> start()
                                    Key.DirectionUp -> finish(1)
                                    Key.DirectionDown -> finish(-1)
                                    else -> return@onPreviewKeyEvent false
                                }
                                true
                            }
                            .focusable(enabled = field.enabled)
                            .pointerInput(field.editable, formatted) {
                                if (field.editable) detectTapGestures(
                                    onTap = { displayFocus.requestFocus() },
                                    onDoubleTap = { start() }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        val scroll = Modifier.horizontalScroll(rememberScrollState(), enabled = field.enabled)
                        if (field.readOnly && field.enabled) {
                            SelectionContainer { Text(formatted, modifier = scroll, maxLines = 1) }
                        } else {
                            RollingNumber(formatted, scroll)
                        }
                    }
                }
            } else {
                BasicTextField(
                    state = draft,
                    modifier = center.focusRequester(inputFocus)
                        .onFocusChanged { if (it.isFocused) editorFocused = true }
                        .onPreviewKeyEvent { event ->
                            when {
                                event.type != KeyEventType.KeyDown || draft.composition != null -> false
                                event.isEnter -> { finish(); true }
                                event.key == Key.Escape -> {
                                    warning = null
                                    restoreFocus = true
                                    editor = null
                                    true
                                }
                                else -> false
                            }
                        },
                    lineLimits = TextFieldLineLimits.SingleLine,
                    cursorBrush = SolidColor(field.colors.focusedBorderColor),
                    textStyle = LocalTextStyle.current.copy(color = field.colors.textColor, textAlign = TextAlign.Center),
                    decorator = { inner -> Box(Modifier.padding(horizontal = 4.dp), contentAlignment = Alignment.Center) { inner() } }
                )
            }
            FieldDivider(field)
            StepButton(1)
        }
    }
}
