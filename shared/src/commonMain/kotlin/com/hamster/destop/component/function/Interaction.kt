package com.hamster.destop.component.function

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import com.hamster.destop.component.parameter.ComponentOpacity
import com.hamster.destop.component.parameter.hoverBackgroundColor

internal fun Modifier.controlOpacity(enabled: Boolean = true, readOnly: Boolean = false): Modifier = when {
    !enabled -> alpha(ComponentOpacity.Disabled)
    readOnly -> alpha(ComponentOpacity.ReadOnly)
    else -> this
}

internal fun Modifier.noRippleClickable(
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null,
    role: Role = Role.Button,
    onClick: () -> Unit
) = clickable(
    enabled = enabled,
    interactionSource = interactionSource,
    indication = null,
    role = role,
    onClick = onClick
)

@Composable
internal fun MutableInteractionSource.isHighlighted(enabled: Boolean, highlighted: Boolean = false): Boolean {
    val hovered by collectIsHoveredAsState()
    return enabled && (highlighted || hovered)
}

@Composable
internal fun Modifier.hoverBackground(
    interactions: MutableInteractionSource,
    enabled: Boolean,
    highlighted: Boolean = false,
    background: Color = Color.Transparent,
    hover: Color = hoverBackgroundColor
) = background(if (interactions.isHighlighted(enabled, highlighted)) hover else background)
