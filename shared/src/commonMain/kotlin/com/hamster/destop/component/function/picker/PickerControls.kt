package com.hamster.destop.component.function.picker

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.hamster.destop.component.Button
import com.hamster.destop.component.DatePreset
import com.hamster.destop.component.FoldArrow
import com.hamster.destop.component.function.field.FieldConfig
import com.hamster.destop.component.function.interaction.FoldContent
import com.hamster.destop.component.function.interaction.mirrorForRtl
import com.hamster.destop.component.function.interaction.noRippleClickable
import com.hamster.destop.component.function.interaction.rememberFoldProgress
import com.hamster.destop.component.parameter.ComponentMotion
import com.hamster.destop.component.parameter.componentStyle
import component.shared.generated.resources.*
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun PickerTextField(text: TextFieldState, field: FieldConfig, hint: String, modifier: Modifier) {
    val style = LocalTextStyle.current.copy(color = field.colors.textColor)
    BasicTextField(
        state = text,
        modifier = modifier
            .semantics { contentDescription = hint },
        lineLimits = TextFieldLineLimits.SingleLine, textStyle = style,
        cursorBrush = SolidColor(field.colors.focusedBorderColor),
        decorator = { inner ->
            Box(Modifier.padding(horizontal = 2.dp, vertical = 4.dp), contentAlignment = Alignment.CenterStart) {
                if (text.text.isEmpty()) {
                    Text(hint, color = field.colors.hintColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                inner()
            }
        }
    )
}

@Composable
internal fun PickerActions(enabled: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    val style = componentStyle
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Button(onDismiss, backgroundColor = Color.Transparent, hoverColor = style.hover,
            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp)) {
            Text(stringResource(Res.string.cancel), color = style.text, style = MaterialTheme.typography.labelLarge)
        }
        Button(
            onClick = onConfirm,
            backgroundColor = style.confirmButton,
            enabled = enabled, prominent = true,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 7.dp)
        ) { Text(stringResource(Res.string.confirm), style = MaterialTheme.typography.labelLarge) }
    }
}

@Composable
internal fun <T> PresetOptions(
    title: String,
    presets: List<DatePreset<T>>, presetsExpanded: Boolean,
    onPresetsExpandedChange: (Boolean) -> Unit, onSelect: (T) -> Unit
) {
    val style = componentStyle
    HorizontalDivider(Modifier.padding(top = 6.dp), color = style.divider)
    val progress = rememberFoldProgress(presetsExpanded, ComponentMotion.expand, ComponentMotion.collapse)
    val expansion = stringResource(if (presetsExpanded) Res.string.expanded else Res.string.collapsed)
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    Row(
        Modifier.fillMaxWidth()
            .semantics { stateDescription = expansion }
            .noRippleClickable(interactionSource = source) { onPresetsExpandedChange(!presetsExpanded) }
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, Modifier.weight(1f), color = if (focused) style.accent else style.text,
            style = MaterialTheme.typography.labelMedium)
        FoldArrow(progress,
            modifier = Modifier.size(16.dp).mirrorForRtl(), tint = style.secondary)
    }
    FoldContent(presetsExpanded, progress) {
        FlowRow(Modifier.fillMaxWidth().padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            for (preset in presets) {
                Button(
                    onClick = { onSelect(preset.value()) },
                    backgroundColor = Color.Transparent,
                    hoverColor = Color.Transparent,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) { Text(preset.label, style = MaterialTheme.typography.labelMedium) }
            }
        }
    }
}
